package com.masteryi.engine.iching

import com.masteryi.core.model.iching.Trigram

/** 京房納甲表：干支由表驅動；版本差異以註記交給上層標註流派。 */
object NaJiaTable {

    private data class NaJia(val stem: String, val lower: List<String>, val upper: List<String>)

    private val TABLE = mapOf(
        Trigram.QIAN to NaJia("甲", listOf("子", "寅", "辰"), listOf("午", "申", "戌")),
        Trigram.KUN to NaJia("乙", listOf("未", "巳", "卯"), listOf("丑", "亥", "酉")),
        Trigram.ZHEN to NaJia("庚", listOf("子", "寅", "辰"), listOf("午", "申", "戌")),
        Trigram.XUN to NaJia("辛", listOf("丑", "亥", "酉"), listOf("未", "巳", "卯")),
        Trigram.KAN to NaJia("戊", listOf("寅", "子", "戌"), listOf("寅", "子", "戌")),
        Trigram.LI to NaJia("己", listOf("卯", "丑", "亥"), listOf("卯", "丑", "亥")),
        Trigram.GEN to NaJia("丙", listOf("辰", "午", "申"), listOf("辰", "午", "申")),
        Trigram.DUI to NaJia("丁", listOf("巳", "卯", "丑"), listOf("巳", "卯", "丑"))
    )

    val schoolNote = "依京房八宮納甲表；納甲干支版本差異屬流派問題，未在此引擎內調和"

    /** position 1~6：初至三爻取下卦，四至上爻取上卦。 */
    fun naJiaOf(trigram: Trigram, positionInTrigram: Int, isLower: Boolean): String {
        val entry = TABLE.getValue(trigram)
        val branch = if (isLower) entry.lower[positionInTrigram] else entry.upper[positionInTrigram]
        return entry.stem + branch
    }
}
