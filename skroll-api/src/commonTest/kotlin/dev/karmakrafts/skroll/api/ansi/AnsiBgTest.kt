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

/** Checks numeric encodings of all predefined ANSI background colors. */
class AnsiBgTest {
    /** Checks default, standard, and bright background codes as decimal strings. */
    @Test
    fun `toString returns numeric value as string`() {
        assertEquals("49", AnsiBg.default.toString())
        assertEquals("40", AnsiBg.black.toString())
        assertEquals("41", AnsiBg.red.toString())
        assertEquals("42", AnsiBg.green.toString())
        assertEquals("43", AnsiBg.yellow.toString())
        assertEquals("44", AnsiBg.blue.toString())
        assertEquals("45", AnsiBg.purple.toString())
        assertEquals("46", AnsiBg.cyan.toString())
        assertEquals("47", AnsiBg.white.toString())

        assertEquals("100", AnsiBg.hiBlack.toString())
        assertEquals("101", AnsiBg.hiRed.toString())
        assertEquals("102", AnsiBg.hiGreen.toString())
        assertEquals("103", AnsiBg.hiYellow.toString())
        assertEquals("104", AnsiBg.hiBlue.toString())
        assertEquals("105", AnsiBg.hiPurple.toString())
        assertEquals("106", AnsiBg.hiCyan.toString())
        assertEquals("107", AnsiBg.hiWhite.toString())
    }
}
