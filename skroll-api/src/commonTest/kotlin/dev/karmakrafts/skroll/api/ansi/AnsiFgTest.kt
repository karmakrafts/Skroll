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

/** Checks foreground code values and foreground/background sequence composition. */
class AnsiFgTest {
    /** Checks decimal strings for every predefined foreground color. */
    @Test
    fun `toString returns numeric value as string`() {
        assertEquals("39", AnsiFg.default.toString())
        assertEquals("30", AnsiFg.black.toString())
        assertEquals("31", AnsiFg.red.toString())
        assertEquals("32", AnsiFg.green.toString())
        assertEquals("33", AnsiFg.yellow.toString())
        assertEquals("34", AnsiFg.blue.toString())
        assertEquals("35", AnsiFg.purple.toString())
        assertEquals("36", AnsiFg.cyan.toString())
        assertEquals("37", AnsiFg.white.toString())

        assertEquals("90", AnsiFg.hiBlack.toString())
        assertEquals("91", AnsiFg.hiRed.toString())
        assertEquals("92", AnsiFg.hiGreen.toString())
        assertEquals("93", AnsiFg.hiYellow.toString())
        assertEquals("94", AnsiFg.hiBlue.toString())
        assertEquals("95", AnsiFg.hiPurple.toString())
        assertEquals("96", AnsiFg.hiCyan.toString())
        assertEquals("97", AnsiFg.hiWhite.toString())
    }

    /** Checks that normal red on black emits the background sequence before the reset-style foreground sequence. */
    @Test
    fun `on returns correct AnsiSequence`() {
        val fg = AnsiFg.red
        val bg = AnsiBg.black
        val result = fg on bg

        // ESC[0;<bg>m + ESC[0;<fg>m
        val expected = "${AnsiSequence.ESC}[0;40m${AnsiSequence.ESC}[0;31m"
        assertEquals(expected, result.toString())
    }

    /** Checks that bold red on black emits the background sequence before the bold foreground sequence. */
    @Test
    fun `boldOn returns correct AnsiSequence`() {
        val fg = AnsiFg.red
        val bg = AnsiBg.black
        val result = fg boldOn bg

        // ESC[0;<bg>m + ESC[1;<fg>m
        val expected = "${AnsiSequence.ESC}[0;40m${AnsiSequence.ESC}[1;31m"
        assertEquals(expected, result.toString())
    }
}
