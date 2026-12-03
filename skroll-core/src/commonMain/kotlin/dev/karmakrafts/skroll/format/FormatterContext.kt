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

import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.NoopLogger
import dev.karmakrafts.skroll.api.marker.Marker
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock.System

/**
 * Context object provided to formatters when rendering log messages.
 *
 * It bundles together commonly used data about the logging event so that
 * formatter implementations can produce strings without having to reach back
 * into the logger or framework.
 *
 * Typical usage: a [CompiledFormat] can be created for [FormatterContext] and
 * later invoked with an instance of this class to render a message.
 *
 * @property logger The originating [Logger]. Defaults to [NoopLogger] as a safe placeholder.
 * @property level The effective log [Level] for this event. Defaults to [Level.default].
 * @property content The log message content or payload. Often a [String] but may be any type.
 * @property marker Optional [Marker] attached to the event for additional context or routing.
 * @property timestamp The timestamp of the current log message being formatted.
 */
data class FormatterContext( // @formatter:off
    var logger: Logger = NoopLogger,
    var level: Level = Level.default,
    var content: Any = "",
    var marker: Marker? = null,
    var timestamp: LocalDateTime = System.now().toLocalDateTime(TimeZone.currentSystemDefault()),
) // @formatter:on
