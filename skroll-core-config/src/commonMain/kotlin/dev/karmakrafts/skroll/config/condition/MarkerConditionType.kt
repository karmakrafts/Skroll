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
 * Case-sensitive comparisons selecting a marker's key or display name.
 * For an absent field, NOT_EQUALS, NOT_STARTS_WITH, and NOT_ENDS_WITH match;
 * all other operations, including NOT_CONTAINS, reject it.
 */
enum class MarkerConditionType { // @formatter:off
    /** Key equals the complete operand. */
    KEY_EQUALS,
    /** Key differs from the operand, including an absent key. */
    KEY_NOT_EQUALS,
    /** Present key contains the operand. */
    KEY_CONTAINS,
    /** Present key does not contain the operand; an absent key does not match. */
    KEY_NOT_CONTAINS,
    /** Present key begins with the operand. */
    KEY_STARTS_WITH,
    /** Key is absent or does not begin with the operand. */
    KEY_NOT_STARTS_WITH,
    /** Present key ends with the operand. */
    KEY_ENDS_WITH,
    /** Key is absent or does not end with the operand. */
    KEY_NOT_ENDS_WITH,
    /** Display name equals the complete operand. */
    NAME_EQUALS,
    /** Display name differs from the operand, including an absent name. */
    NAME_NOT_EQUALS,
    /** Present display name contains the operand. */
    NAME_CONTAINS,
    /** Present display name does not contain the operand; an absent name does not match. */
    NAME_NOT_CONTAINS,
    /** Present display name begins with the operand. */
    NAME_STARTS_WITH,
    /** Display name is absent or does not begin with the operand. */
    NAME_NOT_STARTS_WITH,
    /** Present display name ends with the operand. */
    NAME_ENDS_WITH,
    /** Display name is absent or does not end with the operand. */
    NAME_NOT_ENDS_WITH;

    /**
     * Compares the selected marker field without considering marker enablement.
     *
     * @param key marker key, or null for an absent marker.
     * @param name marker display name, or null for an absent marker.
     * @param value operand compared with the selected field.
     * @return whether the selected comparison matches, using this enum's null rules.
     */
    operator fun invoke(key: String?, name: String?, value: String): Boolean = when (this) {
        KEY_EQUALS -> key == value
        KEY_NOT_EQUALS -> key != value
        KEY_CONTAINS -> key?.let { key -> value in key } == true
        KEY_NOT_CONTAINS -> key?.let { key -> value !in key } == true
        KEY_STARTS_WITH -> key?.startsWith(value) == true
        KEY_NOT_STARTS_WITH -> key?.startsWith(value) != true
        KEY_ENDS_WITH -> key?.endsWith(value) == true
        KEY_NOT_ENDS_WITH -> key?.endsWith(value) != true
        NAME_EQUALS -> name == value
        NAME_NOT_EQUALS -> name != value
        NAME_CONTAINS -> name?.let { name -> value in name } == true
        NAME_NOT_CONTAINS -> name?.let { name -> value !in name } == true
        NAME_STARTS_WITH -> name?.startsWith(value) == true
        NAME_NOT_STARTS_WITH -> name?.startsWith(value) != true
        NAME_ENDS_WITH -> name?.endsWith(value) == true
        NAME_NOT_ENDS_WITH -> name?.endsWith(value) != true
    }
} // @formatter:on