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
import java.util.concurrent.ConcurrentLinkedDeque
import org.slf4j.Marker as Slf4jMarker

internal class Slf4jMarkerAdapter(
    val delegate: Marker
) : Slf4jMarker {
    private val children: ConcurrentLinkedDeque<Slf4jMarker> = ConcurrentLinkedDeque()

    override fun getName(): String = delegate.name

    @Deprecated("Deprecated in Java")
    override fun add(reference: Slf4jMarker) {
        if (reference in children) return
        children += reference
    }

    @Deprecated("Deprecated in Java")
    override fun remove(reference: Slf4jMarker): Boolean {
        if (reference !in children) return false
        children -= reference
        return true
    }

    @Deprecated("Deprecated in favour of hasReferences()", replaceWith = ReplaceWith("hasReferences()"))
    override fun hasChildren(): Boolean = children.isNotEmpty()

    @Deprecated("Deprecated in Java")
    override fun hasReferences(): Boolean = children.isNotEmpty()

    @Deprecated("Deprecated in Java")
    override fun iterator(): Iterator<Slf4jMarker> = children.iterator()

    @Deprecated("Deprecated in Java")
    override fun contains(other: Slf4jMarker): Boolean = other in children

    @Deprecated("Deprecated in Java")
    override fun contains(name: String): Boolean = children.any { it.name == name }
}

/** Creates an SLF4J marker backed by this marker, with an initially empty reference collection. */
fun Marker.asSlf4jMarker(): Slf4jMarker = Slf4jMarkerAdapter(this)

/**
 * Unwraps a Skroll-backed marker, or obtains a Skroll marker using this marker's name.
 * References from an unrelated SLF4J marker are not copied.
 */
fun Slf4jMarker.asSkrollMarker(): Marker = when (this) {
    is Slf4jMarkerAdapter -> delegate
    else -> Marker(name)
}