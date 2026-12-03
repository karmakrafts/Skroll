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

package dev.karmakrafts.skroll.config.serialization

import dev.karmakrafts.skroll.config.SerializableConfig
import dev.karmakrafts.skroll.config.serialization.RefOrValue.LerpedString
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Ref
import dev.karmakrafts.skroll.config.serialization.RefOrValue.TemplateRef
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PolymorphicKind.OPEN
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/**
 * Encodes literals with their underlying serializer and references as brace-delimited strings.
 * Decoding requires a JSON decoder and recognizes `{name}`, `{prefix:name}`, template arguments,
 * and mixed literal/reference text. Doubled braces are retained as literal text.
 *
 * Template argument parsing recognizes single-quoted strings and `<prefix.name>` built-in tokens,
 * splitting at every comma even inside quoted strings. The current built-in validation requires
 * parentheses within the argument, so ordinary built-in tokens fail decoding. Argument encoding
 * writes resolved values as unquoted text, so argument syntax is not guaranteed to round-trip.
 *
 * @param T wrapped value type.
 * @param valueSerializer serializer used for non-reference values.
 */
@OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)
class RefOrValueSerializer<T>(
    private val valueSerializer: KSerializer<T>
) : KSerializer<RefOrValue<T>> {
    /** Characters defining reference and template-argument syntax. */
    companion object {
        /** Opens a provider or template reference. */
        const val REFERENCE_BEGIN: Char = '{'
        /** Closes a provider or template reference. */
        const val REFERENCE_END: Char = '}'
        /** Separates a template provider prefix from its name. */
        const val TEMPLATE_DELIMITER: Char = ':'
        /** Opens a template's argument list. */
        const val TEMPLATE_PARAM_BEGIN: Char = '('
        /** Closes a template's argument list. */
        const val TEMPLATE_PARAM_END: Char = ')'
        /** Splits template arguments during decoding. */
        const val TEMPLATE_PARAM_DELIMITER: Char = ','
        /** Delimits literal string arguments. */
        const val TEMPLATE_PARAM_STR_DELIMITER: Char = '\''
        /** Opens a built-in token used as a template argument. */
        const val TEMPLATE_PARAM_BUILTIN_BEGIN: Char = '<'
        /** Closes a built-in token used as a template argument. */
        const val TEMPLATE_PARAM_BUILTIN_END: Char = '>'
        /** Separates a built-in provider prefix from its token. */
        const val TEMPLATE_PARAM_BUILTIN_DELIMITER: Char = '.'
    }

    override val descriptor: SerialDescriptor = buildSerialDescriptor("RefOrValue", OPEN)

    private fun serializeTemplateRef(encoder: Encoder, value: TemplateRef<T>) {
        val parameters = value.parameters
        if (parameters.isNotEmpty()) {
            // Handle parametrized template reference
            val builder = StringBuilder()
            builder.append("$REFERENCE_BEGIN${value.prefix}$TEMPLATE_DELIMITER${value.name}$TEMPLATE_PARAM_BEGIN")
            for (parameterIndex in parameters.indices) {
                val parameter = parameters[parameterIndex]
                builder.append(parameter.resolve().toString())
                if (parameterIndex < parameters.lastIndex) {
                    builder.append(TEMPLATE_PARAM_DELIMITER)
                }
            }
            builder.append("$TEMPLATE_PARAM_END$REFERENCE_END")
            encoder.encodeString(builder.toString())
            return
        }
        encoder.encodeString("$REFERENCE_BEGIN${value.prefix}$TEMPLATE_DELIMITER${value.name}${REFERENCE_END}")
    }

    private fun serializeLerpedString(encoder: Encoder, value: LerpedString) {
        val buffer = StringBuilder()
        for (segment in value.segments) buffer.append(
            when (segment) {
                is Ref -> "$REFERENCE_BEGIN${segment.name}$REFERENCE_END"
                else -> segment.resolve().toString()
            }
        )
        encoder.encodeString(buffer.toString())
    }

    override fun serialize(encoder: Encoder, value: RefOrValue<T>) {
        when (value) {
            is Ref -> encoder.encodeString("$REFERENCE_BEGIN${value.name}$REFERENCE_END")
            is TemplateRef -> serializeTemplateRef(encoder, value)
            is Value -> encoder.encodeSerializableValue(valueSerializer, value.value)
            is LerpedString -> serializeLerpedString(encoder, value)
        }
    }

    private fun isBareReference(s: String): Boolean {
        if (!s.startsWith(REFERENCE_BEGIN) || !s.endsWith(REFERENCE_END) || s.getOrNull(1) == REFERENCE_BEGIN || s.getOrNull(
                s.length - 2
            ) == REFERENCE_END
        ) return false
        var inParameters = false
        var inString = false
        for (index in 1..s.lastIndex) {
            when (s[index]) {
                TEMPLATE_PARAM_BEGIN -> if (!inString) inParameters = true
                TEMPLATE_PARAM_STR_DELIMITER -> if (inParameters) inString = !inString
                REFERENCE_END -> if (!inString) return index == s.lastIndex
            }
        }
        return false
    }

    // @formatter:off
    private fun stripReferenceDelimiters(s: String): String = s.substringAfter(REFERENCE_BEGIN)
        .substringBeforeLast(REFERENCE_END)
    // @formatter:on

    private fun containsReferences(s: String): Boolean {
        var count = 0
        var isReference = false
        for (index in s.indices) {
            val c = s[index]
            fun lookahead(): Char? = s.getOrNull(index + 1)
            fun lookback(): Char? = s.getOrNull(index - 1)
            if (isReference && c == REFERENCE_END && lookahead() != REFERENCE_END && lookback() != REFERENCE_END) {
                isReference = false
                continue
            }
            if (c == REFERENCE_BEGIN && lookahead() != REFERENCE_BEGIN && lookback() != REFERENCE_BEGIN) {
                isReference = true
                count++
            }
        }
        return count > 0
    }

    private fun deserializeLerpedString(s: String): LerpedString {
        // At this point, we can assume this is a lerped string
        val segments = ArrayList<RefOrValue<*>>()
        val buffer = StringBuilder()
        var isReference = false
        for (index in s.indices) {
            val c = s[index]
            fun lookahead(): Char? = s.getOrNull(index + 1)
            fun lookback(): Char? = s.getOrNull(index - 1)
            if (isReference && c == REFERENCE_END && lookahead() != REFERENCE_END && lookback() != REFERENCE_END) {
                // We flush all last content as reference identifier
                if (buffer.isNotEmpty()) segments += Ref<Any>(buffer.toString())
                buffer.clear()
                isReference = false
                continue
            }
            if (c == REFERENCE_BEGIN && lookahead() != REFERENCE_BEGIN && lookback() != REFERENCE_BEGIN) {
                // We flush all last content as literal
                if (buffer.isNotEmpty()) segments += Value(buffer.toString())
                buffer.clear()
                isReference = true
                continue
            }
            buffer.append(c)
        }
        // Flush any remaining segment
        if (isReference && buffer.isNotEmpty()) segments += Ref<Any>(buffer.toString())
        else if (buffer.isNotEmpty()) segments += Value(buffer.toString())
        return LerpedString(segments)
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> deserializeTemplateParameter(s: String): RefOrValue<T> {
        return when {
            s.count { c -> c == TEMPLATE_PARAM_STR_DELIMITER } == 2 -> {
                val literalValue =
                    s.substringAfter(TEMPLATE_PARAM_STR_DELIMITER).substringBeforeLast(TEMPLATE_PARAM_STR_DELIMITER)
                Value(literalValue) as RefOrValue<T>
            }

            TEMPLATE_PARAM_BUILTIN_BEGIN in s && TEMPLATE_PARAM_BUILTIN_END in s -> {
                check(s.count { c -> c == TEMPLATE_PARAM_BUILTIN_BEGIN } == 1) { "Malformed template parameter builtin: $s" }
                check(s.count { c -> c == TEMPLATE_PARAM_BUILTIN_END } == 1) { "Malformed template parameter builtin: $s" }
                check(s.indexOf(TEMPLATE_PARAM_BEGIN) < s.indexOf(TEMPLATE_PARAM_END)) { "Malformed template parameter builtin: $s" }
                val refString =
                    s.substringAfter(TEMPLATE_PARAM_BUILTIN_BEGIN).substringBeforeLast(TEMPLATE_PARAM_BUILTIN_END)
                val (prefix, name) = refString.split(TEMPLATE_PARAM_BUILTIN_DELIMITER)
                // Builtins for template arguments must be constant expressions, so we can resolve them while deserializing
                val value = requireNotNull(SerializableConfig.extensionRegistrar.findBuiltinProvider<Any>(prefix)) {
                    "Could not find builtin provider for value '$refString'"
                }(name)
                Value(value) as RefOrValue<T>
            }

            else -> error("Malformed template parameter argument: $s")
        }
    }

    private fun deserializeTemplateRef(s: String): TemplateRef<T> {
        if (TEMPLATE_PARAM_BEGIN in s && TEMPLATE_PARAM_END in s) {
            // Handle parametrized template provider
            check(s.count { c -> c == TEMPLATE_PARAM_BEGIN } == 1) { "Malformed template reference: $s" }
            check(s.count { c -> c == TEMPLATE_PARAM_END } == 1) { "Malformed template reference: $s" }
            check(s.indexOf(TEMPLATE_PARAM_BEGIN) < s.indexOf(TEMPLATE_PARAM_END)) { "Malformed template reference: $s" }
            val delimiterIndex = s.indexOf(TEMPLATE_DELIMITER)
            val prefix = s.substring(1..<delimiterIndex)
            val paramBeginIndex = s.indexOf(TEMPLATE_PARAM_BEGIN)
            val paramEndIndex = s.indexOf(TEMPLATE_PARAM_END)
            val name = s.substring(delimiterIndex + 1..<paramBeginIndex)
            val paramString = s.substring(paramBeginIndex + 1..<paramEndIndex).trim()
            // @formatter:off
            val parameters = paramString.split(TEMPLATE_PARAM_DELIMITER)
                .map { param -> deserializeTemplateParameter<Any>(param.trim()) }
            // @formatter:on
            return TemplateRef(prefix, name, parameters)
        }
        val (prefix, name) = stripReferenceDelimiters(s).split(TEMPLATE_DELIMITER)
        return TemplateRef(prefix, name)
    }

    @Suppress("UNCHECKED_CAST")
    private fun deserializeString(s: String, element: JsonElement, decoder: JsonDecoder): RefOrValue<T> {
        return when {
            isBareReference(s) -> when {
                TEMPLATE_DELIMITER in s -> deserializeTemplateRef(s)
                else -> Ref(stripReferenceDelimiters(s))
            }

            containsReferences(s) -> deserializeLerpedString(s) as RefOrValue<T>
            else -> Value(decoder.json.decodeFromJsonElement(valueSerializer, element))
        }
    }

    @Suppress("UNCHECKED_CAST")
    override fun deserialize(decoder: Decoder): RefOrValue<T> {
        require(decoder is JsonDecoder) { "RefOrValueSerializer only supports JSON" }
        val element = decoder.decodeJsonElement()
        return when {
            element is JsonPrimitive && element.isString -> deserializeString(element.content, element, decoder)
            else -> Value(decoder.json.decodeFromJsonElement(valueSerializer, element))
        }
    }
}