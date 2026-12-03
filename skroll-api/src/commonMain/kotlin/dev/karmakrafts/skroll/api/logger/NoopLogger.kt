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

package dev.karmakrafts.skroll.api.logger

import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.context.EmptyContext
import dev.karmakrafts.skroll.api.marker.Marker

/**
 * Shared logger that discards submissions without evaluating their message providers.
 *
 * Its context is empty. Level starts at INFO and enablement at `false`; changing either property
 * does not make it emit output. Configuration has no appenders, so the inherited flush does nothing.
 */
object NoopLogger : Logger {
    override val config: Config = Config()
    override val context: Context = EmptyContext
    override var level: Level = Level.INFO
    override var isEnabled: Boolean = false

    override fun log(level: Level, message: MessageProvider) = Unit
    override fun log(marker: Marker?, level: Level, message: MessageProvider) = Unit
}