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

package dev.karmakrafts.skroll.api.logger

/**
 * Deferred message computation with a [Logger] context parameter and [MessageScope] receiver.
 *
 * The result may be any nullable value; the consuming logging implementation determines
 * when it is evaluated and how it is formatted.
 */
typealias MessageProvider = context(Logger) MessageScope.() -> Any?

/** Evaluates this provider immediately with [logger] as its context and the shared [MessageScope] receiver. */
operator fun MessageProvider.invoke(logger: Logger): Any? = this(logger, MessageScope)