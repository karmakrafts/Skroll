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

package dev.karmakrafts.skroll.config

import dev.karmakrafts.skroll.api.ExperimentalLoggingApi
import dev.karmakrafts.skroll.config.appender.LogstashAppender
import dev.karmakrafts.skroll.config.extension.ConfigExtension
import dev.karmakrafts.skroll.config.extension.ConfigExtensionRegistrar
import dev.karmakrafts.skroll.logstash.LogstashAppender as LogstashAppenderImpl

/**
 * Adds the serializable `logstash` appender type to Skroll configuration loading.
 * Resolves templates and attaches each runtime appender before starting its writer; if attachment
 * or startup fails, stops that appender before propagating the failure.
 */
@ExperimentalLoggingApi
object LogstashConfigExtension : ConfigExtension {
    override fun ConfigExtensionRegistrar.register() {
        registerAppenderType<LogstashAppender> { config, formatter ->
            val appender = LogstashAppenderImpl(
                config = config.asLogstashConfig(),
                encoder = config.encoder.resolveTemplate(config.config).asEncoder(config.config),
                pattern = config.pattern.resolveTemplate(config.config),
                formatter = formatter,
                filter = config.filter.resolveTemplate(config.config),
                name = config.name.resolveTemplate(config.config),
                autoStart = false
            )
            try {
                appender(appender)
                appender.start()
            } catch (cause: Throwable) {
                appender.stop()
                throw cause
            }
        }
    }
}