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

package dev.karmakrafts.skroll.config.extension

import dev.karmakrafts.skroll.api.format.Formatter
import dev.karmakrafts.skroll.config.SerializableConfigDsl
import dev.karmakrafts.skroll.config.appender.AppenderFactory
import dev.karmakrafts.skroll.config.appender.SerializableAppender
import dev.karmakrafts.skroll.config.condition.SerializableCondition
import dev.karmakrafts.skroll.config.override.SerializableOverrideCondition
import kotlinx.atomicfu.locks.ReentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import kotlin.concurrent.atomics.AtomicReference
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import kotlin.reflect.KClass

/**
 * Collects polymorphic configuration types, appender/formatter factories, and reference providers.
 * Extensions receive the shared instance through [ConfigExtension.register]. Serializable type
 * registrations must precede the first access to the shared configuration serializers module.
 */
@SerializableConfigDsl
class ConfigExtensionRegistrar internal constructor() {
    @PublishedApi
    internal val lock: ReentrantLock = ReentrantLock()

    @PublishedApi
    internal val appenderTypes: AtomicReference<PolymorphicModuleBuilder<SerializableAppender>.() -> Unit> =
        AtomicReference {}

    @PublishedApi
    internal val appenderFactories: HashMap<KClass<out SerializableAppender>, AppenderFactory<SerializableAppender>> =
        HashMap()

    @PublishedApi
    internal val conditionTypes: AtomicReference<PolymorphicModuleBuilder<SerializableCondition>.() -> Unit> =
        AtomicReference {}

    @PublishedApi
    internal val overrideConditionTypes: AtomicReference<PolymorphicModuleBuilder<SerializableOverrideCondition>.() -> Unit> =
        AtomicReference {}

    internal val formatterFactories: HashMap<String, () -> Formatter> = HashMap()
    internal val providers: HashMap<String, Provider<Any?>> = HashMap()
    internal val templateProviders: HashMap<String, TemplateProvider<Any?>> = HashMap()
    internal val builtinProviders: HashMap<String, BuiltinProvider<Any?>> = HashMap()

    /**
     * Looks up a built-in token resolver without invoking it.
     *
     * @param T expected result type; the registry does not verify this type argument.
     * @param prefix case-sensitive registration key.
     * @return the registered callback, or null if absent.
     */
    @Suppress("UNCHECKED_CAST")
    fun <T> findBuiltinProvider(prefix: String): BuiltinProvider<T>? = lock.withLock {
        return builtinProviders[prefix] as? BuiltinProvider<T>
    }

    /**
     * Installs or replaces the resolver for a built-in prefix, used by `<prefix.name>` arguments.
     *
     * @param prefix case-sensitive key preceding the dot.
     * @param provider callback receiving the token after the dot.
     */
    fun registerBuiltinProvider(prefix: String, provider: BuiltinProvider<Any?>) = lock.withLock {
        builtinProviders[prefix] = provider
    }

    /**
     * Installs a built-in resolver returning the first entry with an exactly matching [Enum.name],
     * or null for an unknown name.
     *
     * @param E enum type exposed by the resolver.
     * @param prefix registration key, replacing any existing built-in provider.
     * @param values entries searched on each invocation.
     */
    fun <E : Enum<E>> registerBuiltinEnum(prefix: String, values: Iterable<E>) {
        registerBuiltinProvider(prefix) { name ->
            values.find { entry -> entry.name == name }
        }
    }

    /**
     * Looks up a configuration-aware template resolver without invoking it.
     *
     * @param T expected result type, unchecked by the registry.
     * @param prefix case-sensitive template prefix.
     * @return the registered callback, or null if absent.
     */
    @Suppress("UNCHECKED_CAST")
    fun <T> findTemplateProvider(prefix: String): TemplateProvider<T>? = lock.withLock {
        return templateProviders[prefix] as? TemplateProvider<T>
    }

    /**
     * Installs or replaces a resolver for `{prefix:name}` template references.
     *
     * @param prefix case-sensitive key preceding the colon.
     * @param provider callback receiving the configuration as receiver and the template name as argument.
     */
    fun registerTemplateProvider(prefix: String, provider: TemplateProvider<Any?>) = lock.withLock {
        templateProviders[prefix] = provider
    }

    /**
     * Looks up the callback used to resolve a plain named reference.
     *
     * @param T expected result type, unchecked by the registry.
     * @param name case-sensitive reference name.
     * @return the registered callback without invoking it, or null if absent.
     */
    @Suppress("UNCHECKED_CAST")
    fun <T> findProvider(name: String): Provider<T>? = lock.withLock {
        return providers[name] as? Provider<T>
    }

    /**
     * Installs or replaces the callback invoked when `{name}` is resolved.
     *
     * @param name case-sensitive reference key.
     * @param provider callback evaluated separately on each resolution.
     */
    fun registerProvider(name: String, provider: Provider<Any?>) = lock.withLock {
        providers[name] = provider
    }

    /**
     * Installs or replaces the formatter factory selected by an appender's formatter name.
     *
     * @param name case-sensitive formatter identifier.
     * @param factory callback called for each appender converted to a runtime configuration.
     */
    fun registerFormatterType(name: String, factory: () -> Formatter) = lock.withLock {
        formatterFactories[name] = factory
    }

    /**
     * Adds [A] to polymorphic appender serialization and associates it with a runtime builder callback.
     *
     * @param A serializable appender description class.
     * @param factory callback stored for later runtime configuration construction, not invoked here.
     */
    @Suppress("UNCHECKED_CAST")
    inline fun <reified A : SerializableAppender> registerAppenderType(noinline factory: AppenderFactory<A>) {
        contract {
            callsInPlace(factory, InvocationKind.AT_MOST_ONCE)
        }
        val oldCallback = appenderTypes.load()
        appenderTypes.store {
            oldCallback()
            subclass(A::class)
        }
        lock.withLock {
            appenderFactories[A::class] = factory as AppenderFactory<SerializableAppender>
        }
    }

    /**
     * Adds [C] to the polymorphic serializable filter-condition registrations.
     *
     * @param C condition class whose serializer is registered.
     */
    inline fun <reified C : SerializableCondition> registerConditionType() {
        val oldCallback = conditionTypes.load()
        conditionTypes.store {
            oldCallback()
            subclass(C::class)
        }
    }

    /**
     * Adds [C] to the polymorphic logger-override predicate registrations.
     *
     * @param C override condition class whose serializer is registered.
     */
    inline fun <reified C : SerializableOverrideCondition> registerOverrideConditionType() {
        val oldCallback = overrideConditionTypes.load()
        overrideConditionTypes.store {
            oldCallback()
            subclass(C::class)
        }
    }

    internal fun createSerializersModule(): SerializersModule = SerializersModule {
        polymorphic(SerializableAppender::class) { appenderTypes.load()() }
        polymorphic(SerializableCondition::class) { conditionTypes.load()() }
        polymorphic(SerializableOverrideCondition::class) { overrideConditionTypes.load()() }
    }
}