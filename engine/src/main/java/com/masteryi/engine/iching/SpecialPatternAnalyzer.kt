package com.masteryi.engine.iching

import com.masteryi.core.model.iching.DivinationResult
import com.masteryi.core.model.iching.EightPalaceGroup
import com.masteryi.core.model.iching.Hexagram
import com.masteryi.core.model.iching.SchoolNote
import com.masteryi.core.model.iching.SpecialPattern

/** 階段 5：特殊卦型。與六爻納甲圖分開，不覆蓋一般動爻數斷法。 */
class SpecialPatternAnalyzer(
    private val findHexagramByBinary: (String) -> Hexagram,
    private val palaces: List<EightPalaceGroup>
) {

    fun analyze(result: DivinationResult): SpecialPattern? = when (result.movingYaoPositions.size) {
        0 -> allStatic(result)
        6 -> allMoving(result)
        1 -> SpecialPattern("獨發", "一動五靜：看${result.movingYaoPositions.first()}爻爻辭，兼看本卦與之卦")
        2 -> SpecialPattern("二動四靜", "兼看本卦與之卦變爻，以之卦在上之變爻為主")
        3 -> SpecialPattern("三動三靜", "本卦為貞、之卦為悔，兼看卦辭")
        5 -> SpecialPattern("獨靜", "五動一靜：以之卦唯一靜爻為主")
        4 -> SpecialPattern(
            "四動二靜",
            "資料說法不同，須標註流派差異，不得假裝無衝突",
            SchoolNote(
                "四動二靜",
                listOf("朱熹：以之卦二不變之下爻為主", "《占卜秘解》：以本卦二靜之下爻為主"),
                "存疑，兩說並列"
            )
        )
        else -> null
    }

    private fun allStatic(result: DivinationResult): SpecialPattern {
        val code = result.originalHexagram.binaryCode
        val middle = findHexagramByBinary(flip(code, 0, 1, 2, 3, 4, 5))
        val swapped = code.substring(3) + code.substring(0, 3)
        val end = findHexagramByBinary(swapped)
        val ending = when (stageOf(middle.id)) {
            "遊魂" -> "中卦為遊魂，歸結於始卦應爻"
            "歸魂" -> "中卦為歸魂，歸結於始卦世爻"
            else -> "中末卦無遊魂歸魂標記，依卦象本身解讀"
        }
        return SpecialPattern(
            "六爻俱靜",
            "以不動為正，動則失利。始卦=${result.originalHexagram.name}；中卦（陰陽全變，近錯卦）=${middle.name}；末卦（上下卦互換，非綜卦）=${end.name}。$ending",
            SchoolNote(
                "中末卦命名",
                listOf("中卦＝六爻陰陽互變", "末卦＝內外卦上下互換"),
                "兩者與互卦、綜卦、錯卦分開命名，避免模型混淆"
            )
        )
    }

    private fun allMoving(result: DivinationResult): SpecialPattern {
        val code = result.originalHexagram.binaryCode
        val names = listOf("互卦", "動卦", "演卦", "伸卦", "完卦")
        val derived = (1..5).mapIndexed { index, count ->
            "${names[index]}=${findHexagramByBinary(flip(code, *(0 until count).toList().toIntArray())).name}"
        }.toMutableList()
        val flipped = flip(code, 0, 1, 2, 3, 4, 5)
        val fan = findHexagramByBinary(flipped.substring(3) + flipped.substring(0, 3))
        derived += "翻卦=${fan.name}"
        return SpecialPattern(
            "六爻全動",
            "本卦=${result.originalHexagram.name}；" + derived.joinToString("、") + "。七卦合參論結局。",
            SchoolNote(
                "六爻全動七卦合參",
                listOf("特殊流派：本、互、動、演、伸、完、翻七卦合參", "一般流派：六爻盡發以之卦為主"),
                "此為可選模式，不覆蓋一般動爻數斷法"
            )
        )
    }

    private fun flip(code: String, vararg positions: Int): String {
        val chars = code.toCharArray()
        positions.forEach { chars[it] = if (chars[it] == '1') '0' else '1' }
        return chars.concatToString()
    }

    private fun stageOf(hexagramId: Int): String? = palaces.firstNotNullOfOrNull { group ->
        group.hexagrams.firstOrNull { it.hexagram.id == hexagramId }?.stage?.label
    }
}
