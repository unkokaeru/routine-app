package com.routine.daily.data.model

object ConditionEvaluator {

    fun evaluate(condition: String?, tagValues: Map<String, Boolean>): Boolean {
        if (condition.isNullOrBlank()) return true

        val orGroups = condition.split("|").map { it.trim() }
        return orGroups.any { orGroup ->
            val andTerms = orGroup.split("&").map { it.trim() }
            andTerms.all { term -> evaluateTerm(term, tagValues) }
        }
    }

    private fun evaluateTerm(term: String, tagValues: Map<String, Boolean>): Boolean {
        val trimmed = term.trim()
        return if (trimmed.startsWith("!")) {
            val tagId = trimmed.substring(1).trim()
            !(tagValues[tagId] ?: false)
        } else {
            tagValues[trimmed] ?: false
        }
    }
}
