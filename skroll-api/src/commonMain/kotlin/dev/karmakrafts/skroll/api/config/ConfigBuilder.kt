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

package dev.karmakrafts.skroll.api.config

import dev.karmakrafts.skroll.api.appender.Appender
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.sanitization.SanitizationMode
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

/**
 * A builder class for creating a new [Config] instance
 * using a simple DSL.
 */
@ConfigDsl
class ConfigBuilder @PublishedApi internal constructor() {
    /**
     * The initial log level used by the logger instance(s)
     * using this config.
     */
    var level: Level = Level.default

    /**
     * The initial enable state applied to the logger instance(s)
     * using this config.
     */
    var isEnabled: Boolean = true

    /**
     * How any type of secret in log messages should be treated.
     */
    var sanitizationMode: SanitizationMode = SanitizationMode.OBFUSCATE

    private val appenders: ArrayList<Appender> = ArrayList()
    private val overrides: ArrayList<Override> = ArrayList()

    @PublishedApi
    internal var levelColors: LevelColors = LevelColors.optimal()

    /**
     * Copies all config properties from the given [Config] instance
     * into this builder instance.
     *
     * @param config The config from which to copy all properties into this builder instance.
     * @return This builder instance.
     */
    fun setFrom(config: Config): ConfigBuilder {
        level = config.initialLevel
        isEnabled = config.initialEnableState
        appenders += config.appenders
        overrides += config.overrides
        sanitizationMode = config.sanitizationMode
        return this
    }

    /**
     * Override the optimal default level colors of this configuration.
     *
     * @param colors The level colors to use on top of the default ones.
     */
    fun levelColors(colors: LevelColors) {
        levelColors += colors
    }

    /**
     * Override the optimal default level colors of this configuration.
     *
     * @param spec The level colors spec to use on top of the default one.
     */
    inline fun levelColors(spec: LevelColorsSpec) {
        levelColors += LevelColors(spec)
    }

    /**
     * Adds a new appender instance to this logger config if not already present.
     *
     * @param appender The appender instance to add to this config.
     */
    fun appender(appender: Appender) {
        if (appender in appenders) return
        val name = appender.name
        if (name != null) require(appenders.none { appender -> appender.name == name }) {
            "Appender with name '$name' is already present"
        }
        appenders += appender
    }

    /**
     * Adds a new override instance to this logger config if not already present.
     *
     * @param override The override instance to add to this config.
     */
    fun override(override: Override) {
        if (override in overrides) return
        overrides += override
    }

    /**
     * Adds a new override instance built from the given spec to
     * this logger config if not already present.
     *
     * @param spec The override spec to build an override from to add to this config.
     */
    inline fun override(spec: OverrideSpec) {
        contract {
            callsInPlace(spec, InvocationKind.EXACTLY_ONCE)
        }
        override(OverrideBuilder().apply(spec).build())
    }

    @PublishedApi
    internal fun build(): Config = Config(
        initialLevel = level,
        initialEnableState = isEnabled,
        appenders = appenders,
        overrides = overrides,
        sanitizationMode = sanitizationMode,
        levelColors = levelColors
    )
}

/**
 * Type alias for a Config builder specification used by [Config].
 */
typealias ConfigSpec = ConfigBuilder.() -> Unit

/**
 * Creates a new immutable [Config] using the provided [spec] DSL.
 *
 * @param spec The DSL specification to build the configuration.
 * @return A new [Config] instance.
 */
inline fun Config(spec: ConfigSpec): Config {
    contract {
        callsInPlace(spec, InvocationKind.EXACTLY_ONCE)
    }
    return ConfigBuilder().apply(spec).build()
}