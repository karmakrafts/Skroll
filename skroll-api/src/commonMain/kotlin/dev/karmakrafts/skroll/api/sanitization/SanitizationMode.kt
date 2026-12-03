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

package dev.karmakrafts.skroll.api.sanitization

/** Rendering policy for values explicitly passed to [secret]; arbitrary message text is not automatically sanitized. */
enum class SanitizationMode {
    // @formatter:off
    /** Reveals the value's string representation without alteration. */
    DISABLED,        // Every secret will be shown as plaintext in the logs
    /** Replaces each UTF-16 code unit of the string representation with `*`, revealing its length. */
    OBFUSCATE,       // Every secret will be replaced with '*' asterisks
    /** Replaces the value with exactly `***`, regardless of string length. */
    OBFUSCATE_FIXED, // Every secret will be replaced with "***"
    /** Replaces the value with an empty string, including for nonempty or null values. */
    HIDE             // Every secret will be omitted from the logs completely
    // @formatter:on
}