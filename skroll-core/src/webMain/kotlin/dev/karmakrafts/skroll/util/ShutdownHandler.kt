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

import web.events.EventHandler
import web.window.window

internal actual object ShutdownHandler {
    private val hooks: ArrayList<Pair<() -> Unit, Int>> = ArrayList()

    init {
        registerAutomaticShutdown()
    }

    private fun registerAutomaticShutdown() {
        if (isNode) { // When we are running under Node, we need to insert signal handlers
            val process = getProcess()
            process.on("SIGINT", ::invokeAll)
            process.on("SIGTERM", ::invokeAll)
            process.on("exit", ::invokeAll)
            return
        }
        // Otherwise use the browser API
        window.onbeforeunload = EventHandler { invokeAll() }
    }

    actual fun register(block: () -> Unit, priority: Int) {
        hooks += block to priority
    }

    actual fun invokeAll() {
        for ([hook, _] in hooks.sortedBy(Pair<() -> Unit, Int>::second)) hook()
    }
}