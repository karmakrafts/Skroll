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

package dev.karmakrafts.skroll.config

import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import dev.karmakrafts.skroll.config.serialization.RefOrValue.LerpedString
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Ref
import dev.karmakrafts.skroll.config.serialization.RefOrValue.TemplateRef
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

/** Regression coverage for reference classification, interpolation, and quoted template arguments. */
class RefOrValueTest {
    /** Checks that boundary references and their separating literal become distinct string segments. */
    @Test
    fun `Multiple references at string boundaries are interpolated`() {
        val value = Json.decodeFromString<RefOrValue<String>>(""""{host}:{port}"""")
        assertEquals(
            listOf(Ref("host"), Value(":"), Ref("port")),
            assertIs<LerpedString>(value).segments
        )
    }

    /** Distinguishes plain references, template references, and doubled-brace literal patterns. */
    @Test
    fun `Bare references templates and escaped patterns retain their meaning`() {
        assertEquals(Ref("host"), Json.decodeFromString<RefOrValue<String>>(""""{host}""""))
        assertEquals(
            TemplateRef("conditions", "accepted"),
            Json.decodeFromString<RefOrValue<String>>(""""{conditions:accepted}"""")
        )
        assertEquals(
            Value("{{message}}"),
            Json.decodeFromString<RefOrValue<String>>(""""{{message}}"""")
        )
    }

    /** Ensures a closing brace within a quoted argument does not terminate the enclosing template. */
    @Test
    fun `Quoted closing braces inside template arguments do not end the reference`() {
        val value = Json.decodeFromString<RefOrValue<String>>(""""{templates:example('a}b')}"""")
        val template = assertIs<TemplateRef<String>>(value)
        assertEquals("templates", template.prefix)
        assertEquals("example", template.name)
        assertEquals(listOf(Value("a}b")), template.parameters)
    }

    /** Resolves angle-bracket builtins rather than requiring parentheses inside each argument. */
    @Test
    fun `Builtin enum template arguments resolve while decoding`() {
        val value = Json.decodeFromString<RefOrValue<String>>(""""{templates:example(<Level.INFO>, <Level.ERROR>)}"""")
        val template = assertIs<TemplateRef<String>>(value)
        assertEquals("templates", template.prefix)
        assertEquals("example", template.name)
        assertEquals(listOf(Value(Level.INFO), Value(Level.ERROR)), template.parameters)
    }

    /** Rejects angle-bracket tokens with the closing delimiter before the opening delimiter. */
    @Test
    fun `Reversed builtin delimiters are rejected`() {
        assertFailsWith<IllegalStateException> {
            Json.decodeFromString<RefOrValue<String>>(""""{templates:example(>Level.INFO<)}"""")
        }
    }
}