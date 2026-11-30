package com.masteryi.engine.iching

import com.masteryi.core.model.iching.DivinationResult
import com.masteryi.core.model.iching.Hexagram

data class JudgementSelection(
    val basis: String,
    val reason: String,
    val citations: List<CitedText>
)

data class CitedText(
    val label: String,
    val original: String,
    val plainMeaning: String
)

object ZhouYiJudgementResolver {

    fun resolve(result: DivinationResult): JudgementSelection {
        val moving = result.movingYaoPositions.sorted()
        val base = result.originalHexagram
        val changed = result.mutatedHexagram
        return when (moving.size) {
            0 -> JudgementSelection(
                basis = "${base.name}本卦卦辭（靜卦）",
                reason = "六爻不變，為靜卦，依規則以本卦卦辭解卦。",
                citations = listOf(citeJudgement(base, "本卦卦辭"))
            )

            1 -> {
                val pos = moving.first()
                JudgementSelection(
                    basis = "${base.name}${yaoLabel(base, pos)}",
                    reason = "一個爻變，依規則以該變爻的爻辭解卦。",
                    citations = listOf(citeYao(base, pos, "本卦變爻"))
                )
            }

            2 -> {
                val upper = moving.last()
                val lower = moving.first()
                JudgementSelection(
                    basis = "${base.name}${yaoLabel(base, lower)}、${yaoLabel(base, upper)}（以上爻為主）",
                    reason = "二個爻變，依規則以這兩個變爻的爻辭解卦，以上爻為主。",
                    citations = listOf(
                        citeYao(base, upper, "本卦變爻・主"),
                        citeYao(base, lower, "本卦變爻・從")
                    )
                )
            }

            3 -> {
                val changedHex = requireChanged(base, changed)
                JudgementSelection(
                    basis = "${base.name}本卦卦辭 + ${changedHex.name}變卦卦辭",
                    reason = "三個爻變，依規則以本卦卦辭結合變卦卦辭作綜合考慮，不另取爻辭。",
                    citations = listOf(
                        citeJudgement(base, "本卦卦辭"),
                        citeJudgement(changedHex, "變卦卦辭")
                    )
                )
            }

            4 -> {
                val changedHex = requireChanged(base, changed)
                val static = staticPositions(moving)
                val lower = static.first()
                val upper = static.last()
                JudgementSelection(
                    basis = "${changedHex.name}變卦${yaoLabel(changedHex, lower)}、${yaoLabel(changedHex, upper)}（以下爻為主，靜爻）",
                    reason = "四個爻變，依規則取本卦未變動的兩個爻位，在變卦中對應爻位的爻辭解卦，以下爻爻辭為主。",
                    citations = listOf(
                        citeYao(changedHex, lower, "變卦靜爻・主"),
                        citeYao(changedHex, upper, "變卦靜爻・從")
                    )
                )
            }

            5 -> {
                val changedHex = requireChanged(base, changed)
                val pos = staticPositions(moving).first()
                JudgementSelection(
                    basis = "${changedHex.name}變卦${yaoLabel(changedHex, pos)}（靜爻）",
                    reason = "五個爻變，依規則取本卦唯一未變動的爻位，在變卦中對應爻位的爻辭解卦。",
                    citations = listOf(citeYao(changedHex, pos, "變卦靜爻"))
                )
            }

            6 -> {
                val changedHex = requireChanged(base, changed)
                if (base.id == 1) {
                    JudgementSelection(
                        basis = "乾卦用九",
                        reason = "六爻皆變，且為乾卦，依規則以用九爻辭解卦。",
                        citations = listOf(citeSpecial(base, 6, "乾卦用九"))
                    )
                } else if (base.id == 2) {
                    JudgementSelection(
                        basis = "坤卦用六",
                        reason = "六爻皆變，且為坤卦，依規則以用六爻辭解卦。",
                        citations = listOf(citeSpecial(base, 6, "坤卦用六"))
                    )
                } else {
                    JudgementSelection(
                        basis = "${changedHex.name}變卦卦辭",
                        reason = "六爻皆變，非乾坤兩卦，依規則以變卦卦辭解卦。",
                        citations = listOf(citeJudgement(changedHex, "變卦卦辭"))
                    )
                }
            }

            else -> JudgementSelection(
                basis = "${base.name}本卦卦辭",
                reason = "動爻數異常，無法依規則定斷。",
                citations = listOf(citeJudgement(base, "本卦卦辭"))
            )
        }
    }

    fun isManualOrQuick(divinationType: String): Boolean =
        divinationType.contains("手動") || divinationType.contains("快速") || divinationType == "搖卦起卦"

    fun isMeihuaOnly(divinationType: String): Boolean =
        divinationType.contains("時間") || divinationType.contains("日期") ||
            divinationType.contains("類象") || divinationType.contains("字占")

    private fun requireChanged(base: Hexagram, changed: Hexagram?): Hexagram =
        changed ?: error("${base.name}有動爻但缺少變卦，卦盤衝突")

    private fun staticPositions(moving: List<Int>): List<Int> =
        (1..6).filter { it !in moving }

    private fun yaoLabel(hexagram: Hexagram, position: Int): String {
        if (position !in 1..6) return "第${position}爻"
        val text = hexagram.lineTexts.getOrNull(position - 1).orEmpty()
        val head = text.substringBefore("，").substringBefore(",").trim()
        return head.ifBlank { "第${position}爻" }
    }

    private fun citeJudgement(hexagram: Hexagram, label: String): CitedText =
        CitedText(
            label = "${hexagram.name}$label",
            original = hexagram.judgement,
            plainMeaning = plainJudgement(hexagram)
        )

    private fun citeYao(hexagram: Hexagram, position: Int, label: String): CitedText {
        val original = hexagram.lineTexts.getOrNull(position - 1).orEmpty().ifBlank { "（無爻辭資料）" }
        return CitedText(
            label = "${hexagram.name}${yaoLabel(hexagram, position)}（$label）",
            original = original,
            plainMeaning = "本義：$original（依爻位與卦象語境理解，宜守正、審時、量勢。）"
        )
    }

    private fun citeSpecial(hexagram: Hexagram, index: Int, label: String): CitedText {
        val original = hexagram.lineTexts.getOrNull(index).orEmpty().ifBlank { "（無用九/用六資料）" }
        return CitedText(label = label, original = original, plainMeaning = "本義：$original")
    }

    private fun plainJudgement(hexagram: Hexagram): String =
        if (hexagram.interpretation.isNotBlank()) hexagram.interpretation
        else "本義：${hexagram.judgement}"
}
