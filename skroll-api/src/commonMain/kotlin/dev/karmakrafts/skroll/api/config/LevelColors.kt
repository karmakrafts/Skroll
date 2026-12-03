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

import dev.karmakrafts.skroll.api.ansi.AnsiBg
import dev.karmakrafts.skroll.api.ansi.AnsiFg
import dev.karmakrafts.skroll.api.ansi.AnsiSequence
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.backend.ConsoleColorScheme
import dev.karmakrafts.skroll.api.logger.Level
import kotlin.jvm.JvmInline

/**
 * Read-only view of severity-to-ANSI mappings; missing levels produce an empty sequence.
 *
 * @property colors Underlying mappings, retained without a defensive copy.
 */
@JvmInline
value class LevelColors @PublishedApi internal constructor(val colors: Map<Level, AnsiSequence>) {
    /** Complete default palettes and selection based on the backend-reported console theme. */
    companion object {
        // @formatter:off
        /** Light-console palette: standard purple, green, default, yellow, red, and bold red in severity order. */
        val light: LevelColors = LevelColors(
            Level.TRACE to (AnsiFg.purple on AnsiBg.default),
            Level.DEBUG to (AnsiFg.green on AnsiBg.default),
            Level.INFO to (AnsiFg.default on AnsiBg.default),
            Level.WARN to (AnsiFg.yellow on AnsiBg.default),
            Level.ERROR to (AnsiFg.red on AnsiBg.default),
            Level.FATAL to (AnsiFg.red boldOn AnsiBg.default)
        )

        /**
         * Dark-console palette: bright purple, bright green, default, bright yellow, bright red, and bold bright red.
         */
        val dark: LevelColors = LevelColors(
            Level.TRACE to (AnsiFg.hiPurple on AnsiBg.default),
            Level.DEBUG to (AnsiFg.hiGreen on AnsiBg.default),
            Level.INFO to (AnsiFg.default on AnsiBg.default),
            Level.WARN to (AnsiFg.hiYellow on AnsiBg.default),
            Level.ERROR to (AnsiFg.hiRed on AnsiBg.default),
            Level.FATAL to (AnsiFg.hiRed boldOn AnsiBg.default)
        )
        // @formatter:on

        /** Selects [dark] or [light] from the current [Backend.consoleColorScheme] on each call. */
        fun optimal(): LevelColors = when (Backend.consoleColorScheme) {
            ConsoleColorScheme.DARK -> dark
            ConsoleColorScheme.LIGHT -> light
        }
    }

    internal constructor(vararg pairs: Pair<Level, AnsiSequence>) : this(mapOf(*pairs))

    /** Returns the sequence mapped to [level], or an empty sequence when no mapping exists. */
    @Suppress("NOTHING_TO_INLINE")
    inline operator fun get(level: Level): AnsiSequence = colors[level] ?: AnsiSequence("")

    /** Returns combined mappings with [other] taking precedence for levels present in both palettes. */
    @Suppress("NOTHING_TO_INLINE")
    inline operator fun plus(other: LevelColors): LevelColors = LevelColors(colors + other.colors)
}
