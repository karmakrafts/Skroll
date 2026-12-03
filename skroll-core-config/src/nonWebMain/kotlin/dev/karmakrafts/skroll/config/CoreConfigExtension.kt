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

import dev.karmakrafts.skroll.config.appender.FileAppender
import dev.karmakrafts.skroll.config.appender.RollingFileAppender
import dev.karmakrafts.skroll.config.extension.ConfigExtensionRegistrar

internal actual fun ConfigExtensionRegistrar.registerNonWebAppenderTypes() {
    // Fixed path
    registerAppenderType<FileAppender> { (val pattern, val path, val filter, val name), formatter ->
        fileAppender( // @formatter:off
            path.resolve(),
            pattern.resolve(),
            formatter,
            filter.resolve(),
            name.resolve()
        ) // @formatter:on
    }
    // Rolling file
    registerAppenderType<RollingFileAppender> { (val pattern, val basePath, val filter, val name, val fileCount, val maxFileSize, val useTimestamps, val deleteExisting, val latestSuffix), formatter ->
        rollingFileAppender(
            basePath.resolve(),
            pattern.resolve(),
            formatter,
            filter.resolve(),
            name.resolve(),
            fileCount.resolve(),
            maxFileSize.resolve(),
            useTimestamps.resolve(),
            deleteExisting.resolve(),
            latestSuffix.resolve()
        )
    }
}