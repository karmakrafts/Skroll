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
import platform.windows.EVENTLOG_ERROR_TYPE
import platform.windows.EVENTLOG_INFORMATION_TYPE
import platform.windows.EVENTLOG_WARNING_TYPE
import platform.windows.WORD

/**
 * Windows Event Log type corresponding to this [Level].
 *
 * This maps Lognity levels to Win32 Event Log types used by ReportEvent.
 *
 * Mapping:
 * - TRACE -> [EVENTLOG_INFORMATION_TYPE]
 * - DEBUG -> [EVENTLOG_INFORMATION_TYPE]
 * - INFO -> [EVENTLOG_INFORMATION_TYPE]
 * - WARN -> [EVENTLOG_WARNING_TYPE]
 * - ERROR -> [EVENTLOG_ERROR_TYPE]
 * - FATAL -> [EVENTLOG_ERROR_TYPE]
 */
val Level.eventType: WORD
    get() = when (this) {
        Level.TRACE, Level.DEBUG, Level.INFO -> EVENTLOG_INFORMATION_TYPE
        Level.WARN -> EVENTLOG_WARNING_TYPE
        Level.ERROR, Level.FATAL -> EVENTLOG_ERROR_TYPE
    }.toUShort()