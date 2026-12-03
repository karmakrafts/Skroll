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

package dev.karmakrafts.skroll.api.logger

import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.backend.NoopBackend
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LevelTest {
    @AfterTest
    fun tearDown() {
        Backend.reset()
    }

    @Test
    fun byNameFindsEverySeverityIgnoringCase() {
        for (level in Level.entries) {
            assertEquals(level, Level.byName(level.name))
            assertEquals(level, Level.byName(level.name.lowercase()))
        }
        assertEquals(Level.WARN, Level.byName("WaRn"))
    }

    @Test
    fun byNameRejectsUnknownAndUntrimmedNames() {
        for (name in listOf("", "warning", " INFO", "INFO ", "info\n")) {
            assertNull(Level.byName(name), name)
        }
    }

    @Test
    fun severitiesAreOrderedFromTraceToFatal() {
        assertEquals(
            listOf(Level.TRACE, Level.DEBUG, Level.INFO, Level.WARN, Level.ERROR, Level.FATAL),
            Level.entries.sorted()
        )
    }

    @Test
    fun defaultReadsTheCurrentlySelectedBackend() {
        Backend.set(object : Backend by NoopBackend {
            override val defaultLevel: Level = Level.DEBUG
        })
        assertEquals(Level.DEBUG, Level.default)
        Backend.set(NoopBackend)
        assertEquals(Level.WARN, Level.default)
    }
}