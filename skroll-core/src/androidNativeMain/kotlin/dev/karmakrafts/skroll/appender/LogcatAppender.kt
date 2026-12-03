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

package dev.karmakrafts.skroll.appender

import dev.karmakrafts.skroll.api.ansi.toAnsi
import dev.karmakrafts.skroll.api.appender.Filter
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.util.logcatLevel
import platform.android.__android_log_write

/**
 * Writes accepted messages to Logcat through Android's native `__android_log_write` API.
 *
 * Severity is converted with [logcatLevel], the marker name supplies the nullable
 * tag, and ANSI sequences are removed before the native call.
 *
 * @param pattern Template consumed by [formatter] before appending.
 * @param formatter Formatter selected for Logcat output.
 * @param filter Predicate checked before writing each message.
 * @param name Optional appender identifier, independent of the Logcat tag.
 */
class LogcatAppender( // @formatter:off
    override val pattern: String,
    override val formatter: Formatter,
    override val filter: Filter,
    override val name: String? = null
) : AbstractAppender() { // @formatter:on
    override fun append(logger: Logger, level: Level, message: String, marker: Marker?) {
        if (!filter(logger, level, message, marker)) return
        __android_log_write(level.logcatLevel, marker?.name, message.toAnsi().cleanString())
    }
}