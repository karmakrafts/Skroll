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

@file:JvmName("CoreConfigExtension$")

package dev.karmakrafts.skroll.config

import dev.karmakrafts.skroll.config.appender.LogcatAppender
import dev.karmakrafts.skroll.config.extension.ConfigExtensionRegistrar
import dev.karmakrafts.skroll.appender.LogcatAppender as LogcatAppenderImpl

internal actual fun ConfigExtensionRegistrar.registerPlatformAppenderTypes() {
    registerAppenderType<LogcatAppender> { (val pattern, val filter, val name), formatter ->
        appender(
            LogcatAppenderImpl(
                pattern.resolve(), formatter, filter.resolve(), name.resolve()
            )
        )
    }
}