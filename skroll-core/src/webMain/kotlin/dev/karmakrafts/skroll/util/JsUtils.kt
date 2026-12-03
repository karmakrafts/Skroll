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

@file:OptIn(ExperimentalWasmJsInterop::class)

package dev.karmakrafts.skroll.util

import web.window.window

internal external interface ProcessEnv : JsAny {
    val LOGNITY_DEFAULT_LEVEL: String?
}

internal external interface Process : JsAny {
    val env: ProcessEnv
    fun on(signalName: String, callback: () -> Unit)
}

internal external interface ExtendedMediaQuery : JsAny {
    val matches: Boolean
}

internal external interface ExtendedWindow : JsAny {
    val webdriver: Boolean?
    fun matchMedia(query: String): ExtendedMediaQuery?
}

private fun checkIsNode(): Boolean = js("""typeof process !== 'undefined' && process.release.name === 'node'""")
private fun checkIsKarma(): Boolean = js("""window !== 'undefined' && window.__karma__ !== 'undefined'""")
private fun checkIsMocha(): Boolean = js("""typeof mocha !== 'undefined'""")

internal fun getProcess(): Process = js("""process""")
private fun getUserAgent(): String = js("""window.navigator.userAgent""")

internal val isNode: Boolean = checkIsNode()
internal val isChrome: Boolean = !isNode && "chrome" in getUserAgent().lowercase()
internal val isKarma: Boolean = !isNode && checkIsKarma()
internal val isMocha: Boolean = checkIsMocha()
internal val isTestRunner: Boolean get() = isKarma || isMocha

internal val isDarkColorScheme: Boolean by lazy {
    if (isNode || isTestRunner) return@lazy true
    val extWindow = window.unsafeCast<ExtendedWindow>()
    extWindow.webdriver == true || extWindow.matchMedia("(prefers-color-scheme: dark)")?.matches == true
}
