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
 * A lightweight container that carries structured context information for log events.
 */
interface Context {
    /**
     * A single piece of context information.
     *
     * Each element must expose the [key] that identifies the group it belongs to.
     */
    interface Element {
        /** The key that identifies this element's group within the context. */
        val key: Key<*>
    }

    /**
     * A type-safe key used to group and retrieve [Element]s of the same conceptual kind.
     *
     * A typical implementation is an `object` declaration per key, for example:
     *
     * object UserIdKey : Context.Key<UserId?>
     */
    interface Key<T : Element>

    /**
     * Returns all elements associated with this context.
     */
    val elements: Map<Key<*>, Element>

    /**
     * Returns the element associated with [key] or null if none exist.
     *
     * @param T The type of the element.
     * @param key The key to look up.
     * @return The element associated with the key, or null if not found.
     */
    operator fun <T : Element> get(key: Key<T>): T?

    /**
     * Creates a new context that contains the elements of this context plus those
     * from [other]. If the same [Key] appears in both, elements are merged; duplicates
     * (by equality) are de-duplicated.
     *
     * @param other The other context to merge with.
     * @return A new context containing elements from both contexts.
     */
    operator fun plus(other: Context): Context
}

/**
 * A [Context] with no elements.
 */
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
