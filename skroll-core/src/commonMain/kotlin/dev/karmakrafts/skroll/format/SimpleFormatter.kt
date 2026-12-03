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

import dev.karmakrafts.ktls.ThreadLocal
import dev.karmakrafts.ktls.getValue
import dev.karmakrafts.ktls.setValue
import dev.karmakrafts.skroll.api.ansi.AnsiSequence
import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.Logger.CoroutineName
import dev.karmakrafts.skroll.api.logger.Logger.Name
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.appender.AbstractAppender
import dev.karmakrafts.skroll.format.CompiledFormat.Segment
import dev.karmakrafts.skroll.format.CompiledFormat.Text
import dev.karmakrafts.skroll.format.CompiledFormat.Variable
import dev.karmakrafts.skroll.util.getThreadId
import dev.karmakrafts.skroll.util.getThreadName
import kotlinx.atomicfu.locks.ReentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.number
import kotlin.time.Clock

/**
 * A simple, fast log message formatter that compiles format strings once and reuses them.
 *
 * The formatter resolves placeholders (variables) in a format string against a provided
 * [FormatterContext]. Placeholders are defined by name and mapped to a [CompiledFormat.Segment]
 * implementation supplied via [variables].
 *
 * Usage notes:
 * - Format strings are compiled on first use and cached for subsequent calls.
 * - A lightweight thread-local [FormatterContext] is reused to minimize allocations.
 * - See [default] for a preconfigured instance with common variables like time, level, thread, etc.
 *
 * @param variables Mapping of variable names to [CompiledFormat.Segment]s used during compilation of
 *   format strings. The keys represent placeholder names that can be used in format strings and the
 *   values define how those placeholders are rendered from a [FormatterContext].
 */
class SimpleFormatter(
    internal val variables: Map<String, Segment<FormatterContext>>
) : Formatter {
    companion object {
        private const val NA_PLACEHOLDER: String = "(_)"

        private var context: FormatterContext by ThreadLocal { FormatterContext() }

        private val maxLevelNameLength: Int = Level.entries //
            .maxOf { it.name.length }

        private val paddedLevelNames: Array<String> = Level.entries //
            .map { it.name.padEnd(maxLevelNameLength, '-') } //
            .toTypedArray()

        /**
         * A preconfigured [SimpleFormatter] that exposes a useful set of variables commonly needed in log output.
         *
         * Available variables in format strings:
         * - r: ANSI reset sequence
         * - levelColor: ANSI color sequence for the log [Level]
         * - marker: optional [Marker] name
         * - message: log message content
         * - thread: current thread name
         * - threadId: current thread id
         * - level: fixed-width level name padded to the longest level
         * - levelSymbol: short symbol representing the level
         * - name: [Logger] name
         * - yyyy, MM, dd, hh, mm, ss, SSS: current date-time components
         *
         * Notes:
         * - Date/time variables are evaluated at call time using [Clock.System.now].
         * - ANSI sequences depend on the chosen [Level] configuration.
         */
        val default: SimpleFormatter = SimpleFormatter(HashMap<String, Segment<FormatterContext>>().apply {
            this += "r" to Text(AnsiSequence.reset.toString())
            this += "marker" to Variable(::formatMarker)
            this += "message" to Variable(::formatMessage)
            this += "thread" to Variable(::formatThreadName)
            this += "threadId" to Variable(::formatThreadId)
            this += "levelColor" to Variable(::formatLevelColor)
            this += "level" to Variable(::formatLevelName)
            this += "levelSymbol" to Variable(::formatLevelSymbol)
            this += "name" to Variable(::formatLoggerName)
            this += "coroutineName" to Variable(::formatCoroutineName)
            this += "yyyy" to Variable(::formatYear)
            this += "MM" to Variable(::formatMonth)
            this += "dd" to Variable(::formatDay)
            this += "hh" to Variable(::formatHour)
            this += "mm" to Variable(::formatMinute)
            this += "ss" to Variable(::formatSecond)
            this += "SSS" to Variable(::formatSecondFraction)
        })

        private fun formatYear(context: FormatterContext): String = context.timestamp.year.toString()
        private fun formatMonth(context: FormatterContext): String =
            context.timestamp.month.number.toString().padStart(2, '0')

        private fun formatDay(context: FormatterContext): String = context.timestamp.day.toString().padStart(2, '0')
        private fun formatHour(context: FormatterContext): String = context.timestamp.hour.toString().padStart(2, '0')
        private fun formatMinute(context: FormatterContext): String =
            context.timestamp.minute.toString().padStart(2, '0')

        private fun formatSecond(context: FormatterContext): String =
            context.timestamp.second.toString().padStart(2, '0')

        private fun formatSecondFraction(context: FormatterContext): String {
            val fraction = (context.timestamp.nanosecond % 1000000000).toDouble() / 1000000000.0
            val result = fraction.toString().substringAfter('.')
            return when {
                result.length > 3 -> result.take(3)
                result.length < 3 -> result.padStart(3, '0')
                else -> result
            }
        }

        private fun formatLevelColor(context: FormatterContext): String {
            val config = context.logger.config
            return config.levelColors[context.level].toString()
        }

        private fun formatLevelName(context: FormatterContext): String = paddedLevelNames[context.level.ordinal]
        private fun formatLevelSymbol(context: FormatterContext): String = context.level.symbol

        private fun formatMarker(context: FormatterContext): String = context.marker?.name ?: NA_PLACEHOLDER
        private fun formatMessage(context: FormatterContext): String = context.content.toString()

        @Suppress("UNUSED_PARAMETER")
        private fun formatThreadName(context: FormatterContext): String = getThreadName()

        @Suppress("UNUSED_PARAMETER")
        private fun formatThreadId(context: FormatterContext): String = getThreadId().toString()

        private fun formatLoggerName(context: FormatterContext): String {
            return context.logger.context[Name]?.name ?: NA_PLACEHOLDER
        }

        private fun formatCoroutineName(context: FormatterContext): String {
            return context.logger.context[CoroutineName]?.name ?: NA_PLACEHOLDER
        }
    }

    private val cachedFormatters: HashMap<String, CompiledFormat<FormatterContext>> = HashMap()
    private val cachedFormattersLock: ReentrantLock = ReentrantLock()

    private fun getCompiledFormat(appender: Appender): CompiledFormat<FormatterContext> = when (appender) {
        is AbstractAppender -> {
            var format = appender.cachedFormat.load()
            if (format == null) {
                format = CompiledFormat.compile(variables, appender.pattern)
                appender.cachedFormat.store(format)
            }
            format
        }

        else -> {
            val pattern = appender.pattern
            cachedFormattersLock.withLock {
                cachedFormatters.getOrPut(pattern) {
                    CompiledFormat.compile(variables, pattern)
                }
            }
        }
    }

    override operator fun invoke( // @formatter:off
        logger: Logger,
        appender: Appender,
        level: Level,
        content: Any,
        marker: Marker?,
        timestamp: LocalDateTime,
    ): String { // @formatter:on
        return getCompiledFormat(appender)(
            context.apply {
                this.logger = logger
                this.level = level
                this.content = content
                this.marker = marker
                this.timestamp = timestamp
            },
        )
    }
}
