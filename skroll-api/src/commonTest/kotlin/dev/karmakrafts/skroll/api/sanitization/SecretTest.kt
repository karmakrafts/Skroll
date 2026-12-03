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

package dev.karmakrafts.skroll.api.sanitization

import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.context.EmptyContext
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.logger.MessageProvider
import dev.karmakrafts.skroll.api.logger.MessageScope
import dev.karmakrafts.skroll.api.marker.Marker
import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks configured secret rendering, including null and empty-string inputs. */
class SecretTest {
    private class TestLogger(override val config: Config) : Logger {
        override val context: Context = EmptyContext
        override var level: Level = Level.INFO
        override var isEnabled: Boolean = true
        override fun log(level: Level, message: MessageProvider) = Unit
        override fun log(marker: Marker?, level: Level, message: MessageProvider) = Unit
        override fun flush() = Unit
    }

    /** Checks that disabled sanitization returns the original secret text. */
    @Test
    fun testSecretDisabled() {
        val logger = TestLogger(Config(sanitizationMode = SanitizationMode.DISABLED))
        val value = "my-secret-password"
        with(logger) {
            with(MessageScope) {
                assertEquals(value, secret(value))
            }
        }
    }

    /** Checks one asterisk per character for an eight-character secret. */
    @Test
    fun testSecretObfuscate() {
        val logger = TestLogger(Config(sanitizationMode = SanitizationMode.OBFUSCATE))
        val value = "password"
        with(logger) {
            with(MessageScope) {
                assertEquals("********", secret(value))
            }
        }
    }

    /** Checks fixed replacement with three asterisks for an eight-character secret. */
    @Test
    fun testSecretObfuscateFixed() {
        val logger = TestLogger(Config(sanitizationMode = SanitizationMode.OBFUSCATE_FIXED))
        val value = "password"
        with(logger) {
            with(MessageScope) {
                assertEquals("***", secret(value))
            }
        }
    }

    /** Checks that hiding a nonempty secret produces an empty string. */
    @Test
    fun testSecretHide() {
        val logger = TestLogger(Config(sanitizationMode = SanitizationMode.HIDE))
        val value = "sensitive"
        with(logger) {
            with(MessageScope) {
                assertEquals("", secret(value))
            }
        }
    }

    /** Checks that null is stringified before length-preserving obfuscation, producing four asterisks. */
    @Test
    fun testSecretWithNull() {
        val logger = TestLogger(Config(sanitizationMode = SanitizationMode.OBFUSCATE))
        with(logger) {
            with(MessageScope) {
                assertEquals("****", secret(null)) // "null".length == 4
            }
        }
    }

    /** Checks that length-preserving obfuscation of an empty string stays empty. */
    @Test
    fun testSecretEmptyString() {
        val logger = TestLogger(Config(sanitizationMode = SanitizationMode.OBFUSCATE))
        with(logger) {
            with(MessageScope) {
                assertEquals("", secret(""))
            }
        }
    }
}