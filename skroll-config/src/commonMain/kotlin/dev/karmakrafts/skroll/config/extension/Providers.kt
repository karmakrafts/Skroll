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

package dev.karmakrafts.skroll.config.extension

import dev.karmakrafts.skroll.config.SerializableConfig

/**
 * Computes a named reference's value each time that reference is resolved.
 *
 * @param T supplied value type.
 */
typealias Provider<T> = () -> T

/**
 * Resolves a template name using the receiver configuration as context.
 * The argument is the name after the prefix, not the complete reference expression.
 *
 * @param T resolved template value type.
 */
typealias TemplateProvider<T> = SerializableConfig.(String) -> T

/**
 * Looks up a built-in token, such as an enum entry name in a template argument.
 *
 * @param T value produced for the token.
 */
typealias BuiltinProvider<T> = (String) -> T