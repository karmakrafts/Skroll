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

package dev.karmakrafts.skroll.logger

import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.Logger.DefaultMarker
import dev.karmakrafts.skroll.api.logger.MessageProvider
import dev.karmakrafts.skroll.api.logger.invoke
import dev.karmakrafts.skroll.api.marker.Marker
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicReference
import kotlin.time.Clock.System

/**
 * Logger that filters events before evaluating their message providers and dispatches
 * accepted content through each configured appender's formatter.
 *
 * Level and enable state are atomic and initialized from [config]. The backend level
 * override is considered first, then the first matching configuration override wins.
 * Disabled markers suppress output. Accepted messages are evaluated once, with `null`
 * rendered as the string `null`, and share one system-local timestamp across appenders.
 * Appender calls are synchronous; individual appenders may queue their own I/O.
 *
 * The markerless overload uses the context's default marker for override conditions
 * and formatting, but passes `null` to appenders. The nullable-marker overload uses
 * its supplied marker for conditions, formatting, and appenders; a context default
 * is used only for the marker-enable check when that argument is `null`.
 *
 * @param config Appenders, initial state, and conditional overrides for this logger.
 * @param context Values used for logger identity and default-marker lookup.
 */
open class DefaultLogger( // @formatter:off
    override val config: Config,
    override val context: Context
) : Logger { // @formatter:on
    private val _level: AtomicReference<Level> = AtomicReference(config.initialLevel)

    override var level: Level
        get() = _level.load()
        set(value) {
            _level.store(value)
        }

    private val _isEnabled: AtomicBoolean = AtomicBoolean(config.initialEnableState)

    override var isEnabled: Boolean
        get() = _isEnabled.load()
        set(value) {
            _isEnabled.store(value)
        }

    override fun log(level: Level, message: MessageProvider) {
        val marker = context[DefaultMarker]?.marker

        // Evaluate level
        var targetLevel = Backend.overrideLevel ?: this.level
        var isEnabled = isEnabled
        for (override in config.overrides) {
            if (!override.condition(this, level, marker)) continue
            override.level?.let { targetLevel = it }
            override.enableState?.let { isEnabled = it }
            break // The first override that matches wins
        }
        if (!isEnabled || level < targetLevel) return

        // Evaluate marker
        if (marker?.isEnabled == false) return

        val messageContent = message(this) ?: "null"
        val timestamp = System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        for (appender in config.appenders) {
            appender.append(
                this,
                level,
                appender.formatter(this, appender, level, messageContent, marker, timestamp),
                null,
            )
        }
    }

    override fun log(marker: Marker?, level: Level, message: MessageProvider) {
        val actualMarker = marker ?: context[DefaultMarker]?.marker

        // Evaluate level
        var targetLevel = Backend.overrideLevel ?: this.level
        var isEnabled = isEnabled
        for (override in config.overrides) {
            if (!override.condition(this, level, marker)) continue
            override.level?.let { targetLevel = it }
            override.enableState?.let { isEnabled = it }
            break // The first override that matches wins
        }
        if (!isEnabled || level < targetLevel) return

        // Evaluate marker
        if (actualMarker?.isEnabled == false) return

        val messageContent = message(this) ?: "null"

        val timestamp = System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        for (appender in config.appenders) {
            appender.append(
                this,
                level,
                appender.formatter(this, appender, level, messageContent, marker, timestamp),
                marker,
            )
        }
    }
}
