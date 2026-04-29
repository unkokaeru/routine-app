package com.routine.daily.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConditionEvaluatorTest {

    private val values = mapOf(
        "a" to true,
        "b" to false,
        "c" to true,
        "shampoo_day" to true,
        "cooking_day" to false,
    )

    @Test fun `null condition is true`() {
        assertTrue(ConditionEvaluator.evaluate(null, values))
    }

    @Test fun `blank condition is true`() {
        assertTrue(ConditionEvaluator.evaluate("   ", values))
    }

    @Test fun `single tag resolves`() {
        assertTrue(ConditionEvaluator.evaluate("a", values))
        assertFalse(ConditionEvaluator.evaluate("b", values))
    }

    @Test fun `unknown tag is false`() {
        assertFalse(ConditionEvaluator.evaluate("never_defined", values))
    }

    @Test fun `negation flips value`() {
        assertFalse(ConditionEvaluator.evaluate("!a", values))
        assertTrue(ConditionEvaluator.evaluate("!b", values))
    }

    @Test fun `double negation cancels`() {
        assertTrue(ConditionEvaluator.evaluate("!!a", values))
    }

    @Test fun `and binds tighter than or`() {
        // a & b | c == (a & b) | c == false | true == true
        assertTrue(ConditionEvaluator.evaluate("a & b | c", values))
        // a & (b | c) == true & true == true
        assertTrue(ConditionEvaluator.evaluate("a & (b | c)", values))
        // (a | b) & !c == true & false == false
        assertFalse(ConditionEvaluator.evaluate("(a | b) & !c", values))
    }

    @Test fun `whitespace insensitive`() {
        assertTrue(ConditionEvaluator.evaluate("  a   &   c  ", values))
        assertTrue(ConditionEvaluator.evaluate("a&c", values))
    }

    @Test fun `complex expression`() {
        // !cooking_day & shampoo_day == true & true
        assertTrue(ConditionEvaluator.evaluate("!cooking_day & shampoo_day", values))
        assertFalse(ConditionEvaluator.evaluate("cooking_day & shampoo_day", values))
    }

    @Test fun `parentheses change precedence`() {
        // a | b & b == a | (b & b) == true
        assertTrue(ConditionEvaluator.evaluate("a | b & b", values))
        // (a | b) & b == true & false == false
        assertFalse(ConditionEvaluator.evaluate("(a | b) & b", values))
    }

    @Test fun `malformed expression fails open`() {
        // Trailing operators/garbage: returns true rather than silently hiding the item.
        assertTrue(ConditionEvaluator.evaluate("a &", values))
        assertTrue(ConditionEvaluator.evaluate("(a", values))
        assertTrue(ConditionEvaluator.evaluate("@bad@", values))
    }

    @Test fun `referencedTags collects identifiers`() {
        assertEquals(
            setOf("a", "b", "c"),
            ConditionEvaluator.referencedTags("a & !b | (c & a)"),
        )
    }

    @Test fun `referencedTags empty for null`() {
        assertEquals(emptySet<String>(), ConditionEvaluator.referencedTags(null))
    }
}
