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

package dev.karmakrafts.skroll.slf4j

import dev.karmakrafts.skroll.api.marker.Marker
import org.slf4j.IMarkerFactory
import java.util.concurrent.ConcurrentHashMap
import org.slf4j.Marker as Slf4jMarker

/**
 * Caches SLF4J marker adapters by name, each backed by a Skroll marker.
 *
 * Detached-marker requests use the same cache, and detaching reports success without removing entries.
 */
object SkrollSlf4jMarkerFactory : IMarkerFactory {
    private val markers: ConcurrentHashMap<String, Slf4jMarkerAdapter> = ConcurrentHashMap()

    override fun getMarker(name: String): Slf4jMarker {
        return markers.getOrPut(name) {
            Slf4jMarkerAdapter(Marker(name))
        }
    }

    override fun exists(name: String): Boolean = markers.containsKey(name)

    override fun detachMarker(name: String): Boolean = true

    override fun getDetachedMarker(name: String): Slf4jMarker = getMarker(name)
}