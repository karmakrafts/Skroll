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

package dev.karmakrafts.skroll.api.backend

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Checks the deprecated one-time backend installation guard. */
class BackendTest {
    /** Checks that resetting permits one initialization block and a second installation skips its block. */
    @Suppress("DEPRECATION")
    @Test
    fun `setOnce returns after first call`() {
        Backend.reset()
        var wasInvoked = false
        Backend.setOnce(NoopBackend) {
            wasInvoked = true
        }
        assertTrue(wasInvoked)
        wasInvoked = false
        Backend.setOnce(NoopBackend) {
            wasInvoked = true
        }
        assertFalse(wasInvoked)
    }
}