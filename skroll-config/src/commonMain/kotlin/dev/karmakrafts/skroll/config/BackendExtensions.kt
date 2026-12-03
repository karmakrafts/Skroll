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
 * Sets the default configuration for the [Backend] from the given [Source].
 *
 * @param source the source containing the JSON configuration.
 */
fun Backend.setDefaultConfig(source: Source) {
    val config = SerializableConfig.load(source)
    configSpec = { config.applyConfig() }
}

/**
 * Sets the default configuration for the [Backend] from the given [Path].
 *
 * @param path the path to the JSON configuration file.
 */
fun Backend.setDefaultConfig(path: Path) {
    SystemFileSystem.source(path).use { source ->
        setDefaultConfig(source.buffered())
    }
}

/**
 * Executes the given [block] with the default configuration loaded from the given [path].
 *
 * @param path the path to the JSON configuration file.
 * @param block the block to execute.
 */
expect suspend fun Backend.withDefaultConfig( // @formatter:off
    path: String,
    block: suspend () -> Unit
) // @formatter:on