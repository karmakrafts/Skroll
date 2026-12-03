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

package dev.karmakrafts.skroll.java

import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.Logger.Name
import java.util.logging.Level
import java.util.logging.LogRecord
import java.util.logging.Logger as JavaLogger

private class JavaLoggerAdapter(
    private val delegate: Logger
) : JavaLogger(delegate.context[Name]?.name ?: delegate.toString(), null) {
    private var isOff: Boolean = false

    override fun getLevel(): Level = if (isOff) Level.OFF else delegate.level.asJavaLevel()

    override fun setLevel(newLevel: Level?) {
        if (newLevel == null) return
        isOff = newLevel == Level.OFF
        delegate.level = newLevel.asSkrollLevel()
    }

    override fun isLoggable(level: Level): Boolean =
        !isOff && level != Level.OFF && delegate.isEnabled && level.asSkrollLevel() >= delegate.level

    override fun log(record: LogRecord) {
        if (!isLoggable(record.level)) return
        delegate.log(record.level.asSkrollLevel()) { record.message }
    }
}

/**
 * Creates a JUL logger that reads and updates this logger's level and forwards record messages.
 *
 * Levels are converted with [asJavaLevel] and [asSkrollLevel]; setting a null JUL level is ignored.
 * Only a [LogRecord]'s level and raw message are forwarded, not its parameters or throwable.
 * The JUL name is captured from the logger context, falling back to this logger's string representation.
 */
fun Logger.asJavaLogger(): JavaLogger = JavaLoggerAdapter(this)