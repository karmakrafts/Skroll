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
import kotlin.random.Random.Default
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Strategies are invoked only by the writer; a null connection duration denotes a failed attempt. */
@ExperimentalLoggingApi
interface DestinationConnectionStrategy {
    fun selectDestination(destinationCount: Int, previousIndex: Int, connectionDuration: Duration?): Int
    fun connectionTTL(destinationIndex: Int): Duration? = null
}

@ExperimentalLoggingApi
class PreferPrimaryStrategy(
    val minConnectionTimeBeforePrimary: Duration = 10.seconds, val secondaryConnectionTTL: Duration? = null
) : DestinationConnectionStrategy {
    init {
        require(minConnectionTimeBeforePrimary.isFinite() && minConnectionTimeBeforePrimary >= Duration.ZERO)
        validateConnectionTTL(secondaryConnectionTTL)
    }

    override fun selectDestination(destinationCount: Int, previousIndex: Int, connectionDuration: Duration?): Int =
        if (connectionDuration != null && connectionDuration >= minConnectionTimeBeforePrimary) 0
        else (previousIndex + 1) % destinationCount

    override fun connectionTTL(destinationIndex: Int): Duration? =
        if (destinationIndex == 0) null else secondaryConnectionTTL
}

@ExperimentalLoggingApi
class RoundRobinStrategy(val connectionTTL: Duration? = null) : DestinationConnectionStrategy {
    init {
        validateConnectionTTL(connectionTTL)
    }

    override fun selectDestination(destinationCount: Int, previousIndex: Int, connectionDuration: Duration?): Int =
        (previousIndex + 1) % destinationCount

    override fun connectionTTL(destinationIndex: Int): Duration? = connectionTTL
}

@ExperimentalLoggingApi
class RandomDestinationStrategy(
    val connectionTTL: Duration? = null, private val random: Random = Default
) : DestinationConnectionStrategy {
    init {
        validateConnectionTTL(connectionTTL)
    }

    override fun selectDestination(destinationCount: Int, previousIndex: Int, connectionDuration: Duration?): Int =
        random.nextInt(destinationCount)

    override fun connectionTTL(destinationIndex: Int): Duration? = connectionTTL
}

@ExperimentalLoggingApi
private fun validateConnectionTTL(duration: Duration?) {
    require(duration == null || duration.isFinite() && duration > Duration.ZERO) { "Connection TTL must be positive and finite" }
}