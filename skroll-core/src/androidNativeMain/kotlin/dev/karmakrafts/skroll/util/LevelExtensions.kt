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
import platform.android.ANDROID_LOG_DEBUG
import platform.android.ANDROID_LOG_ERROR
import platform.android.ANDROID_LOG_FATAL
import platform.android.ANDROID_LOG_INFO
import platform.android.ANDROID_LOG_VERBOSE
import platform.android.ANDROID_LOG_WARN

/**
 * Native Android logging priority for this severity, converted to an [Int].
 *
 * Trace maps to [ANDROID_LOG_VERBOSE], debug to [ANDROID_LOG_DEBUG], info to
 * [ANDROID_LOG_INFO], warn to [ANDROID_LOG_WARN], error to [ANDROID_LOG_ERROR],
 * and fatal to [ANDROID_LOG_FATAL].
 */
val Level.logcatLevel: Int
    get() = when (this) {
        Level.TRACE -> ANDROID_LOG_VERBOSE
        Level.DEBUG -> ANDROID_LOG_DEBUG
        Level.WARN -> ANDROID_LOG_WARN
        Level.ERROR -> ANDROID_LOG_ERROR
        Level.FATAL -> ANDROID_LOG_FATAL
        Level.INFO -> ANDROID_LOG_INFO
    }.toInt()