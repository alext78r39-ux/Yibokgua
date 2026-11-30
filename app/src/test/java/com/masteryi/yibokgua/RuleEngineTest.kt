package com.masteryi.yibokgua

import com.masteryi.core.model.iching.DivinationMode
import com.masteryi.core.model.iching.EightPalaceBuilder
import com.masteryi.core.model.iching.NodeKind
import com.masteryi.core.model.iching.Yao
import com.masteryi.data.repository.HexagramRepository
import com.masteryi.engine.iching.DivinationEngine
import com.masteryi.engine.iching.GanZhiCalculator
import com.masteryi.engine.iching.OutputValidator
import com.masteryi.engine.iching.PromptBuilder
import com.masteryi.engine.iching.QuestionClassifier
import com.masteryi.engine.iching.StructuredNarrator
import com.masteryi.engine.iching.StructuredResultAssembler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import kotlin.random.Random

class RuleEngineTest {

    private val repository = HexagramRepository()
    private val engine = DivinationEngine(findHexagramByBinary = repository::getHexagramByBinary)
    private val palaces = EightPalaceBuilder.build(repository.getAllHexagrams())
    private val assembler = StructuredResultAssembler(repository::getHexagramByBinary, palaces)

    @Test
    fun movingYaoListAndSelfReversingAreExposed() {
        val result = engine.buildResultFrom6Yaos(
            listOf(
                Yao.OLD_YIN, Yao.YOUNG_YANG, Yao.YOUNG_YIN,
                Yao.YOUNG_YANG, Yao.OLD_YANG, Yao.YOUNG_YIN
            )
        )
        assertEquals(listOf(1, 5), result.movingYaoPositions)
        assertEquals(result.originalHexagram.zongHexagram?.id == result.originalHexagram.id, result.isSelfReversingZong)
    }

    @Test
    fun sevenEightMappingRemainsTraditional() {
        val random = Random(42)
        val samples = List(64) { engine.rollSingleYao(random) }
        assertTrue(samples.contains(Yao.YOUNG_YANG))
        assertTrue(samples.contains(Yao.YOUNG_YIN))
        assertTrue(samples.none { it == Yao.OLD_YIN && it.isMoving.not() })
    }

    @Test
    fun classifierAndYongShenUseEvidence() {
        val (category, evidence) = QuestionClassifier.classify("請問今年事業求職的面試結果")
        assertEquals("事業求職", category.label)
        assertTrue(evidence.any { it.contains("事業") || it.contains("求職") || it.contains("面試") })
    }

    @Test
    fun ganzhiIsDeterministicAndXunKongHasTwoBranches() {
        val first = GanZhiCalculator.calculate(LocalDateTime.of(2026, 11, 22, 14, 30))
        val second = GanZhiCalculator.calculate(LocalDateTime.of(2026, 11, 22, 14, 30))
        assertEquals(first, second)
        assertEquals(2, first.xunKong.size)
        assertTrue(first.notes.any { it.contains("節氣") })
    }

    @Test
    fun graphRespectsDirectionAndInvalidPropagation() {
        val result = engine.buildResultFrom6Yaos(
            listOf(
                Yao.OLD_YANG, Yao.YOUNG_YIN, Yao.YOUNG_YANG,
                Yao.YOUNG_YIN, Yao.YOUNG_YANG, Yao.YOUNG_YIN
            ),
            "六爻納甲測試"
        )
        val s = assembler.assemble(result, DivinationMode.LIU_YAO, "求財", LocalDateTime.of(2026, 11, 22, 14, 30))
        val graph = s.graph!!
        assertTrue(graph.edges.none { it.from.kind == NodeKind.MONTH && it.to.kind == NodeKind.CHANGED })
        assertTrue(graph.edges.none { it.from.kind == NodeKind.CHANGED && it.to.kind == NodeKind.CHANGED })
        assertTrue(graph.edges.none { it.from.kind == NodeKind.DAY && it.to.kind == NodeKind.MONTH })
        val invalid = graph.invalidNodes.mapNotNull { it.node.position }.toSet()
        assertTrue(graph.edges.none { it.to.kind == NodeKind.YAO && it.to.position in invalid })
        assertEquals(s.invalidYaoPositions, invalid.toList().sorted())
    }

    @Test
    fun narratorAndValidatorAgree() {
        val result = engine.buildResultFrom6Yaos(
            listOf(
                Yao.YOUNG_YANG, Yao.OLD_YIN, Yao.YOUNG_YANG,
                Yao.YOUNG_YIN, Yao.YOUNG_YANG, Yao.YOUNG_YIN
            ),
            "六爻納甲測試"
        )
        val s = assembler.assemble(result, DivinationMode.LIU_YAO, "求財", LocalDateTime.of(2026, 11, 22, 14, 30))
        val text = StructuredNarrator.narrate(s)
        assertTrue(OutputValidator.validate(text, s).isEmpty())
        val request = PromptBuilder.build(s)
        assertTrue(request.systemPrompt.contains("不得自行排盤"))
        assertEquals(request.localText, text)
        assertFalse(s.missingData.isNotEmpty())
    }

    @Test
    fun allMovingHasSevenPattern() {
        val result = engine.buildResultFrom6Yaos(List(6) { Yao.OLD_YANG })
        val s = assembler.assemble(result, DivinationMode.ZHOU_YI, "流年", LocalDateTime.of(2026, 11, 22, 14, 30))
        assertEquals("六爻全動", s.specialPattern?.name)
        assertTrue(s.specialPattern!!.description.contains("翻卦"))
    }
}
