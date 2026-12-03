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

import dev.karmakrafts.skroll.api.logger.Level

/**
 * Represents a log configuration override.
 *
 * @property condition the condition that must be met for this override to be applied.
 * @property level the log level to use if the condition is met, or null to keep the original level.
 * @property enableState the enable state to use if the condition is met, or null to keep the original state.
 */
data class Override( // @formatter:off
    val condition: OverrideCondition,
    val level: Level?,
    val enableState: Boolean?
) // @formatter:on