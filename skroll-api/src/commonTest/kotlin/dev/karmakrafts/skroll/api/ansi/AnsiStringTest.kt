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

/** Checks raw text composition, character delegation, and supported escape-sequence removal. */
class AnsiStringTest {
    /** Checks removal of a color sequence and reset while preserving surrounding text. */
    @Test
    fun `cleanString removes ANSI sequences`() {
        val boldRed = "${AnsiSequence.ESC}[1;31m"
        val reset = "${AnsiSequence.ESC}[0m"
        val s = AnsiString("${boldRed}Hello${reset} World")
        assertEquals("Hello World", s.cleanString())
    }

    /** Checks concatenation with plain text and equality of the resulting ANSI wrapper. */
    @Test
    fun `plus operator appends string`() {
        val s = "Hello".toAnsi() + " World"
        assertEquals("Hello World", s.toString())
        assertEquals(AnsiString("Hello World"), s)
    }

    /** Checks concatenation of the raw contents of two ANSI wrappers. */
    @Test
    fun `plus operator appends AnsiString`() {
        val s1 = "Hello".toAnsi()
        val s2 = " World".toAnsi()
        val result = s1 + s2
        assertEquals("Hello World", result.toString())
    }

    /** Checks that styling prepends a sequence without modifying the text. */
    @Test
    fun `with operator prefixes with AnsiSequence`() {
        val seq = AnsiFg.red on AnsiBg.black
        val s = "Hello".toAnsi() with seq
        assertEquals("${seq}Hello", s.toString())
    }

    /** Checks placement of the reset sequence after the text. */
    @Test
    fun `reset appends reset sequence`() {
        val s = "Hello".toAnsi().reset()
        assertEquals("Hello${AnsiSequence.reset}", s.toString())
    }

    /** Checks that wrapping plain text preserves its raw representation. */
    @Test
    fun `toAnsi converts String to AnsiString`() {
        val s = "test".toAnsi()
        assertEquals("test", s.toString())
    }

    /** Checks delegated length, indexing, and subsequence operations on plain text. */
    @Test
    fun `CharSequence implementation works`() {
        val s = "Hello".toAnsi()
        assertEquals(5, s.length)
        assertEquals('H', s[0])
        assertEquals("ell", s.subSequence(1, 4).toString())
    }

    /** Checks removal of supported cursor/control endings and a multi-attribute SGR sequence. */
    @Test
    fun `cleanString handles complex sequences`() {
        // Test with different endings: [ABCDEFGHIJKLm]
        val sequences = listOf(
            "${AnsiSequence.ESC}[1A",
            "${AnsiSequence.ESC}[2B",
            "${AnsiSequence.ESC}[3C",
            "${AnsiSequence.ESC}[4D",
            "${AnsiSequence.ESC}[5E",
            "${AnsiSequence.ESC}[6F",
            "${AnsiSequence.ESC}[7G",
            "${AnsiSequence.ESC}[8H",
            "${AnsiSequence.ESC}[9I",
            "${AnsiSequence.ESC}[10J",
            "${AnsiSequence.ESC}[11K",
            "${AnsiSequence.ESC}[12L",
            "${AnsiSequence.ESC}[31;1;4m"
        )
        for (seq in sequences) {
            val s = AnsiString("${seq}text")
            assertEquals("text", s.cleanString(), "Failed for sequence: $seq")
        }
    }
}
