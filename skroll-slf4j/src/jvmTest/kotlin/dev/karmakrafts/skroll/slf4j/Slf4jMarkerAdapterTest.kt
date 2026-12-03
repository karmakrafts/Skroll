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

package dev.karmakrafts.skroll.slf4j

import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.backend.NoopBackend
import dev.karmakrafts.skroll.api.marker.Marker
import org.slf4j.helpers.BasicMarkerFactory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class Slf4jMarkerAdapterTest {
    @AfterTest
    fun cleanup() = Backend.reset()

    @Test
    fun markerConversionPreservesDelegateIdentityAndDisplayName() {
        val marker = TestMarker("key", "display")
        val adapter = marker.asSlf4jMarker()
        assertEquals("display", adapter.name)
        assertSame(marker, adapter.asSkrollMarker())
        assertNotSame(adapter, marker.asSlf4jMarker())
    }

    @Test
    fun markerReferencesAreInitiallyEmptyDeduplicatedAndRemovable() {
        val adapter = TestMarker("parent", "Parent").asSlf4jMarker()
        val child = TestMarker("child", "Child").asSlf4jMarker()
        assertFalse(adapter.hasReferences())
        assertFalse(adapter.iterator().hasNext())
        assertFalse(adapter.remove(child))
        adapter.add(child)
        adapter.add(child)
        assertTrue(adapter.hasReferences())
        assertTrue(adapter.contains(child))
        assertTrue(adapter.contains("Child"))
        assertFalse(adapter.contains("missing"))
        assertEquals(listOf(child), adapter.iterator().asSequence().toList())
        assertTrue(adapter.remove(child))
        assertFalse(adapter.contains(child))
        assertFalse(adapter.hasReferences())
        assertFalse(adapter.remove(child))
    }

    @Test
    fun externalMarkerConversionUsesNameWithoutCopyingReferences() {
        val requestedMarkers = mutableListOf<Triple<String, String, Boolean>>()
        val marker = TestMarker("external", "external")
        Backend.set(object : Backend by NoopBackend {
            override fun createMarker(key: String, name: String, isEnabled: Boolean): Marker {
                requestedMarkers += Triple(key, name, isEnabled)
                return marker
            }
        })
        val factory = BasicMarkerFactory()
        val external = factory.getMarker("external")
        external.add(factory.getMarker("child"))
        assertSame(marker, external.asSkrollMarker())
        assertEquals(listOf(Triple("external", "external", true)), requestedMarkers)
        assertFalse(external.asSkrollMarker().asSlf4jMarker().hasReferences())
    }

    private class TestMarker(override val key: String, override val name: String) : Marker {
        override var isEnabled = true
    }
}