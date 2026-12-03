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

import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.context.Context.Element
import kotlinx.coroutines.test.TestScope
import org.jetbrains.annotations.TestOnly

/**
 * Carries a coroutine test scope in a Skroll logger's [Context].
 *
 * [TestBackend.setupTestContext] inserts this element when [TestBackend.testScope] is set.
 *
 * @property scope Scope associated with logging in the current test.
 */
@TestOnly
data class TestScopeElement(val scope: TestScope) : Element {
    /**
     * Typed context key used to retrieve the test scope element.
     */
    companion object Key : Context.Key<TestScopeElement>

    override val key: Context.Key<*> = Key
}