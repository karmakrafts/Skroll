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

package dev.karmakrafts.skroll.io

import dev.karmakrafts.skroll.api.backend.Backend
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.Sink
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.writeString

internal class AsyncSink( // @formatter:off
    path: Path,
    deleteExisting: Boolean = false
) { // @formatter:on
    init {
        if (deleteExisting) SystemFileSystem.delete(path, mustExist = false)
    }

    private val sink: Sink = SystemFileSystem.sink(path, append = true).buffered()
    private val lock: Mutex = Mutex()
    private val channel: Channel<String> = Channel(Channel.UNLIMITED)

    private val job: Job = Backend.coroutineScope.launch {
        for (message in channel) {
            lock.withLock {
                sink.writeString(message)
            }
        }
    }

    fun write(value: String) {
        channel.trySend(value)
    }

    suspend fun writeSuspend(value: String) {
        channel.send(value)
    }

    suspend fun flushSuspend() = lock.withLock {
        sink.flush()
    }

    fun flush() = runBlocking {
        flushSuspend()
    }

    fun close() {
        channel.close()
        runBlocking {
            job.join()
            lock.withLock {
                sink.close()
            }
        }
    }
}