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

/** Raw text representing one or more terminal escape sequences. Contents are not validated. */
@JvmInline
value class AnsiSequence @PublishedApi internal constructor(@PublishedApi internal val value: String) {
    /** The ANSI escape introducer and the all-attributes reset sequence. */
    companion object {
        /** The U+001B escape character that introduces terminal control sequences. */
        const val ESC: Char = '\u001b'

        /** SGR sequence `ESC[0m`, restoring terminal-default styles and colors. */
        val reset: AnsiSequence = AnsiSequence("$ESC[0m")
    }

    /** Concatenates this sequence and [other] in that order, without interpreting either. */
    @Suppress("NOTHING_TO_INLINE")
    inline operator fun plus(other: AnsiSequence): AnsiSequence = AnsiSequence("$value$other")

    override fun toString(): String = value
}

/** Wraps this string as an [AnsiSequence] without validating or changing its contents. */
fun String.toAnsiSequence(): AnsiSequence = AnsiSequence(this)