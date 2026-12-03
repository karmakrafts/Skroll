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
 * DSL builder for creating [Override] instances.
 */
@ConfigDsl
class OverrideBuilder @PublishedApi internal constructor() {
    private var condition: OverrideCondition = OverrideCondition.never

    /**
     * The log level to set if the condition is met, or null to keep the original level.
     */
    var level: Level? = null

    /**
     * The enable state to set if the condition is met, or null to keep the original state.
     */
    var enableState: Boolean? = null

    /**
     * Sets the condition that must be met for this override to be applied.
     *
     * @param condition the condition to check.
     */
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

/**
 * Type alias for a function that configures an [OverrideBuilder].
 */
typealias OverrideSpec = OverrideBuilder.() -> Unit
