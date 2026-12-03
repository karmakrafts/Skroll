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
 * The immutable configuration of a given [Logger] instance.
 * Mainly used for storing references to all appenders used by the logger.
 *
 * @property initialLevel The initial log level.
 * @property initialEnableState The initial enabled state.
 * @property appenders The list of appenders.
 * @property overrides A list of per-instance Logger overrides.
 * @property sanitizationMode How any type of secret in log messages should be treated.
 * @property levelColors A map of ANSI sequences used to color each different log level.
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
