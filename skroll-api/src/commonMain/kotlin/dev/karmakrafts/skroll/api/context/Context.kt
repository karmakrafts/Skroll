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

package dev.karmakrafts.skroll.api.context

import dev.karmakrafts.skroll.api.context.Context.Element
import dev.karmakrafts.skroll.api.context.Context.Key

/**
 * Structured logger metadata indexed by typed keys, with at most one element per key.
 *
 * Combining contexts uses right-hand replacement, not a collection of values under each key.
 */
interface Context {
    /** One metadata value identified by [key]; adding another element with the same key replaces it. */
    interface Element {
        /** Key under which this value is stored; its declared element type must match this value. */
        val key: Key<*>
    }

    /**
     * Typed lookup key for a context element. Equality and hashing determine key identity.
     *
     * @param T Element type that must be stored under this key.
     */
    interface Key<T : Element>

    /** All metadata indexed by key, exposed as a read-only map. */
    val elements: Map<Key<*>, Element>

    /**
     * Looks up the element stored under [key], returning `null` if absent.
     *
     * @param T Element type associated with the key.
     * @param key Typed metadata key to retrieve.
     */
    operator fun <T : Element> get(key: Key<T>): T?

    /**
     * Combines this metadata with [other], using the element from [other] for any shared key. Neither input is
     * modified.
     */
    operator fun plus(other: Context): Context
}

/** Empty metadata context; lookup returns `null` and adding another context returns that context unchanged. */
object EmptyContext : Context {
    override val elements: Map<Key<*>, Element> = emptyMap()
    override fun <T : Element> get(key: Key<T>): T? = null
    override fun plus(other: Context): Context = other
}

internal data class DefaultContext(
    override val elements: Map<Key<*>, Element>
) : Context {
    @Suppress("UNCHECKED_CAST")
    override fun <T : Element> get(key: Key<T>): T? {
        return elements[key] as? T
    }

    override fun plus(other: Context): Context = DefaultContext(
        HashMap<Key<*>, Element>().apply {
            this += elements
            this += other.elements
        },
    )
}
