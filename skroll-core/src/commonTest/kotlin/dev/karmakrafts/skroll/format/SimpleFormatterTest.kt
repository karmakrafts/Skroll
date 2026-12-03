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

package dev.karmakrafts.skroll.format

import dev.karmakrafts.skroll.api.ansi.AnsiSequence
import dev.karmakrafts.skroll.api.appender.FakeAppender
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.Logger.CoroutineName
import dev.karmakrafts.skroll.api.logger.Logger.Name
import dev.karmakrafts.skroll.api.logger.NoopLogger
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.format.CompiledFormat.Text
import dev.karmakrafts.skroll.format.CompiledFormat.Variable
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Checks built-in variables, custom segments, and repeated rendering in [SimpleFormatter]. */
class SimpleFormatterTest {
    private val timestamp = Instant.parse("2024-03-19T14:30:00.123Z").toLocalDateTime(TimeZone.UTC)

    private fun createTestLogger(name: String? = null, coroutineName: String? = null): Logger {
        val context = Context {
            if (name != null) {
                this += Name(name)
            }
            if (coroutineName != null) {
                this += CoroutineName(coroutineName)
            }
        }

        return object : Logger by NoopLogger {
            override val context: Context = context
        }
    }

    private class TestMarker : Marker {
        override val key: String = "test-key"
        override val name: String = "test-marker"
        override var isEnabled: Boolean = true
    }

    /** Checks event fields, missing-name placeholders, level padding, and supplied timestamp components. */
    @Test
    fun defaultVariablesRenderEventFieldsAndTimestampComponents() {
        val formatter = SimpleFormatter.default
        val logger = createTestLogger(name = "my-logger", coroutineName = "my-coroutine")

        // levelColor and r
        val reset = AnsiSequence.reset.toString()
        assertEquals(
            "INFO${reset}",
            formatter(logger, FakeAppender(pattern = "INFO{{r}}"), Level.INFO, "msg", null, timestamp),
        )

        // marker
        assertEquals(
            "test-marker",
            formatter(logger, FakeAppender(pattern = "{{marker}}"), Level.INFO, "msg", TestMarker(), timestamp)
        )
        assertEquals("(_)", formatter(logger, FakeAppender(pattern = "{{marker}}"), Level.INFO, "msg", null, timestamp))

        // message
        assertEquals(
            "Hello World",
            formatter(logger, FakeAppender(pattern = "{{message}}"), Level.INFO, "Hello World", null, timestamp)
        )
        assertEquals("123", formatter(logger, FakeAppender(pattern = "{{message}}"), Level.INFO, 123, null, timestamp))

        // thread and threadId (just check they are not empty)
        assertTrue(
            formatter(
                logger, FakeAppender(pattern = "{{thread}}"), Level.INFO, "msg", null, timestamp
            ).isNotEmpty()
        )

        // level (padded)
        assertEquals(
            "INFO-", formatter(logger, FakeAppender(pattern = "{{level}}"), Level.INFO, "msg", null, timestamp)
        )
        assertEquals(
            "DEBUG", formatter(logger, FakeAppender(pattern = "{{level}}"), Level.DEBUG, "msg", null, timestamp)
        )

        // levelSymbol
        assertEquals(
            Level.INFO.symbol,
            formatter(logger, FakeAppender(pattern = "{{levelSymbol}}"), Level.INFO, "msg", null, timestamp)
        )

        // name
        assertEquals(
            "my-logger", formatter(logger, FakeAppender(pattern = "{{name}}"), Level.INFO, "msg", null, timestamp)
        )
        assertEquals(
            "(_)", formatter(NoopLogger, FakeAppender(pattern = "{{name}}"), Level.INFO, "msg", null, timestamp)
        )

        // coroutineName
        assertEquals(
            "my-coroutine",
            formatter(logger, FakeAppender(pattern = "{{coroutineName}}"), Level.INFO, "msg", null, timestamp)
        )
        assertEquals(
            "(_)",
            formatter(NoopLogger, FakeAppender(pattern = "{{coroutineName}}"), Level.INFO, "msg", null, timestamp)
        )

        // timestamp components (2024-03-19T14:30:00.123Z)
        assertEquals("2024", formatter(logger, FakeAppender(pattern = "{{yyyy}}"), Level.INFO, "msg", null, timestamp))
        assertEquals("03", formatter(logger, FakeAppender(pattern = "{{MM}}"), Level.INFO, "msg", null, timestamp))
        assertEquals("19", formatter(logger, FakeAppender(pattern = "{{dd}}"), Level.INFO, "msg", null, timestamp))
        assertEquals("14", formatter(logger, FakeAppender(pattern = "{{hh}}"), Level.INFO, "msg", null, timestamp))
        assertEquals("30", formatter(logger, FakeAppender(pattern = "{{mm}}"), Level.INFO, "msg", null, timestamp))
        assertEquals("00", formatter(logger, FakeAppender(pattern = "{{ss}}"), Level.INFO, "msg", null, timestamp))
        assertEquals("123", formatter(logger, FakeAppender(pattern = "{{SSS}}"), Level.INFO, "msg", null, timestamp))
    }

    /** Verifies that custom dynamic and literal segments can be combined in one pattern. */
    @Test
    fun customVariablesCombineDynamicAndLiteralSegments() {
        val variables = mapOf(
            "custom" to Variable<FormatterContext> { ctx -> "custom-${ctx.content}" },
            "static" to Text("static-val"),
        )
        val formatter = SimpleFormatter(variables)

        assertEquals(
            "custom-hello static-val",
            formatter(
                NoopLogger, FakeAppender(pattern = "{{custom}} {{static}}"), Level.INFO, "hello", null, timestamp
            ),
        )
    }

    /** Verifies that reusing a compiled pattern still reads the current event payload. */
    @Test
    fun cachedCompiledPatternReadsCurrentEventPayload() {
        val formatter = SimpleFormatter(
            mapOf("v" to Variable { ctx -> ctx.content.toString() }),
        )

        val formatString = "Value: {{v}}"

        // First call triggers compilation
        assertEquals(
            "Value: foo",
            formatter(NoopLogger, FakeAppender(pattern = formatString), Level.INFO, "foo", null, timestamp)
        )

        // Second call should use cached format
        assertEquals(
            "Value: bar",
            formatter(NoopLogger, FakeAppender(pattern = formatString), Level.INFO, "bar", null, timestamp)
        )
    }

    /** Verifies that a pattern without placeholders is returned unchanged. */
    @Test
    fun textOnlyFormatIsReturnedUnchanged() {
        val formatter = SimpleFormatter(emptyMap())
        assertEquals(
            "pure text", formatter(NoopLogger, FakeAppender(pattern = "pure text"), Level.INFO, "msg", null, timestamp)
        )
    }

    /** Verifies that unregistered double-brace tokens remain literal rather than causing an error. */
    @Test
    fun missingVariableDoesNotThrowAndRendersAsLiteralText() {
        val formatter = SimpleFormatter(emptyMap())
        // Unknown variables are currently not recognized by the DFA if not in 'variables' map,
        // so they are treated as plain text.
        assertEquals(
            "{{missing}}",
            formatter(NoopLogger, FakeAppender(pattern = "{{missing}}"), Level.INFO, "msg", null, timestamp)
        )
    }
}
