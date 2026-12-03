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

/**
 * Builder used to create a [Context] via a small DSL.
 */
@ContextDsl
class ContextBuilder @PublishedApi internal constructor() {
    private val values: HashMap<Key<*>, Element> = HashMap()

    /**
     * Copies all elements from the given [context] into this builder.
     *
     * Elements are merged by their [Key].
     */
    fun valuesFrom(context: Context) {
        values += context.elements
    }

    /**
     * Adds multiple elements grouped by key.
     */
    fun values(values: Map<Key<*>, Element>) {
        this.values += values
    }

    /**
     * DSL alias for [values].
     */
    operator fun plusAssign(values: Map<Key<*>, Element>) = values(values)

    /**
     * Adds all given elements by their associated key.
     */
    fun values(values: Iterable<Element>) {
        for (value in values) {
            this += value
        }
    }

    /**
     * DSL alias for [values].
     */
    operator fun plusAssign(values: Iterable<Element>) = values(values)

    /**
     * Adds the given [value].
     *
     * @param T The type of the element.
     * @param value The element to add.
     */
    fun <T : Element> value(value: T) {
        values[value.key] = value
    }

    /**
     * DSL alias for [value].
     *
     * @param T The type of the element.
     * @param value The element to add.
     */
    operator fun <T : Element> plusAssign(value: T) = value(value)

    @PublishedApi
    internal fun build(): Context = DefaultContext(values)
}

/**
 * Type alias for a Context builder specification used by [Context].
 */
typealias ContextSpec = ContextBuilder.() -> Unit

/**
 * Creates a new immutable [Context] using the provided [spec] DSL.
 *
 * Example:
 *
 * ```kotlin
 * val ctx = Context {
 *     this += UserId("42")
 * }
 * ```
 *
 * @param spec The DSL specification to build the context.
 * @return A new [Context] instance.
 */
inline fun Context(spec: ContextSpec): Context {
    contract {
        callsInPlace(spec, InvocationKind.EXACTLY_ONCE)
    }
    return ContextBuilder().apply(spec).build()
}