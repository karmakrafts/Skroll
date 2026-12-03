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

package dev.karmakrafts.skroll.util

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.staticCFunction
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import platform.posix.atexit

@OptIn(ExperimentalForeignApi::class)
internal actual object ShutdownHandler {
    private val hooks: ArrayList<Pair<() -> Unit, Int>> = ArrayList()
    private val mutex: Mutex = Mutex()

    init {
        atexit(
            staticCFunction<Unit> {
                // Need full qualifier here because of volatile closure
                val handler = ShutdownHandler // To prevent formatter from removing ref
                handler.invokeAll()
            },
        )
    }

    actual fun invokeAll() {
        runBlocking {
            mutex.withLock {
                for ([hook, _] in hooks.sortedBy(Pair<() -> Unit, Int>::second)) hook()
            }
        }
    }

    actual fun register(block: () -> Unit, priority: Int) {
        runBlocking {
            mutex.withLock {
                hooks += block to priority
            }
        }
    }
}
