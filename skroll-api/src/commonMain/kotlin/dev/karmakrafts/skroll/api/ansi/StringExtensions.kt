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

package dev.karmakrafts.skroll.api.ansi

import dev.karmakrafts.skroll.api.logger.MessageScope

/** Prefixes [sequence] to this string inside a message provider, without adding a trailing reset. */
@Suppress("NOTHING_TO_INLINE")
context(_: MessageScope) inline infix fun String.with(sequence: AnsiSequence): AnsiString = AnsiString("$sequence$this")

/** Wraps this message-scope string with [AnsiSequence.reset] appended after its contents. */
@Suppress("NOTHING_TO_INLINE")
context(_: MessageScope) inline fun String.reset(): AnsiString = AnsiString("$this${AnsiSequence.reset}")