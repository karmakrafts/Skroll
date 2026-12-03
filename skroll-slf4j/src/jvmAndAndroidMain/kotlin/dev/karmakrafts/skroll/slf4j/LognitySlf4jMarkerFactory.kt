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
 * SLF4J [IMarkerFactory] implementation backed by Lognity markers.
 *
 * It provides and caches SLF4J [org.slf4j.Marker] instances and bridges them to
 * Lognity's [Marker].
 */
object LognitySlf4jMarkerFactory : IMarkerFactory {
    private val markers: ConcurrentHashMap<String, LognitySlf4jMarker> = ConcurrentHashMap()

    /** Returns a bridged SLF4J marker for the given [name]. */
    override fun getMarker(name: String): Slf4jMarker {
        return markers.getOrPut(name) {
            LognitySlf4jMarker(Marker(name))
        }
    }

    /** Whether a marker with [name] exists in the local cache. */
    override fun exists(name: String): Boolean = markers.containsKey(name)

    /** No-op detach, kept for SLF4J API compatibility. Always returns true. */
    override fun detachMarker(name: String): Boolean = true

    /** Returns a non-cached marker instance for [name]. */
    override fun getDetachedMarker(name: String): Slf4jMarker = getMarker(name)
}