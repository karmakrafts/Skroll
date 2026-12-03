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

package dev.karmakrafts.skroll.config.condition

import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.marker.Marker
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Covers unconditional acceptance and stateless serialization of the built-in singleton predicate. */
class AlwaysConditionTest {
    /** Exercises all levels, empty text, and absent or disabled markers without changing acceptance. */
    @Test
    fun `Always matches regardless of log arguments`() {
        val logger = ConditionTestLogger()
        val marker = object : Marker {
            override val key: String = "test-key"
            override val name: String = "test-name"
            override var isEnabled: Boolean = false
        }

        for (level in Level.entries) {
            for (message in listOf("", "message")) {
                assertTrue(AlwaysCondition(logger, level, message, null))
                assertTrue(AlwaysCondition(logger, level, message, marker))
            }
        }
        assertEquals("always", AlwaysCondition.name.resolve())
    }

    /** Checks that JSON contains no state and decoding returns the original singleton. */
    @Test
    fun `Serialization preserves singleton and omits transient state`() {
        val encoded = Json.encodeToString(AlwaysCondition.serializer(), AlwaysCondition)

        assertEquals("{}", encoded)
        assertSame(AlwaysCondition, Json.decodeFromString(AlwaysCondition.serializer(), encoded))
    }
}