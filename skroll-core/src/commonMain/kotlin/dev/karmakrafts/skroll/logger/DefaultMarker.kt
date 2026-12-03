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

package dev.karmakrafts.skroll.logger

import dev.karmakrafts.skroll.api.marker.Marker
import kotlin.concurrent.atomics.AtomicBoolean

/**
 * Marker with fixed identity strings and an atomically mutable enable state.
 *
 * Equality compares key, name, and current enable state against any [Marker];
 * the hash code uses only the key. Its equality can therefore change after creation.
 *
 * @param key Marker lookup key and source of its hash code.
 * @param name Display name carried to formatters and output destinations.
 * @param isEnabled Initial state controlling whether marked events may be logged.
 */
class DefaultMarker( // @formatter:off
    override val key: String,
    override val name: String,
    isEnabled: Boolean
) : Marker { // @formatter:on
    private val _isEnabled: AtomicBoolean = AtomicBoolean(isEnabled)
    override var isEnabled: Boolean
        get() = _isEnabled.load()
        set(value) {
            _isEnabled.store(value)
        }

    override fun equals(other: Any?): Boolean {
        return when (other) {
            is Marker -> other.key == key && other.name == name && other.isEnabled == isEnabled
            else -> false
        }
    }

    override fun hashCode(): Int = key.hashCode()
    override fun toString(): String = "LogMarker($key/$name)"
}