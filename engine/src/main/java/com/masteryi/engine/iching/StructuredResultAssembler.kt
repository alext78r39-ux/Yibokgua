package com.masteryi.engine.iching

import com.masteryi.core.model.iching.DivinationMode
import com.masteryi.core.model.iching.DivinationResult
import com.masteryi.core.model.iching.EightPalaceGroup
import com.masteryi.core.model.iching.Hexagram
import com.masteryi.core.model.iching.QuestionCategory
import com.masteryi.core.model.iching.ReadingSystem
import com.masteryi.core.model.iching.StructuredDivinationResult
import com.masteryi.core.model.iching.ZhouYiCitation
import com.masteryi.core.model.iching.ZhouYiReading
import java.time.LocalDateTime

/**
 * 唯一的組裝入口：先規則、後 AI。
 * 任何缺少的資料都寫入 missingData 並令 canInterpret=false，模型不得猜測補值。
 */
class StructuredResultAssembler(
    private val findHexagramByBinary: (String) -> Hexagram,
    private val palaces: List<EightPalaceGroup>
) {
    private val installer = LiuYaoInstaller(palaces)
    private val graphBuilder = InteractionGraphBuilder()
    private val patternAnalyzer = SpecialPatternAnalyzer(findHexagramByBinary, palaces)

    fun assemble(
        result: DivinationResult,
        mode: DivinationMode,
        question: String,
        dateTime: LocalDateTime = LocalDateTime.now()
    ): StructuredDivinationResult {
        val readingSystem = resolveReadingSystem(result, mode)
        val (category, categoryEvidence) = QuestionClassifier.classify(question)
        val yongShen = YongShenTable.resolve(category, question)
        val time = GanZhiCalculator.calculate(dateTime)
        val missingData = mutableListOf<String>()

        val chart = if (readingSystem == ReadingSystem.LIU_YAO) {
            try {
                installer.install(result, time, yongShen)
            } catch (_: IllegalStateException) {
                null
            }
        } else null

        if (readingSystem == ReadingSystem.LIU_YAO && chart == null) {
            missingData += "六爻納甲模式缺少可用的八宮裝卦表（卦 id=${result.originalHexagram.id}），已阻止解讀"
        }

        val graph = chart?.let { graphBuilder.build(it, result) }
        val pattern = patternAnalyzer.analyze(result)
        val invalidSummary = graph?.invalidNodes?.mapNotNull { it.node.position }?.sorted() ?: emptyList()
        val zhouYi = if (readingSystem == ReadingSystem.ZHOU_YI_TEXT) buildZhouYiReading(result, missingData) else null
        val evidence = mutableListOf(
            "起卦方式：${result.divinationType}，解讀體系：${readingSystem.label}",
            "本卦：${result.originalHexagram.name}(${result.originalHexagram.binaryCode})，之卦：${result.mutatedHexagram?.name ?: "無"}",
            "動爻：${if (result.movingYaoPositions.isEmpty()) "無" else result.movingYaoPositions.joinToString("、") { "${it}爻" }}",
            "錯卦：${result.originalHexagram.cuoHexagram?.name ?: "資料不足"}；互卦：${result.originalHexagram.huHexagram?.name ?: "資料不足"}；綜卦：${if (result.isSelfReversingZong) "同本卦（自綜）" else result.originalHexagram.zongHexagram?.name ?: "資料不足"}"
        ) + categoryEvidence + time.notes + (chart?.evidences ?: emptyList()) + pattern?.let { listOf("特殊卦型：${it.name}－${it.description}") }.orEmpty() + zhouYi?.let { listOf("周易取斷：${it.basis}；${it.reason}") }.orEmpty()

        return StructuredDivinationResult(
            mode = mode,
            readingSystem = readingSystem,
            result = result,
            question = question,
            category = category,
            categoryEvidence = categoryEvidence,
            yongShen = yongShen,
            time = time,
            chart = chart,
            graph = graph,
            specialPattern = pattern,
            zhouYi = zhouYi,
            missingData = missingData,
            evidenceChain = evidence,
            invalidYaoPositions = invalidSummary
        )
    }

    private fun resolveReadingSystem(result: DivinationResult, mode: DivinationMode): ReadingSystem = when {
        ZhouYiJudgementResolver.isManualOrQuick(result.divinationType) -> ReadingSystem.ZHOU_YI_TEXT
        ZhouYiJudgementResolver.isMeihuaOnly(result.divinationType) -> ReadingSystem.MEI_HUA
        mode == DivinationMode.LIU_YAO -> ReadingSystem.LIU_YAO
        else -> ReadingSystem.MEI_HUA
    }

    private fun buildZhouYiReading(result: DivinationResult, missingData: MutableList<String>): ZhouYiReading? {
        return try {
            val selection = ZhouYiJudgementResolver.resolve(result)
            selection.citations.forEach { if (it.original.isBlank()) missingData += "缺少斷卦依據：${it.label}" }
            ZhouYiReading(
                basis = selection.basis,
                reason = selection.reason,
                citations = selection.citations.map { ZhouYiCitation(it.label, it.original, it.plainMeaning) }
            )
        } catch (e: IllegalStateException) {
            missingData += e.message ?: "卦盤衝突，無法斷定"
            null
        }
    }
}
