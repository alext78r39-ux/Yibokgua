package com.masteryi.engine.iching

import com.masteryi.core.model.iching.ReadingSystem
import com.masteryi.core.model.iching.StructuredDivinationResult

data class InterpretationRequest(
    val systemPrompt: String,
    val userPrompt: String,
    val localText: String
)

interface InterpretationGateway {
    suspend fun interpret(request: InterpretationRequest): String
}

class LocalInterpretationGateway : InterpretationGateway {
    override suspend fun interpret(request: InterpretationRequest): String = request.localText
}

object PromptBuilder {
    fun build(structured: StructuredDivinationResult): InterpretationRequest {
        val local = StructuredNarrator.narrate(structured)
        val system = if (structured.readingSystem == com.masteryi.core.model.iching.ReadingSystem.ZHOU_YI_TEXT) {
            """
            你是《周易》卦爻辭解讀助手。此模式只適用於手動、快速起卦。紀律：
            1. 只能使用開發者已算好的【結構化中繼結果】與已選定的卦辭/爻辭/用九/用六；不得自行排盤、改卦、補卦、重算動爻。
            2. 僅依本卦、變卦的卦辭、爻辭、用九、用六斷卦；不得取納甲、六親、六神、神煞、月建日辰旺衰等六爻裝卦體系，不混入其他占法流派。
            3. 變爻取法必須遵守中繼結果：0 本卦卦辭；1 該變爻爻辭；2 兩變爻以上爻為主；3 本卦卦辭+變卦卦辭綜合，不另取爻辭；4 變卦兩靜爻以下爻為主；5 變卦唯一靜爻；6 乾坤用九/用六，其他變卦卦辭。
            4. 錯卦、互卦、綜卦僅作術語解釋與局面輔助描述，不可另立吉凶斷語，必須明確標示「非斷卦依據」。
            5. 依據不足或卦盤衝突時必須寫「無法斷定」，不得擅自補卦改卦。
            6. 依序寫出五個段落：結論、依據、原文與釋義、結合所問、補充與不確定項。
            """.trimIndent()
        } else {
            """
            你是易經解讀助手。紀律：
            1. 只能使用開發者已算好的【結構化中繼結果】；不得自行排盤、裝卦、起卦或重算干支。
            2. 中繼結果缺少的欄位視為未知，禁止猜測；canInterpret=false 時只能說明缺少資料。
            3. invalidNodes 中的失效爻不得被解讀為吉或凶。
            4. schoolNotes/notes 的衝突要並列標「存疑／流派差異」，不得自行調和。
            5. MEI_HUA 模式以梅花易數體用、卦象、互變為主，不得套用六親世應；LIU_YAO 模式才用納甲用神。
            6. 變爻只依 interactionGraph 標明的方向作用；不得讓變爻回頭生剋旁人或彼此作用。
            7. 依序寫出九個段落：占問、畫面、核心、現況、構成、時空、交互、特殊、結論。
            """.trimIndent()
        }
        val user = """
            占問：${structured.question}
            解讀體系：${structured.modeLabel}
            中繼結果（JSON-like，僅供引用）：
            ${serialize(structured)}
            已算好的完整分析草稿（可潤飾但不得竄改事實）：
            $local
        """.trimIndent()
        return InterpretationRequest(system, user, local)
    }

    private fun serialize(s: StructuredDivinationResult): String = buildString {
        appendLine("canInterpret=${s.canInterpret}")
        appendLine("readingSystem=${s.readingSystem.label}")
        appendLine("missingData=${s.missingData}")
        appendLine("category=${s.category.label} evidence=${s.categoryEvidence}")
        appendLine("yongShen=${s.yongShen}")
        appendLine("hexagram=${s.result.originalHexagram.name} code=${s.result.originalHexagram.binaryCode}")
        appendLine("changed=${s.result.mutatedHexagram?.name} moving=${s.result.movingYaoPositions} selfReversing=${s.result.isSelfReversingZong}")
        appendLine("hu=${s.result.originalHexagram.huHexagram?.name} cuo=${s.result.originalHexagram.cuoHexagram?.name} zong=${s.result.originalHexagram.zongHexagram?.name}")
        s.zhouYi?.let { z ->
            appendLine("zhouYiBasis=${z.basis}")
            appendLine("zhouYiReason=${z.reason}")
            z.citations.forEach { c -> appendLine("zhouYiCitation ${c.label} :: ${c.original} || ${c.plainMeaning}") }
        }
        s.chart?.let {
            appendLine("chart=${it.palaceName} ${it.palaceStage} palaceWuXing=${it.palaceWuXing.label}")
            appendLine("time=${it.time.yearPillar} ${it.time.monthPillar} ${it.time.dayPillar} ${it.time.hourPillar} xunKong=${it.time.xunKong}")
            it.yaos.forEach { y ->
                appendLine("yao ${y.position}: ${y.naJia} ${y.liuQin.label} ${y.liuShen.label} ${y.wuXing.label} shi=${y.isShi} ying=${y.isYing} void=${y.isVoid} monthBreak=${y.isMonthBreak} hidden=${y.hidden?.reason ?: "-"}")
            }
        }
        s.graph?.let { g ->
            g.edges.forEach { appendLine("edge ${it.from} -${it.type.label}-> ${it.to} :: ${it.evidence}") }
            g.invalidNodes.forEach { appendLine("invalid ${it.node} :: ${it.reasons.joinToString("；")}") }
            g.specialStates.forEach { appendLine("special ${it.name} resolved=${it.resolved} :: ${it.description} ${it.evidence}") }
            g.schoolNotes.forEach { note -> appendLine("school ${note.title} options=${note.options} decision=${note.handling}") }
        }
        s.specialPattern?.let { appendLine("pattern ${it.name} :: ${it.description}") }
    }
}
