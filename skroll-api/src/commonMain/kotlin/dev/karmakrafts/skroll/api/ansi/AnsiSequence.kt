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

package dev.karmakrafts.skroll.api.ansi

import kotlin.jvm.JvmInline

/**
 * Represents one or more ANSI escape codes.
 *
 * You can concatenate sequences using the [plus] operator or by string
 * interpolation when building higher level helpers.
 */
@JvmInline
value class AnsiSequence @PublishedApi internal constructor(@PublishedApi internal val value: String) {
    companion object {
        /** Escape character used to start ANSI sequences. */
        const val ESC: Char = '\u001b'

        /** Sequence that resets all styles and colors. */
        val reset: AnsiSequence = AnsiSequence("$ESC[0m")
    }

    /** Concatenate two ANSI sequences. */
    @Suppress("NOTHING_TO_INLINE")
    inline operator fun plus(other: AnsiSequence): AnsiSequence = AnsiSequence("$value$other")

    /** Return the raw escape sequence string. */
    override fun toString(): String = value
}

/**
 * Convert this string into an ANSI sequence with the same contents.
 *
 * @return A new ANSI sequence with the same contents as this string.
 */
fun String.toAnsiSequence(): AnsiSequence = AnsiSequence(this)