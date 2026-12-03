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
import kotlinx.io.writeString
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock.System

/** Checks queued file writes, preservation of existing content, and draining on close. */
class AsyncSinkTest {
    private fun getTestPath(name: String) = Path(
        SystemTemporaryDirectory,
        "test_async_sink_${name}_${System.now().toEpochMilliseconds()}_${Random.nextLong()}.log"
    )

    private fun cleanup(path: Path) {
        if (SystemFileSystem.exists(path)) {
            SystemFileSystem.delete(path)
        }
    }

    /** Verifies persisted content after enqueueing a message, flushing the buffer, and closing. */
    @Test
    fun writeAndFlushPersistsContentAfterClose() {
        val path = getTestPath("basic")
        val sink = AsyncSink(path)
        try {
            sink.write("Hello, World!")
            sink.flush()
            sink.close()

            assertTrue(SystemFileSystem.exists(path), "File should exist after close")
            val result = SystemFileSystem.source(path).buffered().use { it.readString() }
            assertEquals("Hello, World!", result)
        }
        finally {
            cleanup(path)
        }
    }

    /** Verifies that delete-on-open removes old content before queued writes are persisted. */
    @Test
    fun deleteExistingFileReplacesOldContent() {
        val path = getTestPath("delete_existing")
        SystemFileSystem.sink(path).buffered().use { it.writeString("Existing Content") }

        val sink = AsyncSink(path, deleteExisting = true)
        try {
            sink.write("New Content")
            sink.close()

            val result = SystemFileSystem.source(path).buffered().use { it.readString() }
            assertEquals("New Content", result)
        }
        finally {
            cleanup(path)
        }
    }

    /** Verifies that opening without deletion appends queued text to the existing file. */
    @Test
    fun keepExistingFileAppendsNewContent() {
        val path = getTestPath("keep_existing")
        SystemFileSystem.sink(path).buffered().use { it.writeString("Existing Content") }

        val sink = AsyncSink(path, deleteExisting = false)
        try {
            sink.write(" - New Content")
            sink.close()

            val result = SystemFileSystem.source(path).buffered().use { it.readString() }
            assertEquals("Existing Content - New Content", result)
        }
        finally {
            cleanup(path)
        }
    }

    /** Verifies ordered persistence of 100 sequentially enqueued messages while a worker consumes them. */
    @Test
    fun queuedWritesPersistInOrder() {
        val path = getTestPath("concurrent")
        val sink = AsyncSink(path)
        try {
            val expected = StringBuilder()

            for (i in 1..100) {
                val message = "Message $i\n"
                expected.append(message)
                sink.write(message)
            }

            sink.close()

            val result = SystemFileSystem.source(path).buffered().use { it.readString() }
            assertEquals(expected.toString(), result)
        }
        finally {
            cleanup(path)
        }
    }
}
