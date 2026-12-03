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
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UnsafeNumber
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.io.Buffer
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.getBytes

@PublishedApi
@OptIn(ExperimentalForeignApi::class, UnsafeNumber::class)
internal fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    val byteArray = ByteArray(size)
    if (size > 0) {
        byteArray.usePinned { pinned ->
            getBytes(pinned.addressOf(0), length)
        }
    }
    return byteArray
}

/**
 * Reads [path] from the main application bundle, installs the JSON defaults, and invokes [block].
 * The first dot-separated component is the resource name and the last is its extension.
 * Defaults remain installed after the block; a missing or unreadable resource fails before invocation.
 *
 * @param path bundle resource name with an optional extension.
 * @param block action run after the resource is decoded.
 */
actual suspend fun Backend.withDefaultConfig(path: String, block: suspend () -> Unit) {
    val split = path.split(".")
    val fileEnding = if (split.size > 1) split.last() else null

    val bundle = NSBundle.mainBundle
    val path = bundle.pathForResource(split[0], fileEnding) ?: error("Unable to locate logger config '$path'")
    val data = NSData.dataWithContentsOfFile(path)?.toByteArray() ?: error("Unable to read logger config")
    Backend.setDefaultConfig(Buffer().also { it.write(data) })
    block()
}
