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

@file:OptIn(ExperimentalLoggingApi::class)

package dev.karmakrafts.skroll.logstash

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.api.logger.Level
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

/** Exercises shared queue admission from blocking and suspending producers on multiple threads. */
@OptIn(ExperimentalLoggingApi::class)
class LogstashConcurrencyTest {
    /** Verifies all 800 events arrive exactly once and remain ordered within each of eight producers. */
    @Test
    fun concurrentProducersPreserveEachProducersOrderWithoutLosingEvents() = runBlocking {
        val socket = RecordingSocket()
        val appender = LogstashAppender(
            LogstashConfig(
            destinations = listOf(LogstashDestination("localhost")),
            ringBufferSize = 16,
            appendTimeout = (-1).seconds,
            socketFactory = LogstashSocketFactory { _, _ -> socket }),
            LogstashEncoder { (it.message + "\n").encodeToByteArray() })
        try {
            withTimeout(15.seconds) {
                coroutineScope {
                    repeat(8) { producer ->
                        launch(Dispatchers.Default) {
                            val logger = TestLogger()
                            repeat(100) { index ->
                                if (producer % 2 == 0) appender.append(logger, Level.INFO, "$producer:$index", null)
                                else appender.appendSuspend(logger, Level.INFO, "$producer:$index", null)
                            }
                        }
                    }
                }
                appender.flushSuspend()
                appender.stopSuspend()
                val messages = socket.writes.joinToString("").lineSequence().filter { it.isNotEmpty() }.toList()
                assertEquals(800, messages.size)
                assertEquals(800, messages.toSet().size)
                repeat(8) { producer ->
                    assertEquals((0 until 100).map { "$producer:$it" }, messages.filter { it.startsWith("$producer:") })
                }
                assertEquals(0, appender.droppedEventCount)
            }
        }
        finally {
            appender.stopSuspend()
        }
    }
}