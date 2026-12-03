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

package dev.karmakrafts.skroll.api.marker


/**
 * A no-op implementation of [Marker].
 *
 * This marker is used as a safe default when no concrete marker is provided.
 * It has an empty [key] and [name] and is always disabled ([isEnabled] is
 * always `false`). Appenders/formatters can treat it as “no marker”.
 */
object NoopMarker : Marker {
    override val key: String = ""
    override val name: String = ""

    override var isEnabled: Boolean
        get() = false
        set(_) {}
}