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
 * A provider that supplies a value.
 */
typealias Provider<T> = () -> T

/**
 * A provider that supplies a value based on a template string and the current configuration.
 */
typealias TemplateProvider<T> = SerializableConfig.(String) -> T

/**
 * A provider for built-in values identified by a string.
 */
typealias BuiltinProvider<T> = (String) -> T