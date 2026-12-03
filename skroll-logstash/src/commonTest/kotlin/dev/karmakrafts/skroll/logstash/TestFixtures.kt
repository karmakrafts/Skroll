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

package dev.karmakrafts.skroll.logstash

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.MessageProvider
import dev.karmakrafts.skroll.api.marker.Marker

internal class TestLogger : Logger {
    override val config = Config {}
    override val context = Context { value(Logger.Name("test.logger")) }
    override var level = Level.TRACE
    override var isEnabled = true
    override fun log(level: Level, message: MessageProvider) = Unit
    override fun log(marker: Marker?, level: Level, message: MessageProvider) = Unit
}

@OptIn(ExperimentalLoggingApi::class)
internal class RecordingSocket(
    private val writeAction: suspend (ByteArray) -> Unit = {}
) : LogstashSocket {
    override var isClosed = false
    val writes = mutableListOf<String>()
    var flushes = 0
    override suspend fun write(bytes: ByteArray) {
        check(!isClosed)
        writeAction(bytes)
        writes += bytes.decodeToString()
    }

    override suspend fun flush() {
        flushes++
    }

    override fun close() {
        isClosed = true
    }
}