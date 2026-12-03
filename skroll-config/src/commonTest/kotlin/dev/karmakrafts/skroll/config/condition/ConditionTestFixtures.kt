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

package dev.karmakrafts.skroll.config.condition

import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.context.EmptyContext
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.MessageProvider
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value

internal class ConditionTestLogger : Logger {
    override val config: Config = Config {}
    override val context: Context = EmptyContext
    override var level: Level = Level.INFO
    override var isEnabled: Boolean = true

    override fun log(level: Level, message: MessageProvider) = error("Unexpected logging")
    override fun log(marker: Marker?, level: Level, message: MessageProvider) = error("Unexpected logging")
}

internal class RecordingCondition(
    private val result: Boolean, override val name: RefOrValue<String?> = Value(null)
) : AbstractSerializableCondition() {
    data class Invocation(val logger: Logger, val level: Level, val message: String, val marker: Marker?)

    val invocations: MutableList<Invocation> = mutableListOf()

    override fun invoke(logger: Logger, level: Level, message: String, marker: Marker?): Boolean {
        invocations += Invocation(logger, level, message, marker)
        return result
    }
}