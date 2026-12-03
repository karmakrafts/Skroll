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

import dev.karmakrafts.skroll.api.ansi.toAnsiSequence
import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.config.ConfigBuilder
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.sanitization.SanitizationMode
import dev.karmakrafts.skroll.config.ansi.SerializableAnsiBg
import dev.karmakrafts.skroll.config.ansi.SerializableAnsiFg
import dev.karmakrafts.skroll.config.appender.SerializableAppender
import dev.karmakrafts.skroll.config.condition.AlwaysCondition
import dev.karmakrafts.skroll.config.condition.AndCondition
import dev.karmakrafts.skroll.config.condition.ExactlyOneCondition
import dev.karmakrafts.skroll.config.condition.OrCondition
import dev.karmakrafts.skroll.config.condition.SerializableCondition
import dev.karmakrafts.skroll.config.extension.ConfigExtension
import dev.karmakrafts.skroll.config.extension.ConfigExtensionRegistrar
import dev.karmakrafts.skroll.config.override.SerializableOverride
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import kotlinx.io.Source
import kotlinx.io.readString
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlin.math.max

/**
 * JSON configuration whose references are resolved when building a cached runtime [Config].
 *
 * Construction assigns this configuration to its appenders and overrides. Reusable conditions
 * are exposed through the built-in `conditions` template provider.
 *
 * @property version format version checked by [load] against [VERSION].
 * @property level requested level, combined with [Level.default] by [getCombinedLevel].
 * @property enabled reference or literal controlling global logging enablement.
 * @property appenders descriptions converted by registered appender and formatter factories.
 * @property conditions named conditions available through `{conditions:name}` references.
 * @property overrides conditional changes to logger levels and enablement.
 * @property sanitizationMode reference or literal selecting secret sanitization.
 * @property levelColors level-specific ANSI color strings, resolved when building the runtime configuration.
 */
@Serializable
data class SerializableConfig( // @formatter:off
    val version: Int = VERSION,
    val level: RefOrValue<Level> = Value(Level.default),
    val enabled: RefOrValue<Boolean> = Value(true),
    val appenders: List<SerializableAppender> = emptyList(),
    val conditions: List<SerializableCondition> = emptyList(), // Globally accessible conditions/templates
    val overrides: List<SerializableOverride> = emptyList(), // Global overrides
    @SerialName("sanitization_mode") val sanitizationMode: RefOrValue<SanitizationMode> = Value(SanitizationMode.OBFUSCATE),
    @SerialName("level_colors") val levelColors: Map<Level, RefOrValue<String>> = emptyMap()
) { // @formatter:on
    /**
     * Registers shared configuration extensions and loads the supported JSON format.
     */
    companion object {
        /**
         * Format version accepted by [load]; also used when JSON omits the version.
         */
        const val VERSION: Int = 1

        internal val extensionRegistrar: ConfigExtensionRegistrar = ConfigExtensionRegistrar()

        /**
         * Invokes [extension] against the shared registrar.
         *
         * Register serializable types before the lazily created [serializersModule] is first used;
         * later type registrations do not rebuild that module.
         *
         * @param extension registrations to add to configuration loading and resolution.
         */
        infix fun uses(extension: ConfigExtension) = with(extension) {
            with(extensionRegistrar) {
                register()
            }
        }

        init { // Default implementations extension
            this uses ConfigExtension {
                registerBuiltinEnum("Level", Level.entries)
                registerBuiltinEnum("Background", SerializableAnsiBg.entries)
                registerBuiltinEnum("Foreground", SerializableAnsiFg.entries)
                registerBuiltinEnum("SanitizationMode", SanitizationMode.entries)
                registerConditionType<AlwaysCondition>()
                registerConditionType<OrCondition>()
                registerConditionType<AndCondition>()
                registerConditionType<ExactlyOneCondition>()
                registerFormatterType("default", Formatter::default)
                // Register template provider for pre-defined conditions
                registerTemplateProvider("conditions") { name ->
                    for (condition in conditions) {
                        if (condition.name.resolve() != name) continue
                        return@registerTemplateProvider condition
                    }
                    error("Could not find pre-defined condition named '$name'")
                }
            }
        }

        /** Serialization registrations captured on first access from the shared extension registrar. */
        @InternalConfigApi
        val serializersModule: SerializersModule by lazy(extensionRegistrar::createSerializersModule)

        @OptIn(InternalConfigApi::class)
        private val json: Json by lazy {
            Json {
                ignoreUnknownKeys = true
                prettyPrint = true
                prettyPrintIndent = "\t"
                allowComments = true
                allowTrailingComma = true
                serializersModule = this@Companion.serializersModule
            }
        }

        /**
         * Reads all remaining text from [source] and decodes a configuration without closing it.
         *
         * Unknown keys, comments, and trailing commas are accepted. Decoding also propagates
         * configuration ownership, which can resolve condition references.
         *
         * @param source JSON input positioned at the configuration text.
         * @return the decoded configuration with a supported version.
         * @throws IllegalStateException if the decoded version differs from [VERSION].
         */
        fun load(source: Source): SerializableConfig {
            val config = json.decodeFromString<SerializableConfig>(source.readString())
            check(config.version == VERSION) {
                "Incompatible Skroll config version ${config.version}, expected $VERSION"
            }
            return config
        }
    }

    private val cachedConfig: Config by lazy {
        Config {
            level = getCombinedLevel()
            isEnabled = enabled.resolve()
            sanitizationMode = this@SerializableConfig.sanitizationMode.resolve()
            for (appender in appenders) {
                val formatter = extensionRegistrar.formatterFactories[appender.formatter.resolve()] ?: continue
                val factory = extensionRegistrar.appenderFactories[appender::class] ?: continue
                factory(appender, formatter())
            }
            for ((val condition, val overrideLevel = level, val overrideEnableState = enableState) in overrides) {
                override {
                    applyWhen(condition)
                    level = overrideLevel?.resolve()
                    enableState = overrideEnableState?.resolve()
                }
            }
            for ([level, rawColor] in levelColors) {
                levelColors {
                    color(level, rawColor.resolve().toAnsiSequence())
                }
            }
        }
    }

    init { // Propagate a reference down the hierarchy
        for (appender in appenders) appender.config = this
        for (override in overrides) override.config = this
    }

    /**
     * Resolves [level] and returns the smaller of it and the current [Level.default].
     * This is evaluated again on each call, independently of the cached runtime configuration.
     */
    fun getCombinedLevel(): Level {
        val defaultLevel = Level.default
        val level = this.level.resolve()
        return if (level < defaultLevel) level
        else defaultLevel
    }

    /**
     * Copies the cached runtime configuration into the context [ConfigBuilder].
     * The first application builds the same configuration returned by [asConfig].
     */
    context(builder: ConfigBuilder)
    fun applyConfig() = builder.setFrom(cachedConfig)

    /**
     * Returns the runtime configuration, building and caching it on first access.
     * Appenders with an unregistered formatter name or description type are skipped.
     * Later reference changes do not rebuild the cached instance.
     */
    fun asConfig(): Config = cachedConfig

    /**
     * Copies this configuration with the greater version and resolved level of the two inputs,
     * the conjunction of their resolved enable flags, and their concatenated appenders and overrides.
     *
     * Conditions, sanitization, and colors remain those of this instance. Appender and override
     * objects are shared, so constructing the result reassigns their configuration ownership.
     *
     * @param other configuration whose appenders and overrides follow this instance's entries.
     * @return a new configuration with level and enablement stored as literal values.
     */
    operator fun plus(other: SerializableConfig): SerializableConfig = copy( // @formatter:off
        version = max(version, other.version),
        level = Value(when {
            level.resolve() < other.level.resolve() -> other.level.resolve()
            else -> level.resolve()
        }),
        enabled = Value(enabled.resolve() && other.enabled.resolve()),
        appenders = appenders + other.appenders,
        overrides = overrides + other.overrides
    ) // @formatter:on
}