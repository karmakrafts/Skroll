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

package dev.karmakrafts.skroll.slf4j

import dev.karmakrafts.skroll.api.logger.Logger
import org.slf4j.ILoggerFactory
import java.util.concurrent.ConcurrentHashMap
import org.slf4j.Logger as Slf4jLogger

/**
 * SLF4J [ILoggerFactory] implementation backed by Lognity.
 *
 * This factory is discovered and used by SLF4J to create loggers. It will return
 * one [org.slf4j.Logger] per logger name and internally delegate all calls to the
 * corresponding Lognity [Logger].
 */
object LognitySlf4jLoggerFactory : ILoggerFactory {
    private val loggers: ConcurrentHashMap<String, LognitySlf4jLogger> = ConcurrentHashMap()

    /**
     * Returns an SLF4J logger for the given [name].
     *
     * The returned logger is cached per-name and bridges to a Lognity logger instance.
     */
    override fun getLogger(name: String): Slf4jLogger {
        return loggers.getOrPut(name) {
            LognitySlf4jLogger(Logger(name))
        }
    }
}