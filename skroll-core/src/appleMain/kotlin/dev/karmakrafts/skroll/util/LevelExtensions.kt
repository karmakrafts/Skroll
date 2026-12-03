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

package dev.karmakrafts.skroll.util

import dev.karmakrafts.skroll.api.logger.Level
import platform.darwin.OS_LOG_TYPE_DEBUG
import platform.darwin.OS_LOG_TYPE_ERROR
import platform.darwin.OS_LOG_TYPE_FAULT
import platform.darwin.OS_LOG_TYPE_INFO
import platform.darwin.os_log_type_t

/**
 * Apple os_log type corresponding to this [Level].
 *
 * This maps Lognity levels to Darwin's unified logging system types used by os_log.
 *
 * Mapping:
 * - TRACE -> [OS_LOG_TYPE_DEBUG]
 * - DEBUG -> [OS_LOG_TYPE_DEBUG]
 * - INFO -> [OS_LOG_TYPE_INFO]
 * - WARN -> [OS_LOG_TYPE_INFO]
 * - ERROR -> [OS_LOG_TYPE_ERROR]
 * - FATAL -> [OS_LOG_TYPE_FAULT]
 */
val Level.osLogType: os_log_type_t
    get() = when (this) {
        Level.DEBUG, Level.TRACE -> OS_LOG_TYPE_DEBUG
        Level.INFO, Level.WARN -> OS_LOG_TYPE_INFO
        Level.ERROR -> OS_LOG_TYPE_ERROR
        Level.FATAL -> OS_LOG_TYPE_FAULT
    }