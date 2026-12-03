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
 * Case-sensitive comparisons of a nullable input against a non-null operand.
 * Every negated comparison accepts null; every positive comparison rejects it.
 */
enum class StringConditionType { // @formatter:off
    /** Input equals the complete operand. */
    EQUALS,
    /** Input differs from the operand, including a null input. */
    NOT_EQUALS,
    /** Non-null input contains the operand as a substring. */
    CONTAINS,
    /** Input is null or does not contain the operand. */
    NOT_CONTAINS,
    /** Non-null input begins with the operand. */
    STARTS_WITH,
    /** Input is null or does not begin with the operand. */
    NOT_STARTS_WITH,
    /** Non-null input ends with the operand. */
    ENDS_WITH,
    /** Input is null or does not end with the operand. */
    NOT_ENDS_WITH;

    /**
     * Applies this comparison without normalizing case or treating an empty string as null.
     *
     * @param s input text, or null when the context value is absent.
     * @param value complete comparison operand, prefix, suffix, or substring.
     * @return whether the selected comparison accepts the input.
     */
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