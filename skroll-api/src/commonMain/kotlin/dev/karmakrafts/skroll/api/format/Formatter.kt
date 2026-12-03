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

package dev.karmakrafts.skroll.api.format

import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker
import kotlinx.datetime.LocalDateTime

/**
 * Transforms message content and event metadata into output text for an appender.
 *
 * A formatter may interpret the appender's pattern; this facade does not prescribe placeholder syntax.
 */
@Suppress("NOTHING_TO_INLINE")
fun interface Formatter {
    /** Unformatted text conversion and access to the selected backend's formatter. */
    companion object {
        /** Returns the content's string representation, ignoring the pattern and all event metadata. */
        val identity: Formatter = Formatter { _, _, _, content, _, _ -> content.toString() }

        /** Reads the current [Backend.defaultFormatter] on each access. */
        inline val default: Formatter get() = Backend.defaultFormatter
    }

    /**
     * Renders one event using this formatter's rules.
     *
     * @param logger Source logger, including configuration and context metadata.
     * @param appender Destination supplying formatting metadata such as its pattern.
     * @param level Severity of the event.
     * @param content Message value to render.
     * @param marker Event marker, or `null` if unmarked.
     * @param timestamp Local date and time supplied by the logging pipeline.
     * @return Text produced for the destination.
     */
    operator fun invoke( // @formatter:off
        logger: Logger,
        appender: Appender,
        level: Level,
        content: Any,
        marker: Marker?,
        timestamp: LocalDateTime
    ): String // @formatter:on
}