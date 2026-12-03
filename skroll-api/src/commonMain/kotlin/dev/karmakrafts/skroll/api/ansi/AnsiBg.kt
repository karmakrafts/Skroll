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

/** An ANSI SGR background color code, combined with a text modifier to form an [AnsiSequence]. */
@JvmInline
value class AnsiBg @PublishedApi internal constructor(@PublishedApi internal val value: Int) {
    /** Terminal-default, standard, and bright background color codes. */
    companion object {
        // @formatter:off
        /** Selects the terminal-default background with SGR code 49. */
        val default: AnsiBg  = AnsiBg(49)

        /** Selects the standard black background with SGR code 40. */
        val black: AnsiBg    = AnsiBg(40)
        /** Selects the standard red background with SGR code 41. */
        val red: AnsiBg      = AnsiBg(41)
        /** Selects the standard green background with SGR code 42. */
        val green: AnsiBg    = AnsiBg(42)
        /** Selects the standard yellow background with SGR code 43. */
        val yellow: AnsiBg   = AnsiBg(43)
        /** Selects the standard blue background with SGR code 44. */
        val blue: AnsiBg     = AnsiBg(44)
        /** Selects the standard magenta background with SGR code 45. */
        val purple: AnsiBg   = AnsiBg(45)
        /** Selects the standard cyan background with SGR code 46. */
        val cyan: AnsiBg     = AnsiBg(46)
        /** Selects the standard white background with SGR code 47. */
        val white: AnsiBg    = AnsiBg(47)

        /** Selects the bright black background with SGR code 100. */
        val hiBlack: AnsiBg  = AnsiBg(100)
        /** Selects the bright red background with SGR code 101. */
        val hiRed: AnsiBg    = AnsiBg(101)
        /** Selects the bright green background with SGR code 102. */
        val hiGreen: AnsiBg  = AnsiBg(102)
        /** Selects the bright yellow background with SGR code 103. */
        val hiYellow: AnsiBg = AnsiBg(103)
        /** Selects the bright blue background with SGR code 104. */
        val hiBlue: AnsiBg   = AnsiBg(104)
        /** Selects the bright magenta background with SGR code 105. */
        val hiPurple: AnsiBg = AnsiBg(105)
        /** Selects the bright cyan background with SGR code 106. */
        val hiCyan: AnsiBg   = AnsiBg(106)
        /** Selects the bright white background with SGR code 107. */
        val hiWhite: AnsiBg  = AnsiBg(107)
        // @formatter:on
    }

    override fun toString(): String = value.toString()
}