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

import android.util.Log
import dev.karmakrafts.skroll.api.logger.Level

/**
 * Android Logcat priority corresponding to this [Level].
 *
 * Mapping:
 * - TRACE -> [Log.VERBOSE]
 * - DEBUG -> [Log.DEBUG]
 * - INFO -> [Log.INFO]
 * - WARN -> [Log.WARN]
 * - ERROR -> [Log.ERROR]
 * - FATAL -> [Log.ASSERT]
 */
val Level.logcatLevel: Int
    get() = when (this) {
        Level.TRACE -> Log.VERBOSE
        Level.DEBUG -> Log.DEBUG
        Level.INFO -> Log.INFO
        Level.WARN -> Log.WARN
        Level.ERROR -> Log.ERROR
        Level.FATAL -> Log.ASSERT
    }