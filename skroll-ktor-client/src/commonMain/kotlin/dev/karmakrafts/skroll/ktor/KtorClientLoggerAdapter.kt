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

import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import io.ktor.client.plugins.logging.Logger as KtorLogger

@PublishedApi
internal class KtorClientLoggerAdapter( // @formatter:off
    private val delegate: Logger,
    private val targetLevel: Level
) : KtorLogger { // @formatter:on
    override fun log(message: String) = when (targetLevel) {
        Level.TRACE -> delegate.trace { message }
        Level.DEBUG -> delegate.debug { message }
        Level.INFO -> delegate.info { message }
        Level.WARN -> delegate.warn { message }
        Level.ERROR -> delegate.error { message }
        Level.FATAL -> delegate.fatal { message }
    }
}

/**
 * Returns a Ktor [io.ktor.client.plugins.logging.Logger] that delegates to this Lognity [Logger].
 *
 * This is a lightweight adapter so you can plug Lognity into Ktor APIs expecting a Ktor logger.
 * The returned logger will forward log messages to the underlying Lognity logger implementation.
 *
 * @param targetLevel The level at which all messages for the given client should be logged.
 */
@Suppress("NOTHING_TO_INLINE")
inline fun Logger.asKtorClientLogger(
    targetLevel: Level = Level.INFO
): KtorLogger = KtorClientLoggerAdapter(this, targetLevel)