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

package dev.karmakrafts.skroll.logstash

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Checks programmatic destination parsing, option validation, defaults, and built-in connection policies. */
@OptIn(ExperimentalLoggingApi::class)
class LogstashConfigurationTest {
    /** Checks default ports, explicit ports, surrounding whitespace, IPv4, and bracketed IPv6 endpoints. */
    @Test
    fun destinationsAcceptHostnamesIpv4AndBracketedIpv6() {
        assertEquals(LogstashDestination("localhost", 4560), LogstashDestination.parse("localhost"))
        assertEquals(LogstashDestination("127.0.0.1", 5044), LogstashDestination.parse(" 127.0.0.1:5044 "))
        assertEquals(LogstashDestination("::1", 4560), LogstashDestination.parse("[::1]"))
        assertEquals(LogstashDestination("::1", 5044), LogstashDestination.parse("[::1]:5044"))
    }

    /** Verifies malformed hosts, port syntax, port ranges, and unbracketed IPv6 are rejected. */
    @Test
    fun invalidDestinationsAreRejected() {
        listOf("", ":5044", "host:", "host:-1", "host:65536", "host:abc", "::1", "[::1", "[::1]oops", "a b").forEach {
            assertFailsWith<IllegalArgumentException>(it) { LogstashDestination.parse(it) }
        }
    }

    /** Checks direct construction validates hosts and both endpoint forms accept the port boundaries. */
    @Test
    fun destinationsValidateDirectConstructionAndPortBoundaries() {
        listOf("", " ", "a b", "a\tb", "[::1]", "a,b", "a/b").forEach { host ->
            assertFailsWith<IllegalArgumentException>(host) { LogstashDestination(host) }
        }
        listOf(-1, 65536).forEach { port ->
            assertFailsWith<IllegalArgumentException>(port.toString()) { LogstashDestination("localhost", port) }
        }
        listOf(0, 65535).forEach { port ->
            assertEquals(LogstashDestination("localhost", port), LogstashDestination.parse("localhost:$port"))
            assertEquals(LogstashDestination("::1", port), LogstashDestination.parse("[::1]:$port"))
        }
    }

    /** Checks that invalid destination lists, queue sizes, buffer sizes, and timing limits fail at construction. */
    @Test
    fun optionsValidateBeforeStartingIo() {
        assertFailsWith<IllegalArgumentException> { LogstashConfig(emptyList()) }
        assertFailsWith<IllegalArgumentException> { config(ringBufferSize = 0) }
        assertFailsWith<IllegalArgumentException> { config(ringBufferSize = 3) }
        assertFailsWith<IllegalArgumentException> { LogstashConfig(destinations, writeBufferSize = -1) }
        assertFailsWith<IllegalArgumentException> { LogstashConfig(destinations, reconnectionDelay = 0.seconds) }
        assertFailsWith<IllegalArgumentException> { LogstashConfig(destinations, connectionTimeout = (-1).seconds) }
        assertFailsWith<IllegalArgumentException> { LogstashConfig(destinations, keepAliveDuration = 0.seconds) }
    }

    /** Checks the default queue/batch sizes, retry and connection timing, admission timeout, and heartbeat text. */
    @Test
    fun defaultsMatchTcpAppender() {
        val config = config()
        assertEquals(8192, config.ringBufferSize)
        assertEquals(8192, config.writeBufferSize)
        assertEquals(30.seconds, config.reconnectionDelay)
        assertEquals(5.seconds, config.connectionTimeout)
        assertEquals(0.seconds, config.appendTimeout)
        assertEquals(60.seconds, config.shutdownGracePeriod)
        assertEquals("\n", config.keepAliveMessage)
    }

    /** Verifies primary retry thresholds, secondary lifetimes, and round-robin wraparound and expiration. */
    @Test
    fun strategiesSelectDestinationsAndExpiration() {
        val primary = PreferPrimaryStrategy(secondaryConnectionTTL = 20.seconds)
        assertEquals(0, primary.selectDestination(3, -1, null))
        assertEquals(1, primary.selectDestination(3, 0, null))
        assertEquals(2, primary.selectDestination(3, 1, 9.seconds))
        assertEquals(0, primary.selectDestination(3, 1, 10.seconds))
        assertEquals(null, primary.connectionTTL(0))
        assertEquals(20.seconds, primary.connectionTTL(1))
        val roundRobin = RoundRobinStrategy(50.milliseconds)
        assertEquals(0, roundRobin.selectDestination(3, 2, 100.seconds))
        assertEquals(50.milliseconds, roundRobin.connectionTTL(0))
    }

    /** Checks equal seeds produce the same destination sequence and the sample reaches all three targets. */
    @Test
    fun randomStrategyIsReproducibleWithAnInjectedSeed() {
        val first = RandomDestinationStrategy(random = Random(42))
        val second = RandomDestinationStrategy(random = Random(42))
        val expected = List(30) { first.selectDestination(3, -1, null) }
        assertEquals(expected, List(30) { second.selectDestination(3, -1, null) })
        assertEquals(setOf(0, 1, 2), expected.toSet())
    }

    /** Checks single-target policies never select another target and random rotation applies to every target. */
    @Test
    fun strategiesSupportSingleDestinationAndRandomConnectionLifetime() {
        val random = RandomDestinationStrategy(connectionTTL = 2.seconds, random = Random(42))
        listOf(PreferPrimaryStrategy(), RoundRobinStrategy(), random).forEach { strategy ->
            assertEquals(0, strategy.selectDestination(1, -1, null))
            assertEquals(0, strategy.selectDestination(1, 0, Duration.ZERO))
            assertEquals(0, strategy.selectDestination(1, 0, 100.seconds))
        }
        assertEquals(2.seconds, random.connectionTTL(0))
        assertEquals(2.seconds, random.connectionTTL(2))
    }

    /** Checks every lifecycle timeout rejects infinity and preserves its documented zero boundary. */
    @Test
    fun timeoutValidationDistinguishesDisabledLimitsFromPositiveIntervals() {
        val config = config()
        listOf((-1).seconds, Duration.INFINITE, -Duration.INFINITE).forEach { invalid ->
            assertFailsWith<IllegalArgumentException> { config.copy(connectionTimeout = invalid) }
            assertFailsWith<IllegalArgumentException> { config.copy(writeTimeout = invalid) }
            assertFailsWith<IllegalArgumentException> { config.copy(shutdownGracePeriod = invalid) }
        }
        listOf(Duration.ZERO, (-1).seconds, Duration.INFINITE, -Duration.INFINITE).forEach { invalid ->
            assertFailsWith<IllegalArgumentException> { config.copy(reconnectionDelay = invalid) }
            assertFailsWith<IllegalArgumentException> { config.copy(keepAliveDuration = invalid) }
            assertFailsWith<IllegalArgumentException> { config.copy(flushTimeout = invalid) }
        }
        val disabled = config.copy(
            connectionTimeout = Duration.ZERO, writeTimeout = Duration.ZERO, shutdownGracePeriod = Duration.ZERO
        )
        assertEquals(Duration.ZERO, disabled.connectionTimeout)
        assertEquals(Duration.ZERO, disabled.writeTimeout)
        assertEquals(Duration.ZERO, disabled.shutdownGracePeriod)
        assertEquals(Duration.INFINITE, config.copy(appendTimeout = Duration.INFINITE).appendTimeout)
        assertEquals((-1).seconds, config.copy(appendTimeout = (-1).seconds).appendTimeout)
    }

    /** Checks all built-in strategies reject invalid connection lifetimes at construction. */
    @Test
    fun strategiesValidateConnectionLifetimeBoundaries() {
        listOf(Duration.ZERO, (-1).seconds, Duration.INFINITE, -Duration.INFINITE).forEach { invalid ->
            assertFailsWith<IllegalArgumentException> { PreferPrimaryStrategy(secondaryConnectionTTL = invalid) }
            assertFailsWith<IllegalArgumentException> { RoundRobinStrategy(invalid) }
            assertFailsWith<IllegalArgumentException> { RandomDestinationStrategy(invalid) }
        }
        listOf((-1).seconds, Duration.INFINITE, -Duration.INFINITE).forEach { invalid ->
            assertFailsWith<IllegalArgumentException> { PreferPrimaryStrategy(minConnectionTimeBeforePrimary = invalid) }
        }
        val primary = PreferPrimaryStrategy(minConnectionTimeBeforePrimary = Duration.ZERO)
        assertEquals(0, primary.selectDestination(3, 1, Duration.ZERO))
        assertEquals(null, RoundRobinStrategy().connectionTTL(0))
        assertEquals(null, RandomDestinationStrategy().connectionTTL(0))
    }

    /** Verifies heartbeat arrays use content equality and hashing, including null versus empty payloads. */
    @Test
    fun configurationEqualityUsesHeartbeatContents() {
        val config = config().copy(keepAliveBytes = byteArrayOf(0, 1, -1))
        val copy = config.copy(keepAliveBytes = byteArrayOf(0, 1, -1))
        assertEquals(config, copy)
        assertEquals(config.hashCode(), copy.hashCode())
        assertEquals(1, setOf(config, copy).size)
        assertNotEquals(config, config.copy(keepAliveBytes = byteArrayOf(0, 1)))
        assertNotEquals(config.copy(keepAliveBytes = null), config.copy(keepAliveBytes = byteArrayOf()))
    }

    private val destinations = listOf(LogstashDestination("localhost"))

    private fun config(ringBufferSize: Int = 8192) = LogstashConfig(destinations, ringBufferSize = ringBufferSize)
}