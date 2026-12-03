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

package dev.karmakrafts.skroll.api.backend

import dev.karmakrafts.skroll.api.config.ConfigSpec
import dev.karmakrafts.skroll.api.context.ContextSpec
import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.api.logger.Level
import dev.karmakrafts.skroll.api.logger.Logger
import dev.karmakrafts.skroll.api.marker.Marker
import kotlinx.coroutines.CoroutineScope
import org.jetbrains.annotations.TestOnly
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicReference

@PublishedApi
internal val currentBackend: AtomicReference<Backend> = AtomicReference(NoopBackend)

@PublishedApi
internal val isSetOnce: AtomicBoolean = AtomicBoolean(false)

/**
 * Implementation boundary of the platform-independent logging facade.
 *
 * Backends provide logger and marker creation, defaults, and runtime integration. The companion
 * delegates to the selected implementation, initially [NoopBackend]; this API does not install
 * an implementation itself. Implementations are supplied separately, for example by `skroll-core`.
 * Logger caching, environment lookup, and shutdown support are backend-specific.
 */
interface Backend {
    /** Process-wide facade delegating each backend operation to the currently selected implementation. */
    companion object : Backend {
        /**
         * Replaces the selected implementation with [backend].
         *
         * Repeated replacement is currently allowed. Existing logger and marker references are not rewritten.
         */
        fun set(backend: Backend) {
            // TODO: This should enforce being final, but this doesn't work on iOS right now due to a CAS bug..
            currentBackend.store(backend)
        }

        // @formatter:off
        /**
         * Installs [backend] and runs [block] on it only for the first successful call since [reset].
         *
         * Later calls return without installing a backend or invoking the block. The one-time flag is
         * not cleared if the block throws; ordinary [set] calls do not use this flag. Intended for tests.
         *
         * @param B Type of backend available as the block receiver.
         * @param backend Implementation to select on the first call.
         * @param block Initialization performed after selecting the backend.
         */
        @Deprecated("Use set() directly as it has the same behaviour", replaceWith = ReplaceWith("set()"))
        @TestOnly
        inline fun <B : Backend> setOnce(backend: B, block: B.() -> Unit = {}) {
            if (!isSetOnce.compareAndSet(expectedValue = false, newValue = true)) return
            set(backend)
            backend.block()
        }
        // @formatter:on

        /** Restores [NoopBackend] and clears the [setOnce] guard for tests. Existing objects are unaffected. */
        @TestOnly
        fun reset() {
            isSetOnce.store(false)
            currentBackend.store(NoopBackend)
        }

        override val name: String get() = currentBackend.load().name
        override val defaultLevel: Level get() = currentBackend.load().defaultLevel
        override val overrideLevel: Level? get() = currentBackend.load().overrideLevel
        override val defaultFormatter: Formatter get() = currentBackend.load().defaultFormatter
        override val coroutineScope: CoroutineScope get() = currentBackend.load().coroutineScope
        override val consoleColorScheme: ConsoleColorScheme get() = currentBackend.load().consoleColorScheme

        override var configSpec: ConfigSpec
            get() = currentBackend.load().configSpec
            set(value) {
                currentBackend.load().configSpec = value
            }

        override var contextSpec: ContextSpec
            get() = currentBackend.load().contextSpec
            set(value) {
                currentBackend.load().contextSpec = value
            }

        override fun addShutdownHook(hook: () -> Unit) {
            currentBackend.load().addShutdownHook(hook)
        }

        override fun createMarker(key: String, name: String, isEnabled: Boolean): Marker {
            return currentBackend.load().createMarker(key, name, isEnabled)
        }

        override fun createLogger(name: String?, contextSpec: ContextSpec): Logger {
            return currentBackend.load().createLogger(name, contextSpec)
        }

        override fun setCoroutineScopeProvider(provider: () -> CoroutineScope) {
            currentBackend.load().setCoroutineScopeProvider(provider)
        }
    }

    /** Human-readable identifier of this backend implementation. */
    val name: String

    /** Backend-provided initial severity threshold, also exposed by [Level.default]. */
    val defaultLevel: Level

    /** Optional backend-wide severity override; how it is obtained and applied is implementation-specific. */
    val overrideLevel: Level?

    /** Backend-provided formatter exposed by [Formatter.default]. */
    val defaultFormatter: Formatter

    /** Default configuration builder specification used by this backend when creating loggers. */
    var configSpec: ConfigSpec

    /** Default context specification to combine with the per-call specification when creating loggers. */
    var contextSpec: ContextSpec

    /** Scope supplied by this backend for its asynchronous logging work. */
    val coroutineScope: CoroutineScope

    /** Backend-reported console theme used to choose level colors; terminal-theme detection may be approximate. */
    val consoleColorScheme: ConsoleColorScheme

    /**
     * Supplies [provider] as the backend's source of coroutine scopes. Evaluation and lifecycle are backend-specific.
     */
    fun setCoroutineScopeProvider(provider: () -> CoroutineScope)

    /** Registers [hook] for application shutdown where the backend supports it; invocation is platform-dependent. */
    fun addShutdownHook(hook: () -> Unit)

    /**
     * Obtains a marker from this implementation. Identity reuse and caching are backend-defined.
     *
     * @param key Lookup identifier for the marker.
     * @param name Display name available to formatters.
     * @param isEnabled Requested initial marker state; enabled markers remain subject to other logging filters.
     * @return The implementation's marker for these inputs.
     */
    fun createMarker(key: String, name: String, isEnabled: Boolean): Marker

    /**
     * Obtains a logger using this backend's configuration and context policies.
     *
     * @param name Requested logger name, or `null` for backend-defined naming.
     * @param contextSpec Per-call context additions to combine with the backend defaults.
     * @return A logger supplied by this implementation; allocation and caching are backend-defined.
     */
    fun createLogger(
        name: String? = null, contextSpec: ContextSpec = {}
    ): Logger
}
