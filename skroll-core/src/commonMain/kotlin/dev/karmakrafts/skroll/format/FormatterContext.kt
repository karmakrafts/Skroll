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
 * Mutable event data consumed by [SimpleFormatter] variable segments.
 *
 * [SimpleFormatter] reuses a thread-local instance, overwriting these fields for
 * each event. Variable callbacks should read it during rendering rather than retain it.
 *
 * @property logger Originating logger; initially [NoopLogger].
 * @property level Event severity; initially [Level.default].
 * @property content Payload whose string representation supplies the message variable; initially empty.
 * @property marker Event marker, or `null` when absent.
 * @property timestamp Event's local date and time; initially the current system-local time.
 */
data class FormatterContext( // @formatter:off
    var logger: Logger = NoopLogger,
    var level: Level = Level.default,
    var content: Any = "",
    var marker: Marker? = null,
    var timestamp: LocalDateTime = System.now().toLocalDateTime(TimeZone.currentSystemDefault()),
) // @formatter:on
