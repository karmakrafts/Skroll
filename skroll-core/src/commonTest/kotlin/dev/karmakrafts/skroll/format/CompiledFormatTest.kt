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

package dev.karmakrafts.skroll.format

import dev.karmakrafts.skroll.format.CompiledFormat.Segment
import dev.karmakrafts.skroll.format.CompiledFormat.Text
import dev.karmakrafts.skroll.format.CompiledFormat.Variable
import kotlin.test.Test
import kotlin.test.assertEquals

class CompiledFormatTest {
    private val variables: Map<String, Segment<String>> = mapOf(
        "foo" to Text(", World!"),
        "bar" to Variable { ctx -> """🦊 goes $ctx!""" },
        "baz" to Variable { ctx -> ctx },
    )

    @Test
    fun `Empty input should result in empty output`() {
        val format = CompiledFormat.compile(variables, "")
        assertEquals("", format(""))
    }

    @Test
    fun `Single text variable gets interpolated correctly`() {
        val format = CompiledFormat.compile(variables, "Hello{{foo}}")
        assertEquals("Hello, World!", format(""))
    }

    @Test
    fun `Single dynamic variable gets interpolated correctly`() {
        val format = CompiledFormat.compile(variables, "The {{bar}}")
        assertEquals("""The 🦊 goes YIP!""", format("YIP"))
    }

    @Test
    fun `Complex format gets interpolated correctly`() {
        val format = CompiledFormat.compile<Unit>(mapOf( // @formatter:off
            "yyyy" to Variable { "2000" },
            "MM" to Variable { "12" },
            "dd" to Variable { "07" },
            "hh" to Variable { "00" },
            "mm" to Variable { "48" },
            "ss" to Variable { "12" },
            "SSS" to Variable { "223" }
        ),
            "{{yyyy}}/{{MM}}/{{dd}} {{hh}}:{{mm}}:{{ss}}.{{SSS}}",
        ) // @formatter:on
        assertEquals("2000/12/07 00:48:12.223", format(Unit))
    }
}
