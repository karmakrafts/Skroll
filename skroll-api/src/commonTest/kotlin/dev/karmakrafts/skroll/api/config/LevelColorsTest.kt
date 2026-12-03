/*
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
import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.api.backend.ConsoleColorScheme
import dev.karmakrafts.skroll.api.backend.NoopBackend
import dev.karmakrafts.skroll.api.logger.Level
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LevelColorsTest {
    @AfterTest
    fun tearDown() {
        Backend.reset()
    }

    @Test
    fun optimalAndBuilderDefaultsFollowTheBackendTheme() {
        for (theme in ConsoleColorScheme.entries) {
            Backend.set(object : Backend by NoopBackend {
                override val consoleColorScheme: ConsoleColorScheme = theme
            })
            val expected = if (theme == ConsoleColorScheme.DARK) LevelColors.dark else LevelColors.light
            assertEquals(expected, LevelColors.optimal())
            assertEquals(expected, LevelColors {})
            assertEquals(Level.entries.toSet(), expected.colors.keys)
        }
    }

    @Test
    fun severityHelpersReplaceEachMapping() {
        val colors = LevelColors {
            trace(AnsiSequence("trace"))
            debug(AnsiSequence("debug"))
            info(AnsiSequence("info"))
            warn(AnsiSequence("warn"))
            error(AnsiSequence("error"))
            fatal(AnsiSequence("fatal"))
        }
        for (level in Level.entries) {
            assertEquals(AnsiSequence(level.name.lowercase()), colors[level])
        }
    }

    @Test
    fun setFromOverlaysMappingsWithoutDiscardingOtherLevels() {
        val colors = LevelColors {
            setFrom(LevelColors.light)
            setFrom(mapOf(Level.INFO to AnsiSequence("custom")))
        }
        assertEquals(AnsiSequence("custom"), colors[Level.INFO])
        assertEquals(LevelColors.light[Level.WARN], colors[Level.WARN])
    }

    @Test
    fun plusUsesRightHandMappingsWithoutMutatingOperands() {
        val left = LevelColors(mapOf(Level.INFO to AnsiSequence("left"), Level.WARN to AnsiSequence("warn")))
        val right = LevelColors(mapOf(Level.INFO to AnsiSequence("right")))
        val combined = left + right
        assertEquals(AnsiSequence("right"), combined[Level.INFO])
        assertEquals(AnsiSequence("warn"), combined[Level.WARN])
        assertEquals(AnsiSequence(""), combined[Level.TRACE])
        assertEquals(AnsiSequence("left"), left[Level.INFO])
        assertEquals(1, right.colors.size)
    }
}