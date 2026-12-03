/*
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
import dev.karmakrafts.skroll.config.condition.ConditionTestLogger
import dev.karmakrafts.skroll.config.condition.RecordingCondition
import dev.karmakrafts.skroll.config.serialization.RefOrValue.TemplateRef
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Covers filter defaults, short-circuiting, and configuration-aware condition ownership. */
class SerializableFilterTest {
    @Test
    fun defaultAndEmptyFiltersAcceptEntries() {
        val logger = ConditionTestLogger()
        for (filter in listOf(SerializableFilter(), SerializableFilter(emptyList()))) {
            filter.config = SerializableConfig()
            assertTrue(filter(logger, Level.INFO, "message", null))
        }
    }

    @Test
    fun filterPropagatesOwnershipToAllConditionsButStopsAtFirstRejection() {
        val children = listOf(RecordingCondition(true), RecordingCondition(false), RecordingCondition(true))
        val filter = SerializableFilter(children.map { Value(it) })
        val config = SerializableConfig()
        filter.config = config
        assertSame(config, filter.config)
        for (child in children) assertSame(config, child.config)

        val logger = ConditionTestLogger()
        assertFalse(filter(logger, Level.ERROR, "original", null))
        assertEquals(listOf(1, 1, 0), children.map { it.invocations.size })
        for (child in children.take(2)) {
            val invocation = child.invocations.single()
            assertSame(logger, invocation.logger)
            assertEquals(Level.ERROR, invocation.level)
            assertEquals("original", invocation.message)
        }
    }

    @Test
    fun replacingFilterConfigResolvesNamedConditionsAgainstTheNewOwner() {
        val firstChild = RecordingCondition(true, Value("selected"))
        val secondChild = RecordingCondition(false, Value("selected"))
        val first = SerializableConfig(conditions = listOf(firstChild))
        val second = SerializableConfig(conditions = listOf(secondChild))
        val filter = SerializableFilter(listOf(TemplateRef("conditions", "selected")))
        val logger = ConditionTestLogger()

        filter.config = first
        assertSame(first, firstChild.config)
        assertTrue(filter(logger, Level.INFO, "message", null))
        filter.config = second
        assertSame(second, secondChild.config)
        assertFalse(filter(logger, Level.INFO, "message", null))
    }

    @Test
    fun unresolvedFilterConditionsFailDuringOwnershipAssignment() {
        val filter = SerializableFilter(listOf(TemplateRef("conditions", "filter-test.missing")))
        assertFailsWith<IllegalStateException> { filter.config = SerializableConfig() }
    }
}