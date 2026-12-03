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

@Serializable
enum class SerializableAnsiFg(val value: AnsiFg) {
    // @formatter:off
    DEFAULT  (AnsiFg.default),
    BLACK    (AnsiFg.black),
    RED      (AnsiFg.red),
    GREEN    (AnsiFg.green),
    YELLOW   (AnsiFg.yellow),
    BLUE     (AnsiFg.blue),
    PURPLE   (AnsiFg.purple),
    CYAN     (AnsiFg.cyan),
    WHITE    (AnsiFg.white),
    HI_BLACK (AnsiFg.hiBlack),
    HI_RED   (AnsiFg.hiRed),
    HI_GREEN (AnsiFg.hiGreen),
    HI_YELLOW(AnsiFg.hiYellow),
    HI_BLUE  (AnsiFg.hiBlue),
    HI_PURPLE(AnsiFg.hiPurple),
    HI_CYAN  (AnsiFg.hiCyan),
    HI_WHITE (AnsiFg.hiWhite);
    // @formatter:on
}