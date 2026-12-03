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

package dev.karmakrafts.skroll.api.marker

import dev.karmakrafts.skroll.api.backend.Backend

/** Named event tag with mutable enablement, used by backends, filters, and formatters. */
interface Marker {
    /** Lookup identifier used by backend implementations that cache markers. */
    val key: String

    /** Display name available to formatters; it may differ from the lookup key. */
    val name: String

    /**
     * Whether events carrying this marker are eligible for logging; other logger and destination filters still apply.
     */
    var isEnabled: Boolean
}

/**
 * Obtains a marker from the currently selected [Backend]; identity reuse is backend-defined.
 *
 * @param key Lookup identifier for the marker.
 * @param name Display name, defaulting to [key].
 * @param isEnabled Requested initial enablement, `true` by default.
 * @return The backend-provided marker.
 */
@Suppress("NOTHING_TO_INLINE")
inline fun Marker( // @formatter:off
    key: String,
    name: String = key,
    isEnabled: Boolean = true
): Marker = Backend.createMarker(key, name, isEnabled) // @formatter:on