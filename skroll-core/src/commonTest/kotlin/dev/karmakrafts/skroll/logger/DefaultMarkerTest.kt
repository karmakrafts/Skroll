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

package dev.karmakrafts.skroll.logger

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DefaultMarkerTest {
    @Test
    fun exposesIdentityAndMutableEnableState() {
        val marker = DefaultMarker("request", "Request", false)
        assertEquals("request", marker.key)
        assertEquals("Request", marker.name)
        assertFalse(marker.isEnabled)
        marker.isEnabled = true
        assertTrue(marker.isEnabled)
        marker.isEnabled = false
        assertFalse(marker.isEnabled)
        assertEquals("LogMarker(request/Request)", marker.toString())
    }

    @Test
    fun equalityIncludesKeyNameAndCurrentEnableState() {
        val marker = DefaultMarker("key", "name", true)
        val equal = DefaultMarker("key", "name", true)
        assertEquals(marker, equal)
        assertEquals(marker.hashCode(), equal.hashCode())
        assertNotEquals(marker, DefaultMarker("other", "name", true))
        assertNotEquals(marker, DefaultMarker("key", "other", true))
        equal.isEnabled = false
        assertNotEquals(marker, equal)
        assertFalse(marker.equals(null))
        assertFalse(marker.equals("key"))
    }
}