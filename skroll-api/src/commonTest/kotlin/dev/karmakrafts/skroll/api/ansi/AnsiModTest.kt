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

import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks text-attribute codes and their SGR encoding with colors. */
class AnsiModTest {
    /** Checks the decimal representation of all predefined text-attribute codes. */
    @Test
    fun `toString returns numeric value as string`() {
        assertEquals("0", AnsiMod.default.toString())
        assertEquals("1", AnsiMod.bold.toString())
        assertEquals("2", AnsiMod.faint.toString())
        assertEquals("3", AnsiMod.italic.toString())
        assertEquals("4", AnsiMod.underline.toString())
        assertEquals("5", AnsiMod.slowBlink.toString())
        assertEquals("6", AnsiMod.rapidBlink.toString())
        assertEquals("7", AnsiMod.invert.toString())
    }

    /** Checks the combined SGR encoding of bold and a red foreground. */
    @Test
    fun `invoke with AnsiFg returns correct AnsiSequence`() {
        val mod = AnsiMod.bold
        val fg = AnsiFg.red
        val sequence = mod(fg)

        // ESC[<mod>;<fg>m
        val expected = "${AnsiSequence.ESC}[1;31m"
        assertEquals(expected, sequence.toString())
    }

    /** Checks the combined SGR encoding of italic and a blue background. */
    @Test
    fun `invoke with AnsiBg returns correct AnsiSequence`() {
        val mod = AnsiMod.italic
        val bg = AnsiBg.blue
        val sequence = mod(bg)

        // ESC[<mod>;<bg>m
        val expected = "${AnsiSequence.ESC}[3;44m"
        assertEquals(expected, sequence.toString())
    }

    /** Checks the expected numeric codes for reset, intensity, italic, underline, blink, and inversion constants. */
    @Test
    fun `predefined constants have expected values`() {
        assertEquals("0", AnsiMod.default.toString())
        assertEquals("1", AnsiMod.bold.toString())
        assertEquals("2", AnsiMod.faint.toString())
        assertEquals("3", AnsiMod.italic.toString())
        assertEquals("4", AnsiMod.underline.toString())
        assertEquals("5", AnsiMod.slowBlink.toString())
        assertEquals("6", AnsiMod.rapidBlink.toString())
        assertEquals("7", AnsiMod.invert.toString())
    }
}
