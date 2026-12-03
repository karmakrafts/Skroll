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
 * Text that may contain terminal escape sequences.
 *
 * Delegated [CharSequence] operations use raw string positions, including escape characters;
 * they do not measure displayed text width. Styling helpers neither escape nor validate text.
 */
@JvmInline
value class AnsiString @PublishedApi internal constructor(@PublishedApi internal val value: String) : CharSequence by value {
    /** Holds the escape-pattern matcher used by [cleanString]. */
    companion object {
        private val pattern: Regex = Regex("""${AnsiSequence.ESC}\[[\w;]+?[ABCDEFGHIJKLm]""")
    }

    /**
     * Removes escape sequences matched by the built-in pattern.
     *
     * It matches `ESC[`, one or more word characters or semicolons, and an ending in `A` through `L`
     * or `m`. Other terminal control sequences are retained; this is not a terminal-output sanitizer.
     */
    fun cleanString(): String = value.replace(pattern, "")

    /** Appends [s] verbatim, without inserting style resets or escaping its contents. */
    @Suppress("NOTHING_TO_INLINE")
    inline operator fun plus(s: String): AnsiString = AnsiString("$value$s")

    /** Appends the raw contents of [s], preserving any active terminal styling across the boundary. */
    @Suppress("NOTHING_TO_INLINE")
    inline operator fun plus(s: AnsiString): AnsiString = AnsiString("$value$s")

    /** Prefixes [sequence] to this text without appending a reset. */
    @Suppress("NOTHING_TO_INLINE")
    inline infix fun with(sequence: AnsiSequence): AnsiString = AnsiString("$sequence$value")

    /** Appends [AnsiSequence.reset] after this text so subsequent terminal output uses default styling. */
    @Suppress("NOTHING_TO_INLINE")
    inline fun reset(): AnsiString = AnsiString("$value${AnsiSequence.reset}")

    override fun toString(): String = value
}

/** Wraps this string as [AnsiString] without adding, removing, or validating escape sequences. */
@Suppress("NOTHING_TO_INLINE")
inline fun String.toAnsi(): AnsiString = AnsiString(this)
