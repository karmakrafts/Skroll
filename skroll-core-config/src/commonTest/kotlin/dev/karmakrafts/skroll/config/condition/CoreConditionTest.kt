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

package dev.karmakrafts.skroll.config.condition

import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.context.EmptyContext
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.Logger.CoroutineName
import dev.karmakrafts.skroll.api.logger.Logger.Name
import dev.karmakrafts.skroll.api.logger.MessageProvider
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.config.SerializableConfig
import dev.karmakrafts.skroll.config.condition.LevelCondition.Type
import dev.karmakrafts.skroll.config.override.CoroutineNameOverrideCondition
import dev.karmakrafts.skroll.config.override.LoggerNameOverrideCondition
import dev.karmakrafts.skroll.config.override.MarkerOverrideCondition
import dev.karmakrafts.skroll.config.serialization.RefOrValue
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Ref
import dev.karmakrafts.skroll.config.serialization.RefOrValue.Value
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame

/** Covers core leaf comparisons, absent context, provider failures, and transient ownership in JSON. */
class CoreConditionTest {
    private class TestLogger(override val context: Context = EmptyContext) : Logger {
        override val config: Config = Config {}
        override var level: Level = Level.FATAL
        override var isEnabled: Boolean = false

        override fun log(level: Level, message: MessageProvider) = error("Unexpected logging")
        override fun log(marker: Marker?, level: Level, message: MessageProvider) = error("Unexpected logging")
    }

    private class TestMarker(override val key: String, override val name: String) : Marker {
        override var isEnabled: Boolean = false
    }

    private data class StringCase(
        val type: StringConditionType, val matchingValue: String, val nonMatchingValue: String
    )

    private val stringCases = listOf(
        StringCase(StringConditionType.EQUALS, "prefix-middle-suffix", "middle"),
        StringCase(StringConditionType.NOT_EQUALS, "middle", "prefix-middle-suffix"),
        StringCase(StringConditionType.CONTAINS, "middle", "missing"),
        StringCase(StringConditionType.NOT_CONTAINS, "missing", "middle"),
        StringCase(StringConditionType.STARTS_WITH, "prefix", "middle"),
        StringCase(StringConditionType.NOT_STARTS_WITH, "middle", "prefix"),
        StringCase(StringConditionType.ENDS_WITH, "suffix", "middle"),
        StringCase(StringConditionType.NOT_ENDS_WITH, "middle", "suffix")
    )

    private val stringFactories: List<(RefOrValue<StringConditionType>, RefOrValue<String>) -> AbstractSerializableCondition> =
        listOf(
            { type, value -> MessageCondition(type, value) },
            { type, value -> LoggerNameCondition(type, value) },
            { type, value -> CoroutineNameCondition(type, value) })

    private fun assertStringComparisons(
        logger: Logger,
        message: String,
        factory: (RefOrValue<StringConditionType>, RefOrValue<String>) -> AbstractSerializableCondition
    ) {
        for (case in stringCases) {
            for ((value, expected) in listOf(case.matchingValue to true, case.nonMatchingValue to false)) {
                val condition = factory(Value(case.type), Value(value))
                assertEquals(expected, condition(logger, Level.INFO, message, null), "$condition")
            }
        }
    }

    /** Checks equality and strict ordering against entry severity independently of the logger threshold. */
    @Test
    fun levelConditionsCompareEventLevelRatherThanLoggerThreshold() {
        val logger = TestLogger()
        val expected = mapOf(
            Type.EQUALS to setOf(Level.INFO),
            Type.NOT_EQUALS to setOf(Level.TRACE, Level.DEBUG, Level.WARN, Level.ERROR, Level.FATAL),
            Type.BELOW to setOf(Level.TRACE, Level.DEBUG),
            Type.ABOVE to setOf(Level.WARN, Level.ERROR, Level.FATAL)
        )

        for ((type, matchingLevels) in expected) {
            val condition = LevelCondition(Value(type), Value(Level.INFO))
            for (level in Level.entries) {
                assertEquals(level in matchingLevels, condition(logger, level, "message", null), "$type: $level")
            }
        }
        for (level in Level.entries) {
            val below = LevelCondition(Value(Type.BELOW), Value(level))
            val above = LevelCondition(Value(Type.ABOVE), Value(level))
            assertFalse(below(logger, level, "message", null))
            assertFalse(above(logger, level, "message", null))
        }
    }

    /** Exercises each string operation against the supplied log message. */
    @Test
    fun messageConditionsApplyEveryStringComparisonToTheMessage() {
        assertStringComparisons(TestLogger(), "prefix-middle-suffix") { type, value -> MessageCondition(type, value) }
    }

    /** Distinguishes the logger-name context field from coroutine context and message text. */
    @Test
    fun loggerNameConditionsUseTheLoggerNameRatherThanCoroutineNameOrMessage() {
        val logger = TestLogger(Context {
            value(Name("prefix-middle-suffix"))
            value(CoroutineName("unrelated"))
        })

        assertStringComparisons(logger, "unrelated") { type, value -> LoggerNameCondition(type, value) }
    }

    /** Distinguishes the coroutine-name context field from logger context and message text. */
    @Test
    fun coroutineNameConditionsUseTheCoroutineNameRatherThanLoggerNameOrMessage() {
        val logger = TestLogger(Context {
            value(Name("unrelated"))
            value(CoroutineName("prefix-middle-suffix"))
        })

        assertStringComparisons(logger, "unrelated") { type, value -> CoroutineNameCondition(type, value) }
    }

    /** Override predicates use their selected context field for every string operation. */
    @Test
    fun nameOverridesApplyEveryComparisonToTheSelectedContextField() {
        val loggerName = TestLogger(Context {
            value(Name("prefix-middle-suffix"))
            value(CoroutineName("unrelated"))
        })
        val coroutineName = TestLogger(Context {
            value(Name("unrelated"))
            value(CoroutineName("prefix-middle-suffix"))
        })
        for (case in stringCases) {
            for ((value, expected) in listOf(case.matchingValue to true, case.nonMatchingValue to false)) {
                val loggerOverride = LoggerNameOverrideCondition(Value(case.type), Value(value))
                val coroutineOverride = CoroutineNameOverrideCondition(Value(case.type), Value(value))
                assertEquals(expected, loggerOverride(loggerName, Level.INFO, null), "$loggerOverride")
                assertEquals(expected, coroutineOverride(coroutineName, Level.INFO, null), "$coroutineOverride")
            }
        }
    }

    /** Checks negated comparison behavior for absent names in both filters and override predicates. */
    @Test
    fun missingContextNamesMatchOnlyNegatedComparisonsInFiltersAndOverrides() {
        val withoutLoggerName = TestLogger(Context { value(CoroutineName("value")) })
        val withoutCoroutineName = TestLogger(Context { value(Name("value")) })
        val negativeTypes = setOf(
            StringConditionType.NOT_EQUALS,
            StringConditionType.NOT_CONTAINS,
            StringConditionType.NOT_STARTS_WITH,
            StringConditionType.NOT_ENDS_WITH,
        )

        for (type in StringConditionType.entries) {
            for (value in listOf("", "value")) {
                val operation = Value(type)
                val operand = Value(value)
                val expected = type in negativeTypes
                val loggerName = LoggerNameCondition(operation, operand)
                val coroutineName = CoroutineNameCondition(operation, operand)
                val loggerOverride = LoggerNameOverrideCondition(operation, operand)
                val coroutineOverride = CoroutineNameOverrideCondition(operation, operand)
                assertEquals(
                    expected,
                    loggerName(withoutLoggerName, Level.INFO, "value", null),
                    "$type: '$value'",
                )
                assertEquals(
                    expected,
                    coroutineName(withoutCoroutineName, Level.INFO, "value", null),
                    "$type: '$value'",
                )
                assertEquals(
                    expected,
                    loggerOverride(withoutLoggerName, Level.INFO, null),
                    "$type: '$value'",
                )
                assertEquals(
                    expected,
                    coroutineOverride(withoutCoroutineName, Level.INFO, null),
                    "$type: '$value'",
                )
            }
        }
    }

    /** Verifies empty-string matching and case sensitivity across all string-based leaf filters. */
    @Test
    fun stringConditionsDistinguishEmptyStringsFromMissingContextAndAreCaseSensitive() {
        val positiveTypes = setOf(
            StringConditionType.EQUALS,
            StringConditionType.CONTAINS,
            StringConditionType.STARTS_WITH,
            StringConditionType.ENDS_WITH
        )
        for (input in listOf("", "VALUE")) {
            val logger = TestLogger(Context {
                value(Name(input))
                value(CoroutineName(input))
            })
            for (type in StringConditionType.entries) {
                for (factory in stringFactories) {
                    val value = if (input.isEmpty()) "" else "value"
                    val condition = factory(Value(type), Value(value))
                    val expected = if (input.isEmpty()) type in positiveTypes else type !in positiveTypes
                    assertEquals(expected, condition(logger, Level.INFO, input, null), "$condition: '$input'")
                }
            }
        }
    }

    /** Ensures each marker operation reads only its selected key or display-name field. */
    @Test
    fun markerComparisonsDistinguishKeysFromDisplayNames() {
        val types = mapOf(
            StringConditionType.EQUALS to (MarkerConditionType.KEY_EQUALS to MarkerConditionType.NAME_EQUALS),
            StringConditionType.NOT_EQUALS to (MarkerConditionType.KEY_NOT_EQUALS to MarkerConditionType.NAME_NOT_EQUALS),
            StringConditionType.CONTAINS to (MarkerConditionType.KEY_CONTAINS to MarkerConditionType.NAME_CONTAINS),
            StringConditionType.NOT_CONTAINS to (MarkerConditionType.KEY_NOT_CONTAINS to MarkerConditionType.NAME_NOT_CONTAINS),
            StringConditionType.STARTS_WITH to (MarkerConditionType.KEY_STARTS_WITH to MarkerConditionType.NAME_STARTS_WITH),
            StringConditionType.NOT_STARTS_WITH to (MarkerConditionType.KEY_NOT_STARTS_WITH to MarkerConditionType.NAME_NOT_STARTS_WITH),
            StringConditionType.ENDS_WITH to (MarkerConditionType.KEY_ENDS_WITH to MarkerConditionType.NAME_ENDS_WITH),
            StringConditionType.NOT_ENDS_WITH to (MarkerConditionType.KEY_NOT_ENDS_WITH to MarkerConditionType.NAME_NOT_ENDS_WITH)
        )
        val logger = TestLogger()
        val keyMarker = TestMarker("prefix-middle-suffix", "unrelated")
        val nameMarker = TestMarker("unrelated", "prefix-middle-suffix")

        for (case in stringCases) {
            val (keyType, nameType) = types.getValue(case.type)
            for ((value, expected) in listOf(case.matchingValue to true, case.nonMatchingValue to false)) {
                val keyCondition = MarkerCondition(Value(keyType), Value(value))
                val nameCondition = MarkerCondition(Value(nameType), Value(value))
                assertEquals(expected, keyCondition(logger, Level.INFO, "message", keyMarker), "$keyCondition")
                assertEquals(expected, nameCondition(logger, Level.INFO, "message", nameMarker), "$nameCondition")
                val keyOverride = MarkerOverrideCondition(Value(keyType), Value(value))
                val nameOverride = MarkerOverrideCondition(Value(nameType), Value(value))
                assertEquals(expected, keyOverride(logger, Level.INFO, keyMarker), "$keyOverride")
                assertEquals(expected, nameOverride(logger, Level.INFO, nameMarker), "$nameOverride")
            }
        }
    }

    /** Checks absent-marker results, including the rejecting behavior of NOT_CONTAINS. */
    @Test
    fun nullMarkersFollowEachComparisonNullSemantics() {
        val matchingTypes = setOf(
            MarkerConditionType.KEY_NOT_EQUALS,
            MarkerConditionType.NAME_NOT_EQUALS,
            MarkerConditionType.KEY_NOT_STARTS_WITH,
            MarkerConditionType.NAME_NOT_STARTS_WITH,
            MarkerConditionType.KEY_NOT_ENDS_WITH,
            MarkerConditionType.NAME_NOT_ENDS_WITH
        )
        val logger = TestLogger()

        for (type in MarkerConditionType.entries) {
            for (value in listOf("", "value")) {
                val condition = MarkerCondition(Value(type), Value(value))
                assertEquals(type in matchingTypes, condition(logger, Level.INFO, "message", null), "$condition")
                val override = MarkerOverrideCondition(Value(type), Value(value))
                assertEquals(type in matchingTypes, override(logger, Level.INFO, null), "$override")
            }
        }
    }

    /** Ensures missing operation or operand providers fail rather than silently accepting an entry. */
    @Test
    fun leafConditionsRejectUnresolvedOperationAndValueReferences() {
        val missing = "missing-condition-test-provider"
        val operation = Ref<Nothing>(missing)
        val value = Ref<Nothing>(missing)
        val conditions = stringFactories.flatMap { factory ->
            listOf(
                factory(operation, Value("value")), factory(Value(StringConditionType.EQUALS), value)
            )
        } + listOf(
            LevelCondition(operation, Value(Level.INFO)),
            LevelCondition(Value(Type.EQUALS), value),
            MarkerCondition(operation, Value("value")),
            MarkerCondition(Value(MarkerConditionType.KEY_EQUALS), value)
        )
        val logger = TestLogger(Context {
            value(Name("value"))
            value(CoroutineName("value"))
        })

        for (condition in conditions) {
            val exception = assertFailsWith<IllegalStateException> {
                condition(logger, Level.INFO, "value", TestMarker("value", "value"))
            }
            assertEquals("Could not resolve provider for config reference '$missing'", exception.message)
        }
    }

    /** Checks unnamed defaults and identity-preserving replacement of inherited configuration ownership. */
    @Test
    fun leafConditionsInheritReplaceableConfigAndDefaultToUnnamed() {
        val conditions = stringFactories.map { it(Value(StringConditionType.EQUALS), Value("value")) } + listOf(
            LevelCondition(Value(Type.EQUALS), Value(Level.INFO)),
            MarkerCondition(Value(MarkerConditionType.KEY_EQUALS), Value("value"))
        )
        val first = SerializableConfig()
        val second = SerializableConfig()

        for (condition in conditions) {
            assertNull(condition.name.resolve())
            condition.config = first
            assertSame(first, condition.config)
            condition.config = second
            assertSame(second, condition.config)
        }
    }

    private fun <T : AbstractSerializableCondition> assertRoundTrip(condition: T, serializer: KSerializer<T>) {
        condition.config = SerializableConfig()
        val encoded = Json.encodeToString(serializer, condition)
        assertEquals(setOf("condition", "value", "name"), Json.parseToJsonElement(encoded).jsonObject.keys)
        val decoded = Json.decodeFromString(serializer, encoded)
        assertEquals(condition, decoded)
        val exception = assertFails { decoded.config }
        assertEquals("lateinit property _config has not been initialized", exception.message)
    }

    /** Round-trips each leaf filter's constructor state while excluding configuration ownership. */
    @Test
    fun leafConditionSerializationRetainsConstructorPropertiesButNotConfig() {
        val type = Value(StringConditionType.CONTAINS)
        val value = Value("value")
        val name = Value("named")

        assertRoundTrip(MessageCondition(type, value, name), MessageCondition.serializer())
        assertRoundTrip(LoggerNameCondition(type, value, name), LoggerNameCondition.serializer())
        assertRoundTrip(CoroutineNameCondition(type, value, name), CoroutineNameCondition.serializer())
        assertRoundTrip(
            LevelCondition(Value(Type.ABOVE), Value(Level.WARN), name), LevelCondition.serializer()
        )
        assertRoundTrip(
            MarkerCondition(Value(MarkerConditionType.NAME_CONTAINS), value, name), MarkerCondition.serializer()
        )
    }
}