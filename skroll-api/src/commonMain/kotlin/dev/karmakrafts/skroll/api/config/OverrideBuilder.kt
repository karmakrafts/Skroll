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

/** DSL receiver for an [Override], initially with a never-matching condition and no state adjustments. */
@ConfigDsl
class OverrideBuilder @PublishedApi internal constructor() {
    private var condition: OverrideCondition = OverrideCondition.never

    /** Severity threshold to use when the condition matches, or `null` to leave it unchanged. */
    var level: Level? = null

    /** Enabled state to use when the condition matches, or `null` to leave it unchanged. */
    var enableState: Boolean? = null

    /** Replaces the matching predicate with [condition]; repeated calls do not combine conditions. */
    fun applyWhen(condition: OverrideCondition) {
        this.condition = condition
    }

    @PublishedApi
    internal fun build(): Override = Override( // @formatter:off
        condition = condition,
        level = level,
        enableState = enableState,
    ) // @formatter:on
}

/** Override-building action executed with an [OverrideBuilder] receiver. */
typealias OverrideSpec = OverrideBuilder.() -> Unit
