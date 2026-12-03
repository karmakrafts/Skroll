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
 * Configuration DSL receiver, initially enabled at [Level.default] with obfuscated secrets and optimal level colors.
 *
 * Appender and override lists start empty. Obtain a configuration through [Config] rather than retaining this builder.
 */
@ConfigDsl
class ConfigBuilder @PublishedApi internal constructor() {
    /** Initial logger threshold, defaulting to the backend's default level when the builder is created. */
    var level: Level = Level.default

    /** Initial logger enable state, `true` unless changed. */
    var isEnabled: Boolean = true

    /** Policy for values explicitly passed to the secret helper; defaults to length-preserving obfuscation. */
    var sanitizationMode: SanitizationMode = SanitizationMode.OBFUSCATE

    private val appenders: ArrayList<Appender> = ArrayList()
    private val overrides: ArrayList<Override> = ArrayList()

    @PublishedApi
    internal var levelColors: LevelColors = LevelColors.optimal()

    /**
     * Copies the initial level, enabled state, and sanitization mode from [config], then appends its destinations and
     * overrides.
     *
     * Existing lists are not cleared or deduplicated, appender-name checks are not performed, and level colors
     * are left unchanged. Returns this builder.
     */
    fun setFrom(config: Config): ConfigBuilder {
        level = config.initialLevel
        isEnabled = config.initialEnableState
        appenders += config.appenders
        overrides += config.overrides
        sanitizationMode = config.sanitizationMode
        return this
    }

    /** Overlays [colors] on the current palette; supplied level mappings replace existing mappings. */
    fun levelColors(colors: LevelColors) {
        levelColors += colors
    }

    /** Builds a palette from optimal defaults using [spec], then overlays the entire result on the current palette. */
    inline fun levelColors(spec: LevelColorsSpec) {
        levelColors += LevelColors(spec)
    }

    /**
     * Adds [appender] unless an equal destination is already present.
     *
     * @throws IllegalArgumentException If a different destination already has the same non-null name.
     */
    fun appender(appender: Appender) {
        if (appender in appenders) return
        val name = appender.name
        if (name != null) require(appenders.none { appender -> appender.name == name }) {
            "Appender with name '$name' is already present"
        }
        appenders += appender
    }

    /** Appends [override] unless an equal override is already present, preserving insertion order. */
    fun override(override: Override) {
        if (override in overrides) return
        overrides += override
    }

    /** Runs [spec] exactly once to build and add an override, omitting an equal existing override. */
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

/** Configuration-building action executed with a [ConfigBuilder] receiver. */
typealias ConfigSpec = ConfigBuilder.() -> Unit

/** Runs [spec] exactly once on a fresh [ConfigBuilder] and returns its configuration values. */
inline fun Config(spec: ConfigSpec): Config {
    contract {
        callsInPlace(spec, InvocationKind.EXACTLY_ONCE)
    }
    return ConfigBuilder().apply(spec).build()
}