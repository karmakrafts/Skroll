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

/** Supplies SLF4J adapters backed by named Skroll loggers, caching adapters by logger name. */
object SkrollSlf4jLoggerFactory : ILoggerFactory {
    private val loggers: ConcurrentHashMap<String, Skroll2Slf4jLoggerAdapter> = ConcurrentHashMap()

    override fun getLogger(name: String): Slf4jLogger {
        return loggers.getOrPut(name) {
            Skroll2Slf4jLoggerAdapter(Logger(name))
        }
    }
}