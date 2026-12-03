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

package dev.karmakrafts.skroll.api.appender

import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.NoopLogger
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.api.marker.NoopMarker
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Checks filter selection predicates and boolean combinations with representative events. */
class FilterTest {
    private val logger: Logger = NoopLogger
    private val message: String = "test message"
    private val marker: Marker = NoopMarker

    /** Checks unconditional acceptance at every level with marked and unmarked inputs. */
    @Test
    fun `always filter should always return true`() {
        val filter = Filter.always
        assertTrue(filter(logger, Level.TRACE, message, marker))
        assertTrue(filter(logger, Level.DEBUG, message, null))
        assertTrue(filter(logger, Level.INFO, message, marker))
        assertTrue(filter(logger, Level.WARN, message, null))
        assertTrue(filter(logger, Level.ERROR, message, marker))
        assertTrue(filter(logger, Level.FATAL, message, null))
    }

    /** Checks exact selection of INFO and ERROR rather than threshold matching. */
    @Test
    fun `levels filter should only allow specified levels`() {
        val filter = Filter.levels(Level.INFO, Level.ERROR)
        assertFalse(filter(logger, Level.TRACE, message, null))
        assertFalse(filter(logger, Level.DEBUG, message, null))
        assertTrue(filter(logger, Level.INFO, message, null))
        assertFalse(filter(logger, Level.WARN, message, null))
        assertTrue(filter(logger, Level.ERROR, message, null))
        assertFalse(filter(logger, Level.FATAL, message, null))
    }

    /** Checks rejection of DEBUG and WARN while all other severities pass. */
    @Test
    fun `levelsExcept filter should allow all except specified levels`() {
        val filter = Filter.levelsExcept(Level.DEBUG, Level.WARN)
        assertTrue(filter(logger, Level.TRACE, message, null))
        assertFalse(filter(logger, Level.DEBUG, message, null))
        assertTrue(filter(logger, Level.INFO, message, null))
        assertFalse(filter(logger, Level.WARN, message, null))
        assertTrue(filter(logger, Level.ERROR, message, null))
        assertTrue(filter(logger, Level.FATAL, message, null))
    }

    /** Checks selection of one marker and rejection of other, absent, and no-op markers. */
    @Test
    fun `markers filter should only allow specified markers`() {
        val markerA = object : Marker {
            override val key = "A"
            override val name = "A"
            override var isEnabled = true
        }
        val markerB = object : Marker {
            override val key = "B"
            override val name = "B"
            override var isEnabled = true
        }
        val filter = Filter.markers(markerA)

        assertTrue(filter(logger, Level.INFO, message, markerA))
        assertFalse(filter(logger, Level.INFO, message, markerB))
        assertFalse(filter(logger, Level.INFO, message, null))
        assertFalse(filter(logger, Level.INFO, message, NoopMarker))
    }

    /** Checks substring acceptance and rejection when the substring is absent. */
    @Test
    fun `containsString filter should only allow messages containing the string`() {
        val filter = Filter.containsString("needle")
        assertTrue(filter(logger, Level.INFO, "search for needle in haystack", null))
        assertFalse(filter(logger, Level.INFO, "just a haystack", null))
    }

    /** Checks that both severity and substring predicates must accept a combined event. */
    @Test
    fun `and filter should combine two filters with logical AND`() {
        val filter1 = Filter.levels(Level.INFO)
        val filter2 = Filter.containsString("pass")
        val combined = filter1 and filter2

        assertTrue(combined(logger, Level.INFO, "this should pass", null))
        assertFalse(combined(logger, Level.DEBUG, "this should pass", null))
        assertFalse(combined(logger, Level.INFO, "this should fail", null))
    }

    /** Checks acceptance by either severity or substring and rejection when neither matches. */
    @Test
    fun `or filter should combine two filters with logical OR`() {
        val filter1 = Filter.levels(Level.ERROR)
        val filter2 = Filter.containsString("important")
        val combined = filter1 or filter2

        assertTrue(combined(logger, Level.ERROR, "any error", null))
        assertTrue(combined(logger, Level.INFO, "important message", null))
        assertFalse(combined(logger, Level.INFO, "regular message", null))
    }

    /** Checks that negating an INFO-only predicate rejects INFO and accepts DEBUG. */
    @Test
    fun `not filter should negate the filter result`() {
        val filter = Filter.levels(Level.INFO)
        val negated = filter.not()

        assertFalse(negated(logger, Level.INFO, message, null))
        assertTrue(negated(logger, Level.DEBUG, message, null))
    }
}
