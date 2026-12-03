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

import dev.karmakrafts.skroll.config.appender.ConsoleAppender
import dev.karmakrafts.skroll.config.appender.SystemConsoleAppender
import dev.karmakrafts.skroll.config.appender.SystemLogAppender
import dev.karmakrafts.skroll.config.condition.CoroutineNameCondition
import dev.karmakrafts.skroll.config.condition.LevelCondition
import dev.karmakrafts.skroll.config.condition.LoggerNameCondition
import dev.karmakrafts.skroll.config.condition.MarkerCondition
import dev.karmakrafts.skroll.config.condition.MessageCondition
import dev.karmakrafts.skroll.config.extension.ConfigExtension
import dev.karmakrafts.skroll.config.extension.ConfigExtensionRegistrar
import dev.karmakrafts.skroll.config.override.CoroutineNameOverrideCondition
import dev.karmakrafts.skroll.config.override.LoggerNameOverrideCondition
import dev.karmakrafts.skroll.config.override.MarkerOverrideCondition

internal expect fun ConfigExtensionRegistrar.registerPlatformAppenderTypes()

internal expect fun ConfigExtensionRegistrar.registerNonWebAppenderTypes()

/**
 * Registers core console appenders, platform-specific sinks, filter predicates, and logger overrides.
 * File and rolling-file descriptions are registered on targets providing the non-web implementation,
 * but not on web or WASI targets. Install with `SerializableConfig uses CoreConfigExtension`
 * before configuration serializers are first accessed.
 */
object CoreConfigExtension : ConfigExtension {
    private fun ConfigExtensionRegistrar.registerAppenderTypes() {
        // Regular console appender which writes to stdout and stderr
        registerAppenderType<ConsoleAppender> { (val pattern, val filter, val name), formatter ->
            consoleAppender(pattern.resolve(), formatter, filter.resolve(), name.resolve())
        }
        // System specific console appender, which may provide additional functionality
        registerAppenderType<SystemConsoleAppender> { (val pattern, val filter, val name), formatter ->
            systemConsoleAppender(pattern.resolve(), formatter, filter.resolve(), name.resolve())
        }
        // System specific appender for the systems underlying log mechanism if present, console otherwise
        registerAppenderType<SystemLogAppender> { (val pattern, val filter, val name), formatter ->
            systemLogAppender(pattern.resolve(), formatter, filter.resolve(), name.resolve())
        }
        registerPlatformAppenderTypes()
        registerNonWebAppenderTypes()
    }

    private fun ConfigExtensionRegistrar.registerConditionTypes() {
        registerConditionType<LevelCondition>()
        registerConditionType<MarkerCondition>()
        registerConditionType<MessageCondition>()
        registerConditionType<LoggerNameCondition>()
        registerConditionType<CoroutineNameCondition>()
    }

    private fun ConfigExtensionRegistrar.registerOverrideConditionTypes() {
        registerOverrideConditionType<LoggerNameOverrideCondition>()
        registerOverrideConditionType<MarkerOverrideCondition>()
        registerOverrideConditionType<CoroutineNameOverrideCondition>()
    }

    override fun ConfigExtensionRegistrar.register() {
        registerAppenderTypes()
        registerConditionTypes()
        registerOverrideConditionTypes()
    }
}