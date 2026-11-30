package com.masteryi.engine.iching

import com.masteryi.core.model.iching.QuestionCategory

/** 階段 0：依關鍵詞做確定性分類，證據逐條留下，供語言模型引用。 */
object QuestionClassifier {

    fun classify(question: String): Pair<QuestionCategory, List<String>> {
        val text = question.trim()
        if (text.isEmpty()) return QuestionCategory.OTHER to listOf("問題為空，暫以「其他」處理")

        val matches = QuestionCategory.entries.flatMap { category ->
            category.keywords.filter { text.contains(it, ignoreCase = true) }
                .map { keyword -> category to keyword }
        }
        if (matches.isEmpty()) {
            return QuestionCategory.OTHER to listOf("問題「$text」未匹配任何占問關鍵詞，依「其他」處理")
        }

        val grouped = matches.groupBy { it.first }
            .mapValues { (_, pairs) -> pairs.map { it.second }.distinct() }
        val best = grouped.maxWith(
            compareBy<Map.Entry<QuestionCategory, List<String>>> { it.value.size }
                .thenByDescending { it.key.ordinal }
        )
        val evidence = best.value.map { keyword -> "問題含關鍵詞「$keyword」→ ${best.key.label}" }
        return best.key to evidence
    }
}
