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

package dev.karmakrafts.skroll.test

import dev.karmakrafts.skroll.api.config.Config
import dev.karmakrafts.skroll.api.context.Context
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.MessageProvider
import dev.karmakrafts.skroll.api.marker.Marker
import dev.karmakrafts.skroll.logger.DefaultLogger

internal actual class AsyncTestLogger actual constructor( // @formatter:off
    config: Config,
    context: Context
) : DefaultLogger(config, context) { // @formatter:on
    actual override fun log(level: Level, message: MessageProvider) {
        if (!isKarma) {
            super.log(level, message)
            return
        }
        super.log(level) { "${message()}\n" }
    }

    actual override fun log(marker: Marker?, level: Level, message: MessageProvider) {
        if (!isKarma) {
            super.log(marker, level, message)
            return
        }
        super.log(marker, level) { "${message()}\n" }
    }
}