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

package dev.karmakrafts.skroll.java

import dev.karmakrafts.skroll.api.logger.Level
import java.util.logging.Level as JavaLevel

/**
 * Maps Skroll severity to JUL: trace to `FINEST`, debug to `FINE`, info to `INFO`,
 * warn to `WARNING`, and both error and fatal to `SEVERE`.
 */
fun Level.asJavaLevel(): JavaLevel = when (this) {
    Level.TRACE -> JavaLevel.FINEST
    Level.DEBUG -> JavaLevel.FINE
    Level.INFO -> JavaLevel.INFO
    Level.WARN -> JavaLevel.WARNING
    Level.ERROR, Level.FATAL -> JavaLevel.SEVERE
}

/**
 * Maps JUL severity to Skroll, using info for levels not explicitly recognized.
 *
 * `ALL`, `FINEST`, and `FINER` become trace; `FINE` becomes debug; `WARNING` becomes warn;
 * `SEVERE` becomes error; and `OFF` becomes fatal rather than disabling the logger.
 */
fun JavaLevel.asSkrollLevel(): Level = when (this) {
    JavaLevel.ALL, JavaLevel.FINEST, JavaLevel.FINER -> Level.TRACE
    JavaLevel.FINE -> Level.DEBUG
    JavaLevel.WARNING -> Level.WARN
    JavaLevel.SEVERE -> Level.ERROR
    JavaLevel.OFF -> Level.FATAL
    else -> Level.INFO
}