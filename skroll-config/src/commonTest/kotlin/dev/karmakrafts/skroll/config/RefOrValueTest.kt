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
import dev.karmakrafts.skroll.config.extension.ConfigExtension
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
import kotlin.test.assertNull
import kotlin.test.assertSame

/** Regression coverage for reference classification, interpolation, and quoted template arguments. */
class RefOrValueTest {
    /** Literal resolution preserves identity and nullable values without needing a provider. */
    @Test
    fun literalResolutionPreservesIdentityAndNull() {
        val literal = mutableListOf("value")
        val config = SerializableConfig()
        assertSame(literal, Value(literal).resolve())
        assertSame(literal, Value(literal).resolveTemplate(config))
        assertNull(Value<String?>(null).resolve())
        assertNull(Value<String?>(null).resolveTemplate(config))
    }

    /** Plain providers are invoked on each resolution, including within interpolated strings. */
    @Test
    fun referencesResolveCurrentProviderValuesWithoutCaching() {
        var calls = 0
        SerializableConfig uses ConfigExtension {
            registerProvider("ref-test.counter") { ++calls }
        }
        val reference = Ref<Int>("ref-test.counter")
        assertEquals(1, reference.resolve())
        assertEquals(2, reference.resolveTemplate(SerializableConfig()))
        assertEquals("value=3/null", LerpedString(listOf(Value("value="), reference, Value("/"), Value(null))).resolve())
        assertEquals(3, calls)
    }

    /** Templates receive their owner and name, and reject direct or interpolated resolution. */
    @Test
    fun templatesResolveOnlyWithTheSuppliedConfiguration() {
        val owner = SerializableConfig()
        SerializableConfig uses ConfigExtension {
            registerTemplateProvider("ref-test.template") { name ->
                assertSame(owner, this)
                name
            }
        }
        val template = TemplateRef<String>("ref-test.template", "selected")
        assertEquals("selected", template.resolveTemplate(owner))
        assertFailsWith<IllegalStateException> { template.resolve() }
        assertFailsWith<IllegalStateException> { LerpedString(listOf(Value("prefix"), template)).resolve() }
    }

    /** Missing plain and template providers fail explicitly rather than producing literal values. */
    @Test
    fun unresolvedReferencesAndTemplatesFail() {
        assertFailsWith<IllegalStateException> { Ref<String>("ref-test.missing").resolve() }
        assertFailsWith<IllegalStateException> {
            TemplateRef<String>("ref-test.missing", "value").resolveTemplate(SerializableConfig())
        }
    }

    /** Checks that boundary references and their separating literal become distinct string segments. */
    @Test
    fun multipleReferencesAtStringBoundariesAreInterpolated() {
        val value = Json.decodeFromString<RefOrValue<String>>(""""{host}:{port}"""")
        assertEquals(
            listOf(Ref("host"), Value(":"), Ref("port")),
            assertIs<LerpedString>(value).segments
        )
    }

    /** Distinguishes plain references, template references, and doubled-brace literal patterns. */
    @Test
    fun bareReferencesTemplatesAndEscapedPatternsRetainTheirMeaning() {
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
    fun quotedClosingBracesInsideTemplateArgumentsDoNotEndTheReference() {
        val value = Json.decodeFromString<RefOrValue<String>>(""""{templates:example('a}b')}"""")
        val template = assertIs<TemplateRef<String>>(value)
        assertEquals("templates", template.prefix)
        assertEquals("example", template.name)
        assertEquals(listOf(Value("a}b")), template.parameters)
    }

    /** Resolves angle-bracket builtins rather than requiring parentheses inside each argument. */
    @Test
    fun builtinEnumTemplateArgumentsResolveWhileDecoding() {
        val value = Json.decodeFromString<RefOrValue<String>>(""""{templates:example(<Level.INFO>, <Level.ERROR>)}"""")
        val template = assertIs<TemplateRef<String>>(value)
        assertEquals("templates", template.prefix)
        assertEquals("example", template.name)
        assertEquals(listOf(Value(Level.INFO), Value(Level.ERROR)), template.parameters)
    }

    /** Rejects angle-bracket tokens with the closing delimiter before the opening delimiter. */
    @Test
    fun reversedBuiltinDelimitersAreRejected() {
        assertFailsWith<IllegalStateException> {
            Json.decodeFromString<RefOrValue<String>>(""""{templates:example(>Level.INFO<)}"""")
        }
    }
}