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

package dev.karmakrafts.skroll.slf4j

import com.google.auto.service.AutoService
import org.slf4j.ILoggerFactory
import org.slf4j.IMarkerFactory
import org.slf4j.helpers.BasicMDCAdapter
import org.slf4j.spi.MDCAdapter
import org.slf4j.spi.SLF4JServiceProvider

/**
 * SLF4J 2.0 service provider exposing Skroll's logger and marker factories.
 *
 * Supplies a lazily created [BasicMDCAdapter]; no additional initialization is performed.
 */
@Suppress("UNUSED") // Used at runtime by ServiceLoader
@AutoService(SLF4JServiceProvider::class) // Autowire service config
class SkrollSlf4jServiceProvider : SLF4JServiceProvider {
    private val mdcAdapter: BasicMDCAdapter by lazy { BasicMDCAdapter() }

    override fun getLoggerFactory(): ILoggerFactory = SkrollSlf4jLoggerFactory
    override fun getMarkerFactory(): IMarkerFactory = SkrollSlf4jMarkerFactory
    override fun getMDCAdapter(): MDCAdapter = mdcAdapter
    override fun getRequestedApiVersion(): String = "2.0.0"
    override fun initialize() {}
}