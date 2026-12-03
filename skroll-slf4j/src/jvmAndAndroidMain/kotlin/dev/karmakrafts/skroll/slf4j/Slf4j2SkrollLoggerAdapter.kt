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

package dev.karmakrafts.skroll.slf4j

import dev.karmakrafts.skroll.api.appender.FakeAppender
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.context.EmptyContext
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.MessageProvider
import dev.karmakrafts.skroll.api.logger.invoke
import dev.karmakrafts.skroll.api.marker.Marker
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock.System
import org.slf4j.Logger as Slf4jLogger

internal class Slf4j2SkrollLoggerAdapter(
    val delegate: Slf4jLogger
) : Logger {
    override val config: Config = Config(Backend.configSpec)
    override val context: Context = EmptyContext
    override var level: Level = Level.default
    override var isEnabled: Boolean = true

    private val appender: FakeAppender = FakeAppender( // @formatter:off
        name = delegate.name,
        pattern = config.appenders.firstOrNull()?.pattern ?: "{{message}}",
        formatter = Formatter.default
    ) // @formatter:on

    override fun log(level: Level, message: MessageProvider) = log(null, level, message)

    override fun log(marker: Marker?, level: Level, message: MessageProvider) {
        if (!isEnabled || level < this.level || marker?.isEnabled == false) return
        val messageContent = message(this) ?: "null"
        val timestamp = System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val formattedMessage = Formatter.default(this, appender, level, messageContent, marker, timestamp)
        when (level) {
            Level.TRACE -> delegate.trace(formattedMessage)
            Level.DEBUG -> delegate.debug(formattedMessage)
            Level.INFO -> delegate.info(formattedMessage)
            Level.WARN -> delegate.warn(formattedMessage)
            Level.ERROR, Level.FATAL -> delegate.error(formattedMessage)
        }
    }
}

/**
 * Returns the original Skroll delegate for a [Skroll2Slf4jLoggerAdapter], or wraps this SLF4J logger.
 *
 * A new wrapper uses Skroll's default level and formatter, filters by that level and marker state,
 * and sends formatted strings to SLF4J. Fatal messages use SLF4J's error level.
 */
fun Slf4jLogger.asSkrollLogger(): Logger = when (this) {
    is Skroll2Slf4jLoggerAdapter -> delegate
    else -> Slf4j2SkrollLoggerAdapter(this)
}