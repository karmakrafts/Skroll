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

package dev.karmakrafts.skroll.api.config

import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.sanitization.SanitizationMode

/**
 * Logger configuration values assembled with the [Config] builder function.
 *
 * Properties are read-only, but referenced appenders and collection implementations are not
 * deeply frozen. Initial state is distinct from a logger's subsequently mutable state.
 *
 * @property initialLevel Starting severity threshold for a logger.
 * @property initialEnableState Starting enabled state for a logger.
 * @property appenders Ordered output destinations.
 * @property overrides Conditional level and enable-state adjustments for the logging implementation.
 * @property sanitizationMode Policy used by the message DSL's explicit secret helper.
 * @property levelColors ANSI sequences associated with each severity.
 */
@ConsistentCopyVisibility
data class Config internal constructor( // @formatter:off
    val initialLevel: Level = Level.default,
    val initialEnableState: Boolean = true,
    val appenders: List<Appender> = emptyList(),
    val overrides: List<Override> = emptyList(),
    val sanitizationMode: SanitizationMode = SanitizationMode.OBFUSCATE,
    val levelColors: LevelColors = LevelColors.optimal()
)
