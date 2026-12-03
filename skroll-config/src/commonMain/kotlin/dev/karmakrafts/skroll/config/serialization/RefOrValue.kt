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

package dev.karmakrafts.skroll.config.serialization

import dev.karmakrafts.skroll.config.SerializableConfig
import kotlinx.serialization.Serializable

/**
 * Configuration value represented as a literal, a provider reference, a template, or interpolated text.
 *
 * @param T resolved value type.
 */
@Serializable(with = RefOrValueSerializer::class)
sealed interface RefOrValue<out T> {
    /**
     * Looks up and invokes a named provider on every resolution; a missing provider fails.
     *
     * @param T result type expected from the provider.
     * @property name case-sensitive provider registration key.
     */
    data class Ref<out T>(val name: String) : RefOrValue<T> {
        override fun resolve(): T {
            return checkNotNull(SerializableConfig.extensionRegistrar.findProvider<T>(name)) {
                "Could not resolve provider for config reference '$name'"
            }()
        }
    }

    /**
     * Configuration-aware reference resolved only through [resolveTemplate].
     * Direct resolution, including use as an interpolated string segment, fails.
     *
     * @param T result type expected from the template provider.
     * @property prefix case-sensitive template provider registration key.
     * @property name template identifier passed to the provider.
     * @property parameters parsed arguments retained for serialization; not passed to the provider by resolution.
     */
    data class TemplateRef<out T>(
        val prefix: String, val name: String, val parameters: List<RefOrValue<*>> = emptyList()
    ) : RefOrValue<T> {
        override fun resolve(): T = error("TemplateRef cannot be resolved directly or as part of a string")

        override fun resolveTemplate(config: SerializableConfig): T {
            return checkNotNull(SerializableConfig.extensionRegistrar.findTemplateProvider<T>(prefix)) {
                "Could not resolve template provider for config reference '$prefix:$name'"
            }(config, name)
        }
    }

    /**
     * Literal returned unchanged by either resolution method.
     *
     * @param T literal value type.
     * @property value stored literal, including null when allowed by [T].
     */
    data class Value<out T>(val value: T) : RefOrValue<T> {
        override fun resolve(): T = value
    }

    /**
     * Text formed by resolving each segment directly and concatenating its string representation.
     *
     * @property segments ordered literals or references; template segments cannot be resolved this way.
     */
    data class LerpedString(val segments: List<RefOrValue<*>>) : RefOrValue<String> {
        override fun resolve(): String = segments.joinToString("") { seg -> seg.resolve().toString() }
    }

    /**
     * Obtains a literal or invokes a provider without configuration context.
     * [TemplateRef] rejects this operation; references are not cached.
     *
     * @return the current resolved value.
     */
    fun resolve(): T

    /**
     * Resolves a template against [config], or delegates to [resolve] for other representations.
     *
     * @param config receiver supplied to a template provider.
     * @return the template result or directly resolved value.
     */
    fun resolveTemplate(config: SerializableConfig): T = resolve()

}