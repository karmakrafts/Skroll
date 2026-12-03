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

package dev.karmakrafts.skroll.format

import kotlin.jvm.JvmInline

/**
 * A pattern compiled into literal and context-dependent string segments.
 *
 * Create instances with [compile]; rendering evaluates the stored segments in order.
 *
 * @param T Context passed to each segment during rendering.
 * @property segments Ordered render operations, with adjacent [Text] segments merged.
 */
@JvmInline
value class CompiledFormat<T> private constructor(val segments: List<Segment<T>>) {
    /** Compiles placeholder patterns into reusable render operations. */
    companion object {
        /**
         * Replaces recognized `{{name}}` tokens in [pattern] with their [variables] segments.
         *
         * Only tokens registered from the map's keys are recognized, case-sensitively;
         * unknown or incomplete tokens remain literal text. Adjacent literal segments
         * are merged, and variable segments are retained without evaluating them.
         *
         * @param T Rendering context accepted by the supplied segments.
         * @param variables Placeholder names without braces, mapped to render operations.
         * @param pattern Text containing optional double-brace placeholders.
         * @return A reusable format that evaluates dynamic segments on each invocation.
         */
        fun <T> compile(variables: Map<String, Segment<T>>, pattern: String): CompiledFormat<T> {
            val dfa = DFA()
            for (key in variables.keys) dfa += "{{$key}}"
            val segments = ArrayList<Segment<T>>()
            val textBuffer = StringBuilder()
            for (char in pattern) {
                val match = dfa.next(char)
                if (match == null) {
                    textBuffer.append(char)
                    continue
                }
                textBuffer.deleteRange(textBuffer.length - (match.length - 1), textBuffer.length)
                segments += Text(textBuffer.toString())
                textBuffer.clear()
                segments += requireNotNull(variables[match.substring(2..match.lastIndex - 2)])
            }
            if (textBuffer.isNotEmpty()) segments += Text(textBuffer.toString())
            // Optimize the compiled format by joining adjacent Text segments
            val optimizedSegments = ArrayList<Segment<T>>()
            for (segment in segments) {
                val lastSegment = optimizedSegments.lastOrNull()
                if (lastSegment is Text && segment is Text) {
                    optimizedSegments.removeLastOrNull()
                    optimizedSegments += Text("${lastSegment.value}${segment.value}")
                    continue
                }
                optimizedSegments += segment
            }
            return CompiledFormat(optimizedSegments)
        }
    }

    /**
     * One string-producing operation in a compiled pattern.
     *
     * @param T Context used to resolve this segment's text.
     */
    sealed interface Segment<T> {
        /**
         * Produces this segment's contribution to the rendered pattern.
         *
         * @param ctx Context for resolving dynamic text.
         * @return Text to concatenate with the other segments.
         */
        operator fun invoke(ctx: T): String
    }

    /**
     * A segment that computes its text for each render call.
     *
     * @param T Context accepted by [getter].
     * @property getter Function invoked with the current rendering context.
     */
    @JvmInline
    value class Variable<T>(val getter: (T) -> String) : Segment<T> {
        override operator fun invoke(ctx: T): String = getter(ctx)
    }

    /**
     * A literal segment whose output does not depend on the rendering context.
     *
     * @param T Context type accepted but not inspected by this segment.
     * @property value Text returned unchanged on every invocation.
     */
    @JvmInline
    value class Text<T>(val value: String) : Segment<T> {
        override operator fun invoke(ctx: T): String = value
    }

    /**
     * Evaluates all [segments] with [ctx] and concatenates their results without separators.
     *
     * @param ctx Context shared by all segment evaluations in this call.
     * @return The complete rendered pattern, or an empty string when there are no segments.
     */
    @Suppress("NOTHING_TO_INLINE")
    inline operator fun invoke(ctx: T): String = segments.joinToString("") { segment ->
        segment(ctx)
    }
}