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

package dev.karmakrafts.skroll.config.condition

/**
 * All condition types that might be used by a [String] condition.
 */
enum class StringConditionType { // @formatter:off
    EQUALS,
    NOT_EQUALS,
    CONTAINS,
    NOT_CONTAINS,
    STARTS_WITH,
    NOT_STARTS_WITH,
    ENDS_WITH,
    NOT_ENDS_WITH;

    operator fun invoke(s: String?, value: String): Boolean = when (this) {
        EQUALS -> s == value
        NOT_EQUALS -> s != value
        CONTAINS -> s?.contains(value) == true
        NOT_CONTAINS -> s?.contains(value) != true
        STARTS_WITH -> s?.startsWith(value) == true
        NOT_STARTS_WITH -> s?.startsWith(value) != true
        ENDS_WITH -> s?.endsWith(value) == true
        NOT_ENDS_WITH -> s?.endsWith(value) != true
    }
} // @formatter:on