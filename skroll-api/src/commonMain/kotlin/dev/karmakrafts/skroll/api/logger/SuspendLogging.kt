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

import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.context.ContextSpec
import dev.karmakrafts.skroll.api.logger.Logger.CoroutineName
import dev.karmakrafts.skroll.api.logger.Logger.Name
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.CoroutineName as KxCoroutineName

/**
 * Derives through the current backend, adding the current coroutine name to copied logger metadata when available.
 *
 * Existing context mappings are copied first, a present coroutine name replaces existing name
 * metadata for [CoroutineName], and [contextSpec] runs last. If no coroutine name is present,
 * any copied coroutine-name element is retained. The source logger's name is passed separately
 * to the backend; its configuration and mutable state are not copied.
 *
 * @param contextSpec Final metadata additions or replacements, empty by default.
 * @return The logger returned by [Backend.createLogger].
 */
suspend inline fun Logger.deriveSuspend(crossinline contextSpec: ContextSpec = {}): Logger {
    val coroutineContext = currentCoroutineContext()
    val name = context[Name]?.name
    val coroutineName = coroutineContext[KxCoroutineName]?.name
    return Backend.createLogger(name) {
        valuesFrom(context)
        // Propagate coroutine name from coroutine context to log context if present
        coroutineName?.let(Logger::CoroutineName)?.let(::value)
        contextSpec()
    }
}
