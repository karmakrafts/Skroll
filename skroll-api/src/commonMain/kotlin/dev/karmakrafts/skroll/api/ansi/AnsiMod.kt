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

/** An ANSI SGR text attribute used with a foreground or background color. */
@JvmInline
value class AnsiMod @PublishedApi internal constructor(@PublishedApi internal val value: Int) {
    /** SGR reset and text attributes; terminal support for individual attributes varies. */
    companion object { // @formatter:off
        /** Resets text attributes and colors with SGR code `0`. */
        val default: AnsiMod    = AnsiMod(0)
        /** Requests bold or increased intensity with SGR code `1`. */
        val bold: AnsiMod       = AnsiMod(1)
        /** Requests decreased intensity with SGR code `2`. */
        val faint: AnsiMod      = AnsiMod(2)
        /** Requests italic text with SGR code `3`. */
        val italic: AnsiMod     = AnsiMod(3)
        /** Requests underlined text with SGR code `4`. */
        val underline: AnsiMod  = AnsiMod(4)
        /** Requests slowly blinking text with SGR code `5`. */
        val slowBlink: AnsiMod  = AnsiMod(5)
        /** Requests rapidly blinking text with SGR code `6`. */
        val rapidBlink: AnsiMod = AnsiMod(6)
        /** Requests exchanged foreground and background colors with SGR code `7`. */
        val invert: AnsiMod     = AnsiMod(7)
    } // @formatter:on

    /** Encodes this attribute and the foreground [color] as one SGR escape sequence. */
    @Suppress("NOTHING_TO_INLINE")
    inline operator fun invoke(color: AnsiFg): AnsiSequence = AnsiSequence("${AnsiSequence.ESC}[$value;${color}m")

    /** Encodes this attribute and the background [color] as one SGR escape sequence. */
    @Suppress("NOTHING_TO_INLINE")
    inline operator fun invoke(color: AnsiBg): AnsiSequence = AnsiSequence("${AnsiSequence.ESC}[$value;${color}m")

    override fun toString(): String = value.toString()
}