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

/** An ANSI SGR foreground color code, combined with a text modifier to form an [AnsiSequence]. */
@JvmInline
value class AnsiFg @PublishedApi internal constructor(@PublishedApi internal val value: Int) {
    /** Terminal-default, standard, and bright foreground color codes. */
    companion object {
        // @formatter:off
        /** Selects the terminal-default foreground with SGR code 39. */
        val default: AnsiFg  = AnsiFg(39)

        /** Selects the standard black foreground with SGR code 30. */
        val black: AnsiFg    = AnsiFg(30)
        /** Selects the standard red foreground with SGR code 31. */
        val red: AnsiFg      = AnsiFg(31)
        /** Selects the standard green foreground with SGR code 32. */
        val green: AnsiFg    = AnsiFg(32)
        /** Selects the standard yellow foreground with SGR code 33. */
        val yellow: AnsiFg   = AnsiFg(33)
        /** Selects the standard blue foreground with SGR code 34. */
        val blue: AnsiFg     = AnsiFg(34)
        /** Selects the standard magenta foreground with SGR code 35. */
        val purple: AnsiFg   = AnsiFg(35)
        /** Selects the standard cyan foreground with SGR code 36. */
        val cyan: AnsiFg     = AnsiFg(36)
        /** Selects the standard white foreground with SGR code 37. */
        val white: AnsiFg    = AnsiFg(37)

        /** Selects the bright black foreground with SGR code 90. */
        val hiBlack: AnsiFg  = AnsiFg(90)
        /** Selects the bright red foreground with SGR code 91. */
        val hiRed: AnsiFg    = AnsiFg(91)
        /** Selects the bright green foreground with SGR code 92. */
        val hiGreen: AnsiFg  = AnsiFg(92)
        /** Selects the bright yellow foreground with SGR code 93. */
        val hiYellow: AnsiFg = AnsiFg(93)
        /** Selects the bright blue foreground with SGR code 94. */
        val hiBlue: AnsiFg   = AnsiFg(94)
        /** Selects the bright magenta foreground with SGR code 95. */
        val hiPurple: AnsiFg = AnsiFg(95)
        /** Selects the bright cyan foreground with SGR code 96. */
        val hiCyan: AnsiFg   = AnsiFg(96)
        /** Selects the bright white foreground with SGR code 97. */
        val hiWhite: AnsiFg  = AnsiFg(97)
        // @formatter:on
    }

    override fun toString(): String = value.toString()

    /**
     * Concatenates a default-style background sequence for [bg] and a default-style sequence for this foreground.
     *
     * Both sequences include SGR reset code `0`; the second reset can clear the background set by the first.
     */
    @Suppress("NOTHING_TO_INLINE")
    inline infix fun on(bg: AnsiBg): AnsiSequence = AnsiSequence(
        "${
            AnsiMod.default(bg)
        }${AnsiMod.default(this)}",
    )

    /**
     * Concatenates a default-style background sequence for [bg] and a bold sequence for this foreground.
     *
     * The background sequence includes SGR reset code `0`; the foreground sequence uses bold code `1`.
     */
    @Suppress("NOTHING_TO_INLINE")
    inline infix fun boldOn(bg: AnsiBg): AnsiSequence = AnsiSequence(
        "${
            AnsiMod.default(bg)
        }${AnsiMod.bold(this)}",
    )
}
