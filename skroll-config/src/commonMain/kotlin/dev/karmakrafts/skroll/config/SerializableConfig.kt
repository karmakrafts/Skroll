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
 * Serializable representation of the Lognity configuration.
 *
 * This mirrors the JSON schema used to configure Lognity. It can be loaded from
 * a JSON source and then applied to a ConfigBuilder or converted into a Config.
 *
 * @property version configuration format version. Must match [VERSION].
 * @property level default log level.
 * @property enabled whether logging is enabled globally.
 * @property appenders A list of configured appenders.
 * @property conditions A list of globally reusable conditions.
 * @property overrides A list of dynamic per-logger property overrides.
 * @property sanitizationMode The sanitization mode used to hide secrets in logs.
 * @property levelColors Overrides for the default log level colors.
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
     * Companion for utilities and constants related to [SerializableConfig].
     */
    companion object {
        /**
         * Configuration format version supported by this library.
         * Config files must specify the same version to be accepted.
         */
        const val VERSION: Int = 1

        internal val extensionRegistrar: ConfigExtensionRegistrar = ConfigExtensionRegistrar()

        /**
         * Registers a configuration extension.
         *
         * Extensions are used to register custom appender and condition types so they
         * can be deserialized from JSON.
         *
         * @param extension the extension to register.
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
         * Loads and decodes a [SerializableConfig] from the given Source.
         *
         * The content must be JSON following the Lognity configuration schema. Unknown
         * keys and comments are allowed. The [version] is validated against [VERSION].
         *
         * @return the decoded [SerializableConfig].
         * @throws IllegalStateException when the version in the file is incompatible with [VERSION].
         */
        fun load(source: Source): SerializableConfig {
            val config = json.decodeFromString<SerializableConfig>(source.readString())
            check(config.version == VERSION) {
                "Incompatible lognity config version ${config.version}, expected $VERSION"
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
     * Calculates the combined log level.
     *
     * @return the resolved log level.
     */
    fun getCombinedLevel(): Level {
        val defaultLevel = Level.default
        val level = this.level.resolve()
        return if (level < defaultLevel) level
        else defaultLevel
    }

    /**
     * Applies this configuration to the given [ConfigBuilder].
     */
    context(builder: ConfigBuilder)
    fun applyConfig() = builder.setFrom(cachedConfig)

    /**
     * Returns this configuration as a [Config] instance.
     *
     * @return the [Config] instance.
     */
    fun asConfig(): Config = cachedConfig

    /**
     * Merges this configuration with another one.
     *
     * The resulting configuration will have:
     * - The maximum version of both.
     * - The higher log level of both.
     * - `enabled` set to true only if both are enabled.
     * - A combined list of appenders from both configurations.
     * - A combined list of overrides from both configurations.
     *
     * @param other the configuration to merge with.
     * @return a new [SerializableConfig] representing the merged result.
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