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
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.context.ContextSpec
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.NoopLogger
import dev.karmakrafts.skroll.api.marker.Marker
import java.util.UUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class Slf4jFactoryTest {
    @AfterTest
    fun cleanup() = Backend.reset()

    @Test
    fun loggerFactoryCachesAdaptersByName() {
        val requestedNames = mutableListOf<String?>()
        Backend.set(object : Backend by NoopBackend {
            override fun createLogger(name: String?, contextSpec: ContextSpec): Logger {
                requestedNames += name
                return object : Logger by NoopLogger {
                    override val context = Context { value(Logger.Name(name!!)) }
                }
            }
        })
        val name = UUID.randomUUID().toString()
        val first = SkrollSlf4jLoggerFactory.getLogger(name)
        assertSame(first, SkrollSlf4jLoggerFactory.getLogger(name))
        assertEquals(name, first.name)
        assertNotSame(first, SkrollSlf4jLoggerFactory.getLogger("$name.other"))
        assertEquals<List<String?>>(listOf(name, "$name.other"), requestedNames)
    }

    @Test
    fun markerFactorySharesDetachedMarkersAndRetainsEntriesAfterDetach() {
        Backend.set(object : Backend by NoopBackend {
            override fun createMarker(key: String, name: String, isEnabled: Boolean): Marker = object : Marker {
                override val key = key
                override val name = name
                override var isEnabled = isEnabled
            }
        })
        val name = UUID.randomUUID().toString()
        assertFalse(SkrollSlf4jMarkerFactory.exists(name))
        val marker = SkrollSlf4jMarkerFactory.getMarker(name)
        assertEquals(name, marker.name)
        assertTrue(SkrollSlf4jMarkerFactory.exists(name))
        assertSame(marker, SkrollSlf4jMarkerFactory.getMarker(name))
        assertSame(marker, SkrollSlf4jMarkerFactory.getDetachedMarker(name))
        assertTrue(SkrollSlf4jMarkerFactory.detachMarker(name))
        assertTrue(SkrollSlf4jMarkerFactory.exists(name))
        assertSame(marker, SkrollSlf4jMarkerFactory.getMarker(name))
        assertTrue(SkrollSlf4jMarkerFactory.detachMarker("$name.missing"))
        assertFalse(SkrollSlf4jMarkerFactory.exists("$name.missing"))
    }

    @Test
    fun serviceProviderExposesStableFactoriesAndIndependentMdcState() {
        val provider = SkrollSlf4jServiceProvider()
        provider.initialize()
        assertSame(SkrollSlf4jLoggerFactory, provider.getLoggerFactory())
        assertSame(SkrollSlf4jMarkerFactory, provider.getMarkerFactory())
        assertEquals("2.0.0", provider.getRequestedApiVersion())
        val mdc = provider.getMDCAdapter()
        assertSame(mdc, provider.getMDCAdapter())
        try {
            mdc.put("request", "42")
            provider.initialize()
            assertEquals("42", provider.getMDCAdapter().get("request"))
            assertNotSame(mdc, SkrollSlf4jServiceProvider().getMDCAdapter())
        }
        finally {
            mdc.clear()
        }
    }
}