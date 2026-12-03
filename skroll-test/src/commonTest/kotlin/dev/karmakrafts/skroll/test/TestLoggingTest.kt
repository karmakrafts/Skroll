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

package dev.karmakrafts.skroll.test

import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.deriveSuspend
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * Exercises synchronous and coroutine-based logging through [TestBackend].
 */
class TestLoggingTest {
    private fun Logger.printTestMessages() {
        trace { "Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam" }
        debug { "Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam" }
        info { "Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam" }
        warn { "Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam" }
        error { "Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam" }
        fatal { "Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam" }
    }

    /** Installs the shared test backend before each logging scenario. */
    @BeforeTest
    fun setup() {
        Backend.set(TestBackend)
    }

    /** Emits messages at every severity through a synchronously created logger. */
    @Test
    fun `Blocking test`() {
        val logger = Logger()
        for (i in 0..<10) {
            logger.printTestMessages()
        }
    }

    /** Emits messages from a child coroutine with its name captured in the logger context. */
    @Test
    fun `Suspending test`() = runTest {
        TestBackend.withTestScope {
            launch(testScheduler + CoroutineName("Test Coroutine")) {
                val logger = Logger().deriveSuspend() // Capture name from current coroutine
                for (i in 0..<10) {
                    logger.printTestMessages()
                }
            }.join()
        }
    }
}