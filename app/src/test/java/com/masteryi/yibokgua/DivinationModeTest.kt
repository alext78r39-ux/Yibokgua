package com.masteryi.yibokgua

import com.masteryi.core.model.iching.DivinationMode
import com.masteryi.core.model.iching.ReadingSystem
import com.masteryi.core.model.iching.Yao
import com.masteryi.data.repository.HexagramRepository
import com.masteryi.engine.iching.DivinationEngine
import com.masteryi.engine.iching.OutputValidator
import com.masteryi.engine.iching.PromptBuilder
import com.masteryi.engine.iching.StructuredNarrator
import com.masteryi.engine.iching.StructuredResultAssembler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class DivinationModeTest {

    private val repository = HexagramRepository()
    private val engine = DivinationEngine(findHexagramByBinary = repository::getHexagramByBinary)
    private val assembler = StructuredResultAssembler(repository::getHexagramByBinary, emptyList())
    private val dateTime = LocalDateTime.of(2026, 11, 22, 14, 30)

    private fun manualResult(yaos: List<Yao>) = engine.buildResultFrom6Yaos(yaos, "手動搖卦")
    private fun quickResult(yaos: List<Yao>) = engine.buildResultFrom6Yaos(yaos, "快速起卦")

    @Test
    fun manualAndQuickUseZhouYiTextOnly() {
        val result = manualResult(listOf(Yao.YOUNG_YANG, Yao.OLD_YIN, Yao.YOUNG_YANG, Yao.YOUNG_YIN, Yao.YOUNG_YANG, Yao.YOUNG_YIN))
        val s = assembler.assemble(result, DivinationMode.LIU_YAO, "求財", dateTime)
        val text = StructuredNarrator.narrate(s)
        assertEquals(ReadingSystem.ZHOU_YI_TEXT, s.readingSystem)
        assertTrue(text.contains("一、結論"))
        assertFalse(text.contains("非斷卦依據"))
        assertFalse(text.contains("六親"))
        assertFalse(text.contains("納甲"))
        assertTrue(OutputValidator.validate(text, s).isEmpty())
    }

    @Test
    fun auxiliaryHexagramsOnlyWhenRequested() {
        val result = manualResult(listOf(Yao.YOUNG_YANG, Yao.OLD_YIN, Yao.YOUNG_YANG, Yao.YOUNG_YIN, Yao.YOUNG_YANG, Yao.YOUNG_YIN))
        val s = assembler.assemble(result, DivinationMode.ZHOU_YI, "請列出錯卦互卦綜卦", dateTime)
        val text = StructuredNarrator.narrate(s)
        assertTrue(text.contains("非斷卦依據"))
        assertTrue(OutputValidator.validate(text, s).isEmpty())
    }

    @Test
    fun dateCategoryZiUseMeihua() {
        val time = engine.calculateTimeDivination(2026, 11, 25, 14, 30)
        val char = engine.calculateCharacterDivination("測試", kotlin.random.Random(1))
        val ts = assembler.assemble(time, DivinationMode.LIU_YAO, "出行", dateTime)
        val cs = assembler.assemble(char, DivinationMode.LIU_YAO, "測試", dateTime)
        assertEquals(ReadingSystem.MEI_HUA, ts.readingSystem)
        assertEquals(ReadingSystem.MEI_HUA, cs.readingSystem)
        val t = StructuredNarrator.narrate(ts)
        assertFalse(t.contains("一、結論\n無法斷定") && ts.canInterpret)
        assertTrue(t.contains("梅花易數模式"))
    }

    @Test
    fun zhouYiMovingYaoRules() {
        val base = quickResult(List(6) { Yao.YOUNG_YANG })
        val s0 = assembler.assemble(base, DivinationMode.ZHOU_YI, "問事", dateTime)
        assertTrue(s0.zhouYi!!.basis.contains("本卦卦辭"))

        val s1 = assembler.assemble(quickResult(listOf(Yao.OLD_YANG, Yao.YOUNG_YANG, Yao.YOUNG_YANG, Yao.YOUNG_YANG, Yao.YOUNG_YANG, Yao.YOUNG_YANG)), DivinationMode.ZHOU_YI, "問事", dateTime)
        assertTrue(s1.zhouYi!!.reason.contains("一個爻變"))

        val s3 = assembler.assemble(quickResult(listOf(Yao.OLD_YANG, Yao.OLD_YANG, Yao.OLD_YANG, Yao.YOUNG_YANG, Yao.YOUNG_YANG, Yao.YOUNG_YANG)), DivinationMode.ZHOU_YI, "問事", dateTime)
        assertTrue(s3.zhouYi!!.basis.contains("變卦卦辭"))
        assertTrue(s3.zhouYi!!.reason.contains("不另取爻辭"))

        val s6qian = assembler.assemble(quickResult(List(6) { Yao.OLD_YANG }), DivinationMode.ZHOU_YI, "問事", dateTime)
        assertTrue(s6qian.zhouYi!!.basis.contains("用九"))

        val s6kun = assembler.assemble(quickResult(List(6) { Yao.OLD_YIN }), DivinationMode.ZHOU_YI, "問事", dateTime)
        assertTrue(s6kun.zhouYi!!.basis.contains("用六"))
    }

    @Test
    fun fourAndFiveMovingUseChangedHexagramStaticYao() {
        val s4 = assembler.assemble(quickResult(listOf(Yao.OLD_YANG, Yao.OLD_YANG, Yao.OLD_YANG, Yao.OLD_YANG, Yao.YOUNG_YANG, Yao.YOUNG_YIN)), DivinationMode.ZHOU_YI, "問事", dateTime)
        assertTrue(s4.zhouYi!!.reason.contains("變卦中對應爻位"))
        assertTrue(s4.zhouYi!!.reason.contains("以下爻爻辭為主"))
        val s5 = assembler.assemble(quickResult(listOf(Yao.OLD_YANG, Yao.OLD_YANG, Yao.OLD_YANG, Yao.OLD_YANG, Yao.OLD_YANG, Yao.YOUNG_YIN)), DivinationMode.ZHOU_YI, "問事", dateTime)
        assertTrue(s5.zhouYi!!.reason.contains("唯一未變動的爻位"))
        assertTrue(s5.zhouYi!!.citations.size == 1)
    }

    @Test
    fun promptLocksZhouYiRules() {
        val result = manualResult(listOf(Yao.YOUNG_YANG, Yao.OLD_YIN, Yao.YOUNG_YANG, Yao.YOUNG_YIN, Yao.YOUNG_YANG, Yao.YOUNG_YIN))
        val s = assembler.assemble(result, DivinationMode.ZHOU_YI, "問事", dateTime)
        val request = PromptBuilder.build(s)
        assertTrue(request.systemPrompt.contains("只適用於手動、快速起卦"))
        assertTrue(request.systemPrompt.contains("不得取納甲、六親、六神"))
        assertTrue(request.systemPrompt.contains("非斷卦依據"))
    }
}
