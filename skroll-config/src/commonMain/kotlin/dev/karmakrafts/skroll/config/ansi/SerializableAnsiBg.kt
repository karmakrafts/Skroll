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

package dev.karmakrafts.skroll.config.ansi

import dev.karmakrafts.skroll.api.ansi.AnsiBg
import kotlinx.serialization.Serializable

/**
 * Serializable names exposed by the `Background` built-in configuration provider.
 *
 * @property value ANSI background sequence represented by this name.
 */
@Serializable
enum class SerializableAnsiBg(val value: AnsiBg) {
    // @formatter:off
    /** Terminal's default background. */
    DEFAULT  (AnsiBg.default),
    /** Standard black background. */
    BLACK    (AnsiBg.black),
    /** Standard red background. */
    RED      (AnsiBg.red),
    /** Standard green background. */
    GREEN    (AnsiBg.green),
    /** Standard yellow background. */
    YELLOW   (AnsiBg.yellow),
    /** Standard blue background. */
    BLUE     (AnsiBg.blue),
    /** Standard purple background. */
    PURPLE   (AnsiBg.purple),
    /** Standard cyan background. */
    CYAN     (AnsiBg.cyan),
    /** Standard white background. */
    WHITE    (AnsiBg.white),
    /** High-intensity black background. */
    HI_BLACK (AnsiBg.hiBlack),
    /** High-intensity red background. */
    HI_RED   (AnsiBg.hiRed),
    /** High-intensity green background. */
    HI_GREEN (AnsiBg.hiGreen),
    /** High-intensity yellow background. */
    HI_YELLOW(AnsiBg.hiYellow),
    /** High-intensity blue background. */
    HI_BLUE  (AnsiBg.hiBlue),
    /** High-intensity purple background. */
    HI_PURPLE(AnsiBg.hiPurple),
    /** High-intensity cyan background. */
    HI_CYAN  (AnsiBg.hiCyan),
    /** High-intensity white background. */
    HI_WHITE (AnsiBg.hiWhite);
    // @formatter:on
}