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

import dev.karmakrafts.skroll.api.ansi.AnsiSequence
import dev.karmakrafts.skroll.api.logger.Level
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

/**
 * Palette DSL receiver prepopulated from [LevelColors.optimal] when created. Later assignments replace mappings by
 * level.
 */
@ConfigDsl
class LevelColorsBuilder @PublishedApi internal constructor() {
    private val colors: HashMap<Level, AnsiSequence> = HashMap()

    init {
        setFrom(LevelColors.optimal()) // Default to current optimal colors
    }

    /** Overlays all mappings in [colors] without removing mappings absent from that palette. */
    fun setFrom(colors: LevelColors) {
        this.colors += colors.colors
    }

    /** Overlays the supplied [colors] map without clearing existing level mappings. */
    fun setFrom(colors: Map<Level, AnsiSequence>) {
        this.colors += colors
    }

    /** Assigns [color] to [level], replacing that level's previous sequence. */
    fun color(level: Level, color: AnsiSequence) {
        colors[level] = color
    }

    /** Uses [color] as the ANSI sequence for [Level.TRACE]. */
    @Suppress("NOTHING_TO_INLINE")
    inline fun trace(color: AnsiSequence) = color(Level.TRACE, color)

    /** Uses [color] as the ANSI sequence for [Level.DEBUG]. */
    @Suppress("NOTHING_TO_INLINE")
    inline fun debug(color: AnsiSequence) = color(Level.DEBUG, color)

    /** Uses [color] as the ANSI sequence for [Level.INFO]. */
    @Suppress("NOTHING_TO_INLINE")
    inline fun info(color: AnsiSequence) = color(Level.INFO, color)

    /** Uses [color] as the ANSI sequence for [Level.WARN]. */
    @Suppress("NOTHING_TO_INLINE")
    inline fun warn(color: AnsiSequence) = color(Level.WARN, color)

    /** Uses [color] as the ANSI sequence for [Level.ERROR]. */
    @Suppress("NOTHING_TO_INLINE")
    inline fun error(color: AnsiSequence) = color(Level.ERROR, color)

    /** Uses [color] as the ANSI sequence for [Level.FATAL]. */
    @Suppress("NOTHING_TO_INLINE")
    inline fun fatal(color: AnsiSequence) = color(Level.FATAL, color)

    @PublishedApi
    internal fun build(): LevelColors = LevelColors(colors)
}

/** Palette-building action executed with a [LevelColorsBuilder] receiver. */
typealias LevelColorsSpec = LevelColorsBuilder.() -> Unit

/** Runs [spec] exactly once on an optimal-default palette builder and returns the resulting mappings. */
inline fun LevelColors(spec: LevelColorsSpec): LevelColors {
    contract {
        callsInPlace(spec, InvocationKind.EXACTLY_ONCE)
    }
    return LevelColorsBuilder().apply(spec).build()
}
