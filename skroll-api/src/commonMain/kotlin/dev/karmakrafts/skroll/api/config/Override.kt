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
 * Conditional adjustments available to a logger implementation when processing an event.
 *
 * @property condition Predicate deciding whether these adjustments apply to an event.
 * @property level Replacement severity threshold, or `null` to leave the threshold unchanged.
 * @property enableState Replacement enabled state, or `null` to leave that state unchanged.
 */
data class Override( // @formatter:off
    val condition: OverrideCondition,
    val level: Level?,
    val enableState: Boolean?
) // @formatter:on