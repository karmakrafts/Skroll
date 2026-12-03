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

package dev.karmakrafts.skroll.config

import dev.karmakrafts.skroll.api.backend.Backend
import kotlinx.io.Source
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/**
 * Decodes JSON from [source] and replaces the backend's default configuration specification.
 * The source remains open; runtime configuration conversion is deferred until the specification runs.
 *
 * @param source input whose remaining text is read by [SerializableConfig.load].
 */
fun Backend.setDefaultConfig(source: Source) {
    val config = SerializableConfig.load(source)
    configSpec = { config.applyConfig() }
}

/**
 * Opens [path], installs its JSON configuration as the backend default, and closes the file source.
 *
 * @param path configuration file in the system filesystem.
 */
fun Backend.setDefaultConfig(path: Path) {
    SystemFileSystem.source(path).use { source ->
        setDefaultConfig(source.buffered())
    }
}

/**
 * Loads a platform-specific JSON resource into the backend defaults, then invokes [block].
 * The previous defaults are not restored afterward, including when the block fails.
 *
 * @param path filesystem path on non-web targets and Node.js, bundle resource on Apple targets,
 * or fetch URL in a browser.
 * @param block action run after configuration loading succeeds.
 */
expect suspend fun Backend.withDefaultConfig( // @formatter:off
    path: String,
    block: suspend () -> Unit
) // @formatter:on