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

package dev.karmakrafts.skroll.api.context

import dev.karmakrafts.skroll.api.context.Context.Element
import dev.karmakrafts.skroll.api.context.Context.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Checks typed context lookup, builder insertion, and right-hand replacement when combining contexts. */
class ContextTest {
    private object TestKey1 : Key<TestElement1>

    private class TestElement1 : Element {
        override val key: Key<*> = TestKey1
    }

    private object TestKey2 : Key<TestElement2>

    private class TestElement2 : Element {
        override val key: Key<*> = TestKey2
    }

    /** Checks that the empty context exposes no metadata mappings. */
    @Test
    fun `EmptyContext elements is empty`() {
        assertTrue(EmptyContext.elements.isEmpty())
    }

    /** Checks that typed lookup in the empty context returns no element. */
    @Test
    fun `EmptyContext get returns null`() {
        assertNull(EmptyContext[TestKey1])
    }

    /** Checks that the empty context returns the right operand by identity. */
    @Test
    fun `EmptyContext plus returns other context`() {
        val element = TestElement1()
        val otherContext = Context {
            this += element
        }
        assertSame(otherContext, EmptyContext + otherContext)
    }

    /** Checks storage and typed retrieval of two differently keyed elements. */
    @Test
    fun `Context builder creates context with elements`() {
        val e1 = TestElement1()
        val e2 = TestElement2()
        val context = Context {
            this += e1
            this += e2
        }

        assertEquals(2, context.elements.size)
        assertEquals(e1, context[TestKey1])
        assertEquals(e2, context[TestKey2])
    }

    /** Checks insertion of an existing context's element through the builder copy operation. */
    @Test
    fun `Context builder valuesFrom copies all elements from other context`() {
        val e1 = TestElement1()
        val otherCtx = Context { this += e1 }
        val context = Context {
            valuesFrom(otherCtx)
        }

        assertEquals(e1, context[TestKey1])
    }

    /** Checks metadata insertion through the builder's map overload. */
    @Test
    fun `Context builder values call with Map adds elements`() {
        val e1 = TestElement1()
        val context = Context {
            values(mapOf(TestKey1 to e1))
        }

        assertEquals(e1, context[TestKey1])
    }

    /** Checks metadata insertion through the builder's iterable overload. */
    @Test
    fun `Context builder values call with Iterable adds elements`() {
        val e1 = TestElement1()
        val context = Context {
            values(listOf(e1))
        }

        assertEquals(e1, context[TestKey1])
    }

    /** Checks map insertion through the context builder's assignment operator. */
    @Test
    fun `Context builder plusAssign with map adds elements`() {
        val e1 = TestElement1()
        val context = Context {
            this += mapOf(TestKey1 to e1)
        }

        assertEquals(e1, context[TestKey1])
    }

    /** Checks iterable insertion through the context builder's assignment operator. */
    @Test
    fun `Context builder plusAssign with iterable adds elements`() {
        val e1 = TestElement1()
        val context = Context {
            this += listOf(e1)
        }

        assertEquals(e1, context[TestKey1])
    }

    /** Checks that a nonempty context returns no element for an unrelated key. */
    @Test
    fun `Context get returns null for missing key`() {
        val context = Context {
            this += TestElement1()
        }
        assertNull(context[TestKey2])
    }

    /** Checks preservation of distinct keys when combining two contexts. */
    @Test
    fun `Context plus merges elements from both contexts`() {
        val e1 = TestElement1()
        val e2 = TestElement2()

        val ctx1 = Context { this += e1 }
        val ctx2 = Context { this += e2 }

        val combined = ctx1 + ctx2

        assertEquals(2, combined.elements.size)
        assertEquals(e1, combined[TestKey1])
        assertEquals(e2, combined[TestKey2])
    }

    /** Checks that a right-hand element replaces a different element under the same key. */
    @Test
    fun `Context plus overwrites elements with same key from right side`() {
        val e1a = TestElement1()
        val e1b = TestElement1()

        val ctx1 = Context { this += e1a }
        val ctx2 = Context { this += e1b }

        val combined = ctx1 + ctx2

        assertEquals(1, combined.elements.size)
        assertEquals(e1b, combined[TestKey1])
    }

    /** Checks that adding empty metadata on the right preserves the existing mappings. */
    @Test
    fun `Context plus with EmptyContext returns equal elements`() {
        val e1 = TestElement1()
        val ctx1 = Context { this += e1 }

        val combined = ctx1 + EmptyContext

        assertEquals(ctx1.elements, combined.elements)
    }

    /** Checks that combining contexts containing the same keyed element leaves a single mapping. */
    @Test
    fun `Context plus with same elements de-duplicates`() {
        val e1 = TestElement1()
        val ctx1 = Context { this += e1 }
        val ctx2 = Context { this += e1 }

        val combined = ctx1 + ctx2

        assertEquals(1, combined.elements.size)
        assertEquals(e1, combined[TestKey1])
    }
}
