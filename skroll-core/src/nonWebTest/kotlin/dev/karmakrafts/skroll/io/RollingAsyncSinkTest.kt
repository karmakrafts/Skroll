/*
 * Copyright 2025 - 2026 Karma Krafts
 * Copyright 2026 connect2x GmbH
 * Copyright 2026 Karma Krafts
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.karmakrafts.skroll.io

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.readString
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock.System

/** Checks rolling-file contents, post-write byte thresholds, ring reuse, and filename options. */
class RollingAsyncSinkTest {
    private fun getTestBasePath(name: String): Path {
        val directory = Path(
            SystemTemporaryDirectory,
            "test_rolling_async_sink_${name}_${System.now().toEpochMilliseconds()}_${Random.nextLong()}"
        )
        SystemFileSystem.createDirectories(directory, mustCreate = true)
        return Path(directory, "test.log")
    }

    private fun cleanup(basePath: Path) {
        val parentDir = basePath.parent ?: return
        SystemFileSystem.list(parentDir).forEach(SystemFileSystem::delete)
        SystemFileSystem.delete(parentDir, mustExist = false)
    }

    private fun assertRollingContents(
        name: String,
        messages: List<String>,
        expectedFiles: Map<String, String>,
        fileCount: Int = 5,
        latestSuffix: String = "-latest",
    ) {
        val basePath = getTestBasePath(name)
        try {
            RollingAsyncSink(
                basePath,
                fileCount = fileCount,
                maxFileSize = 10L,
                useTimestamps = false,
                deleteExisting = true,
                latestSuffix = latestSuffix,
            ).use { sink ->
                messages.forEach(sink::write)
            }

            val files = SystemFileSystem.list(basePath.parent ?: Path("."))
            val actualFiles = files.associate { file ->
                file.name to SystemFileSystem.source(file).buffered().use { it.readString() }
            }
            assertEquals(expectedFiles, actualFiles)
        }
        finally {
            cleanup(basePath)
        }
    }

    /** Verifies persisted content in the active file after writing, flushing, and closing. */
    @Test
    fun basicWriteAndFlushPersistsContentAfterClose() {
        val basePath = getTestBasePath("basic")
        val sink = RollingAsyncSink(
            basePath,
            fileCount = 1,
            maxFileSize = 1024,
            useTimestamps = false,
            deleteExisting = true,
            latestSuffix = "-latest",
        )
        try {
            sink.write("Hello, Rolling World!")
            sink.flush()
            sink.close()

            val parentDir = basePath.parent ?: Path(".")
            val files = SystemFileSystem.list(parentDir).toList()
            assertEquals(1, files.size, "Should have exactly one log file")

            val result = SystemFileSystem.source(files[0]).buffered().use { it.readString() }
            assertEquals("Hello, Rolling World!", result)
        }
        finally {
            cleanup(basePath)
        }
    }

    /** Verifies that each threshold-sized write rolls immediately, leaving an empty active segment. */
    @Test
    fun rollingOnMaxFileSizeLeavesEmptyActiveSegment() {
        val basePath = getTestBasePath("roll")
        val sink = RollingAsyncSink(
            basePath,
            fileCount = 5,
            maxFileSize = 10L,
            useTimestamps = false,
            deleteExisting = true,
            latestSuffix = "-latest",
        )
        try {
            // Write 3 chunks of 10 bytes each
            sink.write("0123456789")
            sink.write("abcdefghij")
            sink.write("klmnopqrst")
            sink.close()

            val parentDir = basePath.parent ?: Path(".")
            val files = SystemFileSystem.list(parentDir)

            // Should have 4 files (3 rolled + 1 active empty)
            assertEquals(4, files.size, "Should have 4 files (3 rolled + 1 active empty)")

            // Verify contents
            val file0 = files.find { it.name.contains(".0.") && !it.name.contains("-latest") }!!
            val file1 = files.find { it.name.contains(".1.") && !it.name.contains("-latest") }!!
            val file2 = files.find { it.name.contains(".2.") && !it.name.contains("-latest") }!!
            val file3Latest = files.find { it.name.contains(".3-latest") }!!

            assertEquals("0123456789", SystemFileSystem.source(file0).buffered().use { it.readString() })
            assertEquals("abcdefghij", SystemFileSystem.source(file1).buffered().use { it.readString() })
            assertEquals("klmnopqrst", SystemFileSystem.source(file2).buffered().use { it.readString() })
            assertEquals("", SystemFileSystem.source(file3Latest).buffered().use { it.readString() })

        }
        finally {
            cleanup(basePath)
        }
    }

    /** Verifies that multiple writes below the cumulative byte threshold stay in the active file. */
    @Test
    fun noRollingBelowMaxFileSize() {
        assertRollingContents(
            name = "below_limit",
            messages = listOf("0123", "45678"),
            expectedFiles = mapOf("test.0-latest.log" to "012345678"),
        )
    }

    /** Verifies rotation when several writes sum exactly to the byte threshold. */
    @Test
    fun rollingOnCumulativeMaxFileSize() {
        assertRollingContents(
            name = "cumulative_exact",
            messages = listOf("0123", "456789"),
            expectedFiles = mapOf(
                "test.0.log" to "0123456789",
                "test.1-latest.log" to "",
            ),
        )
    }

    /** Verifies that an oversized message is kept whole and its excess does not carry into the next slot. */
    @Test
    fun oversizedWriteRollsOnceAndResetsByteCount() {
        assertRollingContents(
            name = "oversized",
            messages = listOf("012345678901234567890", "123456789"),
            expectedFiles = mapOf(
                "test.0.log" to "012345678901234567890",
                "test.1-latest.log" to "123456789",
            ),
        )
    }

    /** Verifies that threshold-crossing messages remain intact and later writes use the next slot. */
    @Test
    fun rollingWhenCumulativeWritesExceedMaxFileSize() {
        assertRollingContents(
            name = "cumulative_overshoot",
            messages = listOf("012345", "6789a", "abcdef", "ghijk", "tail"),
            expectedFiles = mapOf(
                "test.0.log" to "0123456789a",
                "test.1.log" to "abcdefghijk",
                "test.2-latest.log" to "tail",
            ),
        )
    }

    /** Verifies that multibyte text triggers rotation by encoded size, not Kotlin string length. */
    @Test
    fun rollingUsesUtf8ByteCountRatherThanCharacterCount() {
        assertRollingContents(
            name = "utf8_overshoot",
            messages = listOf("ééé", "ééé"),
            expectedFiles = mapOf(
                "test.0.log" to "éééééé",
                "test.1-latest.log" to "",
            ),
        )
    }

    /** Verifies that wrapping the ring deletes old slot contents and preserves the configured capacity. */
    @Test
    fun fileCountLimitOverwritesOldSlotContents() {
        assertRollingContents(
            name = "limit",
            messages = listOf("first______", "second______", "third________", "fourth________"),
            expectedFiles = mapOf(
                "test.0.log" to "fourth________",
                "test.1-latest.log" to "",
                "test.2.log" to "third________",
            ),
            fileCount = 3,
        )
    }

    /** Verifies indexed filenames and slot reuse when the active-file suffix is disabled. */
    @Test
    fun noLatestSuffixPreservesIndexedFilenamesAndSlotReuse() {
        assertRollingContents(
            name = "no_suffix",
            messages = listOf("0123456789a", "abcdefghijk"),
            expectedFiles = mapOf(
                "test.0.log" to "",
                "test.1.log" to "abcdefghijk",
            ),
            fileCount = 2,
            latestSuffix = "",
        )
    }

    /** Checks that timestamp-enabled output has an active suffix and a year-like filename component. */
    @Test
    fun useTimestampsAddsYearComponentToFilename() {
        val basePath = getTestBasePath("timestamps")
        val sink = RollingAsyncSink(
            basePath,
            fileCount = 1,
            maxFileSize = 1000,
            useTimestamps = true,
            deleteExisting = true,
            latestSuffix = "-latest",
        )
        try {
            sink.write("Timestamped")
            sink.close()

            val parentDir = basePath.parent ?: Path(".")
            val files = SystemFileSystem.list(parentDir).toList()
            assertEquals(1, files.size)
            assertTrue(files[0].name.contains("-latest"), "Should contain latest suffix")
            assertTrue(files[0].name.contains("20"), "Should contain part of year")
        }
        finally {
            cleanup(basePath)
        }
    }
}
