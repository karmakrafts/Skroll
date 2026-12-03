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

@Serializable
enum class SerializableAnsiBg(val value: AnsiBg) {
    // @formatter:off
    DEFAULT  (AnsiBg.default),
    BLACK    (AnsiBg.black),
    RED      (AnsiBg.red),
    GREEN    (AnsiBg.green),
    YELLOW   (AnsiBg.yellow),
    BLUE     (AnsiBg.blue),
    PURPLE   (AnsiBg.purple),
    CYAN     (AnsiBg.cyan),
    WHITE    (AnsiBg.white),
    HI_BLACK (AnsiBg.hiBlack),
    HI_RED   (AnsiBg.hiRed),
    HI_GREEN (AnsiBg.hiGreen),
    HI_YELLOW(AnsiBg.hiYellow),
    HI_BLUE  (AnsiBg.hiBlue),
    HI_PURPLE(AnsiBg.hiPurple),
    HI_CYAN  (AnsiBg.hiCyan),
    HI_WHITE (AnsiBg.hiWhite);
    // @formatter:on
}