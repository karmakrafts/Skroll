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
 * Renders appender patterns using named `{{variable}}` segments.
 *
 * Patterns are compiled lazily. [AbstractAppender] instances hold their own compiled
 * format; other appenders use this formatter's pattern-keyed cache. An appender's
 * cached format is not keyed by formatter, so it should not be shared between
 * formatters with different variable definitions. Unknown placeholders remain literal.
 *
 * Variable callbacks receive a reused thread-local [FormatterContext]. They should
 * neither retain it nor recursively format another event on the same thread.
 *
 * @param variables Placeholder names without braces mapped to literal or dynamic segments.
 *   The map is retained, not copied; treat its definitions as fixed once formatting starts.
 */
class SimpleFormatter(
    internal val variables: Map<String, Segment<FormatterContext>>
) : Formatter {
    /** Provides the shared formatter with Skroll's built-in event variables. */
    companion object {
        private const val NA_PLACEHOLDER: String = "(_)"

        private var context: FormatterContext by ThreadLocal { FormatterContext() }

        private val maxLevelNameLength: Int = Level.entries //
            .maxOf { it.name.length }

        private val paddedLevelNames: Array<String> = Level.entries //
            .map { it.name.padEnd(maxLevelNameLength, '-') } //
            .toTypedArray()

        /**
         * Shared formatter with the following case-sensitive placeholders:
         *
         * - `r`: ANSI reset sequence; `levelColor`: the logger configuration's severity color.
         * - `message`: payload converted with `toString()`; `marker`: marker name.
         * - `thread`, `threadId`: name and ID of the thread performing formatting.
         * - `level`: severity name padded with hyphens to the longest level name;
         *   `levelSymbol`: the severity's symbol.
         * - `name`, `coroutineName`: values from the logger context, not coroutine discovery.
         * - `yyyy`, `MM`, `dd`, `hh`, `mm`, `ss`, `SSS`: supplied timestamp components,
         *   with a 24-hour hour and a three-character fractional-second representation.
         *
         * Missing marker, logger name, and coroutine name render as `(_)`. Date/time
         * variables use the event timestamp rather than reading the clock during rendering.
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
