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

package dev.karmakrafts.skroll.ktor

import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.debug
import dev.karmakrafts.skroll.api.logger.error
import dev.karmakrafts.skroll.api.logger.info
import dev.karmakrafts.skroll.api.logger.trace
import dev.karmakrafts.skroll.api.logger.warn
import io.ktor.util.logging.LogLevel
import io.ktor.util.logging.Logger as KtorLogger

@PublishedApi
internal actual class KtorServerLoggerAdapter actual constructor(
    private val delegate: Logger
) : KtorLogger {
    override val level: LogLevel
        get() = delegate.level.asKtorLevel()

    actual override fun debug(message: String) = delegate.debug { message }
    actual override fun debug(message: String, cause: Throwable) = delegate.debug(cause) { message }
    actual override fun error(message: String) = delegate.error { message }
    actual override fun error(message: String, cause: Throwable) = delegate.error(cause) { message }
    actual override fun info(message: String) = delegate.info { message }
    actual override fun info(message: String, cause: Throwable) = delegate.info(cause) { message }
    actual override fun trace(message: String) = delegate.trace { message }
    actual override fun trace(message: String, cause: Throwable) = delegate.trace(cause) { message }
    actual override fun warn(message: String) = delegate.warn { message }
    actual override fun warn(message: String, cause: Throwable) = delegate.warn(cause) { message }
}