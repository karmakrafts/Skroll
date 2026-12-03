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

@file:JvmName("BackendExtensionsJvm")

package dev.karmakrafts.skroll.config

import dev.karmakrafts.skroll.api.backend.Backend
import kotlinx.io.files.Path
import kotlin.jvm.JvmName

/**
 * Installs JSON defaults from the system filesystem before invoking [block].
 * The previous defaults are not restored on completion or failure.
 *
 * @param path configuration file path.
 * @param block action run after loading succeeds.
 */
actual suspend fun Backend.withDefaultConfig( // @formatter:off
    path: String,
    block: suspend () -> Unit
) {  // @formatter:on
    setDefaultConfig(Path(path))
    block()
}