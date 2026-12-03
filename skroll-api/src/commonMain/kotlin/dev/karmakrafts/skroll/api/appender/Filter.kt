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

package dev.karmakrafts.skroll.api.appender

import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker

/** Predicate for accepting or rejecting a log event at an appender. A `true` result accepts the event. */
@Suppress("NOTHING_TO_INLINE")
fun interface Filter {
    /** Reusable acceptance predicates and factories for event-level, marker, and text matching. */
    companion object {
        /** Accepts every event, including unmarked events at any level. */
        val always: Filter = Filter { _, _, _, _ -> true }

        /**
         * Accepts events whose level equals one of [levels], not a severity threshold. An empty selection accepts
         * nothing.
         */
        inline fun levels(vararg levels: Level): Filter = object : Filter {
            private val filteredLevels: Set<Level> = levels.toSet()
            override fun invoke(logger: Logger, level: Level, message: String, marker: Marker?): Boolean =
                level in filteredLevels
        }

        /** Accepts all levels except [levels]. An empty exclusion accepts every level. */
        inline fun levelsExcept(vararg levels: Level): Filter = object : Filter {
            private val filteredLevels: Set<Level> = Level.entries.toSet() - levels.toSet()
            override fun invoke(logger: Logger, level: Level, message: String, marker: Marker?): Boolean =
                level in filteredLevels
        }

        /**
         * Accepts events whose marker is equal to one of [markers].
         *
         * Unmarked events are rejected. This predicate does not inspect [Marker.isEnabled].
         */
        inline fun markers(vararg markers: Marker): Filter = object : Filter {
            private val filteredMarkers: Set<Marker> = markers.toSet()
            override fun invoke(logger: Logger, level: Level, message: String, marker: Marker?): Boolean =
                marker in filteredMarkers
        }

        /** Accepts events whose message contains [s] using a case-sensitive substring search. */
        inline fun containsString(s: String): Filter = Filter { _, _, message, _ -> s in message }
    }

    /**
     * Evaluates whether the supplied event is accepted.
     *
     * @param logger Logger producing the event.
     * @param level Event severity.
     * @param message Message text presented by the logging pipeline.
     * @param marker Event marker, if any.
     * @return `true` to accept the event, or `false` to reject it.
     */
    operator fun invoke(logger: Logger, level: Level, message: String, marker: Marker?): Boolean

    /** Accepts only when this predicate and [other] accept; [other] is evaluated only if this predicate accepts. */
    infix fun and(other: Filter): Filter = Filter { logger, level, message, marker ->
        this(logger, level, message, marker) && other(logger, level, message, marker)
    }

    /** Accepts when either predicate accepts; [other] is evaluated only if this predicate rejects. */
    infix fun or(other: Filter): Filter = Filter { logger, level, message, marker ->
        this(logger, level, message, marker) || other(logger, level, message, marker)
    }

    /** Returns a predicate that accepts precisely the events rejected by this predicate. */
    fun not(): Filter = Filter { logger, level, message, marker -> !this(logger, level, message, marker) }
}