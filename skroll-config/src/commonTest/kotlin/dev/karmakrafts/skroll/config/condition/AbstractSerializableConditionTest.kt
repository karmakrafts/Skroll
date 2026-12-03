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

import dev.karmakrafts.skroll.config.SerializableConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertSame

/** Verifies initialization and replacement of a serializable condition's configuration ownership. */
class AbstractSerializableConditionTest {
    /** Checks the failure reported when the backing configuration has never been assigned. */
    @Test
    fun `Reading config before initialization fails`() {
        val condition = RecordingCondition(true)

        val exception = assertFails { condition.config }
        assertEquals("lateinit property _config has not been initialized", exception.message)
    }

    /** Checks that assignments preserve object identity and replace the previous owner. */
    @Test
    fun `Config retains the assigned instance and can be replaced`() {
        val condition = RecordingCondition(true)
        val first = SerializableConfig()
        val second = SerializableConfig()

        condition.config = first
        assertSame(first, condition.config)

        condition.config = second
        assertSame(second, condition.config)
    }
}