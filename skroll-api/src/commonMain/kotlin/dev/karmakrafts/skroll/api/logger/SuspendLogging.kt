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
 * Creates a new [Logger] that derives from this instance within a coroutine.
 *
 * This function is similar to [derive], but it is a suspend function and automatically
 * propagates the current [CoroutineName] from the [currentCoroutineContext] to the new logger's
 * context if it is present.
 *
 * The derived logger keeps the same name as this logger (if any) and starts with a copy
 * of this logger's Context. The provided [contextSpec] is then applied on top, allowing you
 * to add or override context values for the derived instance without mutating the original.
 *
 * @param contextSpec A Context builder that augments the copied context for the derived logger.
 * @return A new Logger sharing the same name and configuration, with an extended Context including the coroutine name.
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
