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

import dev.karmakrafts.skroll.api.ansi.AnsiFg
import kotlinx.serialization.Serializable

/**
 * Serializable names exposed by the `Foreground` built-in configuration provider.
 *
 * @property value ANSI foreground sequence represented by this name.
 */
@Serializable
enum class SerializableAnsiFg(val value: AnsiFg) {
    // @formatter:off
    /** Terminal's default foreground. */
    DEFAULT  (AnsiFg.default),
    /** Standard black foreground. */
    BLACK    (AnsiFg.black),
    /** Standard red foreground. */
    RED      (AnsiFg.red),
    /** Standard green foreground. */
    GREEN    (AnsiFg.green),
    /** Standard yellow foreground. */
    YELLOW   (AnsiFg.yellow),
    /** Standard blue foreground. */
    BLUE     (AnsiFg.blue),
    /** Standard purple foreground. */
    PURPLE   (AnsiFg.purple),
    /** Standard cyan foreground. */
    CYAN     (AnsiFg.cyan),
    /** Standard white foreground. */
    WHITE    (AnsiFg.white),
    /** High-intensity black foreground. */
    HI_BLACK (AnsiFg.hiBlack),
    /** High-intensity red foreground. */
    HI_RED   (AnsiFg.hiRed),
    /** High-intensity green foreground. */
    HI_GREEN (AnsiFg.hiGreen),
    /** High-intensity yellow foreground. */
    HI_YELLOW(AnsiFg.hiYellow),
    /** High-intensity blue foreground. */
    HI_BLUE  (AnsiFg.hiBlue),
    /** High-intensity purple foreground. */
    HI_PURPLE(AnsiFg.hiPurple),
    /** High-intensity cyan foreground. */
    HI_CYAN  (AnsiFg.hiCyan),
    /** High-intensity white foreground. */
    HI_WHITE (AnsiFg.hiWhite);
    // @formatter:on
}