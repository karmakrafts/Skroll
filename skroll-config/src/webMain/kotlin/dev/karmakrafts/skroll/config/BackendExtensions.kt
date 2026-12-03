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

import dev.karmakrafts.skroll.api.backend.Backend
import dev.karmakrafts.skroll.config.util.isNode
import js.promise.Promise
import js.promise.await
import kotlinx.io.Buffer
import kotlinx.io.files.Path
import kotlinx.io.writeString
import web.http.Response
import web.http.text

@JsName("fetch")
private external fun fetch(input: String): Promise<Response>

/**
 * Loads JSON defaults from a local file in Node.js or fetched response text in a browser,
 * then invokes [block] without restoring the previous defaults afterward.
 *
 * @param path filesystem path in Node.js or URL passed to browser fetch.
 * @param block action run after loading and decoding succeed.
 */
actual suspend fun Backend.withDefaultConfig( // @formatter:off
    path: String,
    block: suspend () -> Unit
) {  // @formatter:on
    if (isNode) {
        setDefaultConfig(Path(path))
        block()
        return
    }
    val response = fetch(path).await()
    val buffer = Buffer()
    buffer.writeString(response.text())
    setDefaultConfig(buffer)
    block()
}