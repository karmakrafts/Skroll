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
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

/** Metadata DSL receiver that starts empty and replaces existing elements whenever a key is assigned again. */
@ContextDsl
class ContextBuilder @PublishedApi internal constructor() {
    private val values: HashMap<Key<*>, Element> = HashMap()

    /** Copies [context] mappings into this builder, replacing values for keys already present. */
    fun valuesFrom(context: Context) {
        values += context.elements
    }

    /**
     * Overlays [values] using their map keys. Callers must keep each key consistent with its element and declared type.
     */
    fun values(values: Map<Key<*>, Element>) {
        this.values += values
    }

    /** Overlays the supplied [values] map, replacing existing mappings with the same keys. */
    operator fun plusAssign(values: Map<Key<*>, Element>) = values(values)

    /** Adds [values] in iteration order under each element's key; the last value for a repeated key wins. */
    fun values(values: Iterable<Element>) {
        for (value in values) {
            this += value
        }
    }

    /**
     * Adds the iterable [values] under their element keys in iteration order, replacing earlier values for repeated
     * keys.
     */
    operator fun plusAssign(values: Iterable<Element>) = values(values)

    /**
     * Stores [value] under its own key, replacing any previous element for that key.
     *
     * @param T Type of metadata element to store.
     */
    fun <T : Element> value(value: T) {
        values[value.key] = value
    }

    /**
     * Stores [value] under its own key using assignment syntax, replacing the previous element.
     *
     * @param T Type of metadata element to store.
     */
    operator fun <T : Element> plusAssign(value: T) = value(value)

    @PublishedApi
    internal fun build(): Context = DefaultContext(values)
}

/** Metadata-building action executed with a [ContextBuilder] receiver. */
typealias ContextSpec = ContextBuilder.() -> Unit

/**
 * Runs [spec] exactly once on a fresh, empty builder and returns the resulting context.
 *
 * The context exposes read-only mappings, but does not deep-copy its elements or defensively copy
 * the builder's map. The builder should not be retained and mutated after this call.
 */
inline fun Context(spec: ContextSpec): Context {
    contract {
        callsInPlace(spec, InvocationKind.EXACTLY_ONCE)
    }
    return ContextBuilder().apply(spec).build()
}