/*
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

import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.EmptyContext
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.MessageProvider
import dev.karmakrafts.skroll.api.logger.invoke
import dev.karmakrafts.skroll.api.marker.Marker
import kotlin.test.Test
import kotlin.test.assertEquals

class KtorClientLoggerAdapterTest {
    @Test
    fun defaultTargetIsInfoAndPreservesMultilineMessage() {
        val logger = RecordingLogger()
        logger.asKtorClientLogger().log("GET /path\nbody {}")
        assertEquals(listOf(Level.INFO to "GET /path\nbody {}"), logger.events)
    }

    @Test
    fun everyConfiguredTargetDelegatesWithoutEvaluatingMessageEagerly() {
        val logger = RecordingLogger()
        for (level in Level.entries) logger.asKtorClientLogger(level).log(level.name)
        assertEquals(Level.entries.map { it to it.name }, logger.events)
        logger.events.clear()
        logger.evaluate = false
        logger.asKtorClientLogger(Level.ERROR).log("deferred")
        assertEquals(0, logger.events.size)
        assertEquals("deferred", logger.pending!!(logger))
        assertEquals(Level.ERROR, logger.pendingLevel)
    }

    @Test
    fun existingAdapterFollowsMutableDelegateFiltering() {
        val logger = RecordingLogger()
        val adapter = logger.asKtorClientLogger(Level.WARN)
        logger.level = Level.ERROR
        adapter.log("filtered")
        logger.level = Level.INFO
        adapter.log("accepted")
        logger.isEnabled = false
        adapter.log("disabled")
        logger.isEnabled = true
        adapter.log("")
        assertEquals(listOf(Level.WARN to "accepted", Level.WARN to ""), logger.events)
        assertEquals(Level.INFO, logger.level)
    }

    private class RecordingLogger : Logger {
        override val config = Config {}
        override val context = EmptyContext
        override var level = Level.TRACE
        override var isEnabled = true
        val events = mutableListOf<Pair<Level, String>>()
        var evaluate = true
        var pending: MessageProvider? = null
        var pendingLevel: Level? = null
        override fun log(level: Level, message: MessageProvider) = log(null, level, message)
        override fun log(marker: Marker?, level: Level, message: MessageProvider) {
            if (!isEnabled || level < this.level || marker?.isEnabled == false) return
            pending = message
            pendingLevel = level
            if (evaluate) events += level to message(this).toString()
        }
    }
}