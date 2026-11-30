package com.masteryi.engine.iching

import com.masteryi.core.model.iching.ReadingSystem
import com.masteryi.core.model.iching.StructuredDivinationResult

object OutputValidator {
    fun validate(text: String, s: StructuredDivinationResult): List<String> {
        val issues = mutableListOf<String>()
        StructuredNarrator.requiredHeadingsFor(s).forEach { heading ->
            if (!text.contains(heading)) issues += "缺少段落：$heading"
        }
        if (!s.canInterpret && !text.contains("無法斷定") && !text.contains("不得推測")) {
            issues += "canInterpret=false 時必須明確拒絕推測或無法斷定"
        }
        if (s.readingSystem == ReadingSystem.ZHOU_YI_TEXT) {
            val forbidden = listOf("六親", "六神", "世爻", "應爻", "納甲", "月建", "日辰旺衰", "神煞")
            forbidden.forEach { token -> if (text.contains(token)) issues += "周易經文斷卦不得混入六爻裝卦術語：$token" }
            val auxRequested = listOf("錯卦", "互卦", "綜卦").any { s.question.contains(it) }
            if (auxRequested && !text.contains("非斷卦依據")) issues += "錯卦/互卦/綜卦必須標示非斷卦依據"
            s.zhouYi?.citations?.forEach { c ->
                val key = c.original.take(8)
                if (key.isNotBlank() && !text.contains(key)) issues += "未引用斷卦原文：${c.label}"
            }
        } else {
            if (s.invalidYaoPositions.isNotEmpty() && !text.contains("失效")) {
                issues += "輸出未標記失效爻"
            }
            if (s.readingSystem == ReadingSystem.MEI_HUA && (text.contains("用神＝") || text.contains("世爻在第"))) {
                issues += "梅花易數模式不得套用六爻納甲用神/世應"
            }
            if (s.readingSystem == ReadingSystem.LIU_YAO && !text.contains(s.yongShen.yongShen.label)) {
                issues += "六爻模式未提及用神${s.yongShen.yongShen.label}"
            }
            s.graph?.schoolNotes?.forEach { note ->
                if (!text.contains(note.title)) issues += "未標註流派差異：${note.title}"
            }
        }
        if (text.contains("必定") || text.contains("一定發生")) {
            issues += "禁止絕對化預言，應改為象義與條件"
        }
        return issues
    }
}
