package com.routine.daily.data.model

/**
 * Evaluates boolean expressions over named tag values.
 *
 * Grammar (precedence high → low):
 *
 *   expr  := or
 *   or    := and ( "|" and )*
 *   and   := unary ( "&" unary )*
 *   unary := "!" unary | atom
 *   atom  := IDENT | "(" expr ")"
 *
 * - `IDENT` is `[A-Za-z0-9_]+` (case-sensitive). Whitespace is ignored.
 * - Unknown identifiers evaluate to `false`.
 * - A null/blank condition evaluates to `true` (item is unconditionally visible).
 * - Malformed conditions evaluate to `true` (fail-open) so a typo never silently hides an item.
 */
object ConditionEvaluator {

    fun evaluate(condition: String?, tagValues: Map<String, Boolean>): Boolean {
        if (condition.isNullOrBlank()) return true
        return runCatching { Parser(condition).parseExpression(tagValues) }.getOrElse { true }
    }

    /** Parses [condition] without evaluating, returning the set of referenced tag identifiers. */
    fun referencedTags(condition: String?): Set<String> {
        if (condition.isNullOrBlank()) return emptySet()
        return runCatching {
            val refs = mutableSetOf<String>()
            Parser(condition).collectReferences(refs)
            refs
        }.getOrElse { emptySet() }
    }

    private class Parser(input: String) {
        private val tokens = tokenize(input)
        private var pos = 0

        fun parseExpression(values: Map<String, Boolean>): Boolean {
            val result = parseOr(values)
            require(pos == tokens.size) { "trailing tokens" }
            return result
        }

        fun collectReferences(into: MutableSet<String>) {
            for (token in tokens) {
                if (token is Token.Ident) into.add(token.name)
            }
        }

        private fun parseOr(values: Map<String, Boolean>): Boolean {
            var left = parseAnd(values)
            while (peek() is Token.Or) {
                pos++
                val right = parseAnd(values)
                left = left || right
            }
            return left
        }

        private fun parseAnd(values: Map<String, Boolean>): Boolean {
            var left = parseUnary(values)
            while (peek() is Token.And) {
                pos++
                val right = parseUnary(values)
                left = left && right
            }
            return left
        }

        private fun parseUnary(values: Map<String, Boolean>): Boolean {
            return if (peek() is Token.Not) {
                pos++
                !parseUnary(values)
            } else {
                parseAtom(values)
            }
        }

        private fun parseAtom(values: Map<String, Boolean>): Boolean {
            return when (val token = peek()) {
                is Token.LParen -> {
                    pos++
                    val inner = parseOr(values)
                    require(peek() is Token.RParen) { "missing )" }
                    pos++
                    inner
                }
                is Token.Ident -> {
                    pos++
                    values[token.name] ?: false
                }
                else -> error("unexpected token at position $pos")
            }
        }

        private fun peek(): Token? = tokens.getOrNull(pos)
    }

    private sealed interface Token {
        data class Ident(val name: String) : Token
        data object And : Token
        data object Or : Token
        data object Not : Token
        data object LParen : Token
        data object RParen : Token
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            when (val c = input[i]) {
                ' ', '\t', '\n', '\r' -> i++
                '&' -> { tokens += Token.And; i++ }
                '|' -> { tokens += Token.Or; i++ }
                '!' -> { tokens += Token.Not; i++ }
                '(' -> { tokens += Token.LParen; i++ }
                ')' -> { tokens += Token.RParen; i++ }
                else -> {
                    require(c.isLetterOrDigit() || c == '_') { "unexpected character '$c'" }
                    val start = i
                    while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) {
                        i++
                    }
                    tokens += Token.Ident(input.substring(start, i))
                }
            }
        }
        return tokens
    }
}
