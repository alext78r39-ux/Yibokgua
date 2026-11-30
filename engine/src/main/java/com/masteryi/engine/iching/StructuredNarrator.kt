package com.masteryi.engine.iching

import com.masteryi.core.model.iching.ReadingSystem
import com.masteryi.core.model.iching.StructuredDivinationResult

object StructuredNarrator {

    private val defaultHeadings = listOf(
        "一、占問", "二、畫面", "三、核心", "四、現況", "五、構成",
        "六、時空", "七、交互", "八、特殊", "九、結論"
    )
    private val zhouYiHeadings = listOf(
        "一、結論", "二、依據", "三、原文與釋義", "四、結合所問", "五、補充與不確定項"
    )

    val requiredHeadings: List<String> = defaultHeadings

    fun requiredHeadingsFor(s: StructuredDivinationResult): List<String> =
        if (s.readingSystem == ReadingSystem.ZHOU_YI_TEXT) zhouYiHeadings else defaultHeadings

    fun narrate(s: StructuredDivinationResult): String = when (s.readingSystem) {
        ReadingSystem.ZHOU_YI_TEXT -> narrateZhouYi(s)
        else -> narrateDefault(s)
    }

    private fun narrateZhouYi(s: StructuredDivinationResult): String {
        val r = s.result
        val base = r.originalHexagram
        val changed = r.mutatedHexagram
        if (!s.canInterpret) {
            return listOf(
                "${zhouYiHeadings[0]}\n無法斷定。",
                "${zhouYiHeadings[1]}\n依據不足：${s.missingData.joinToString("；").ifBlank { "缺少必要資料" }}。",
                "${zhouYiHeadings[2]}\n（無法安全引用斷卦原文）",
                "${zhouYiHeadings[3]}\n所問：${s.question.ifBlank { "未填寫" }}。因依據不足，不作吉凶結論。",
                "${zhouYiHeadings[4]}\n不得擅自補卦、改卦或混用其他占法流派。"
            ).joinToString("\n\n")
        }
        val zy = s.zhouYi!!
        val citations = zy.citations.joinToString("\n\n") { c ->
            "【${c.label}】\n原文：${c.original}\n釋義：${c.plainMeaning}"
        }
        val auxRequested = listOf("錯卦", "互卦", "綜卦").any { s.question.contains(it) }
        val aux = if (auxRequested) buildString {
            appendLine("錯卦：${base.cuoHexagram?.name ?: "資料不足"}（僅作術語解釋與局面輔助描述，非斷卦依據）")
            appendLine("互卦：${base.huHexagram?.name ?: "資料不足"}（僅作術語解釋與局面輔助描述，非斷卦依據）")
            val zong = if (r.isSelfReversingZong) "同本卦（自綜卦）" else base.zongHexagram?.name ?: "資料不足"
            append("綜卦：$zong（僅作術語解釋與局面輔助描述，非斷卦依據）")
        } else ""
        val moving = r.movingYaoPositions
        val movingLine = if (moving.isEmpty()) "六爻不變，靜卦。" else "動爻：" + moving.joinToString("、") { "${it}爻" } + "。"
        val conclusion = "依${zy.basis}斷卦。${if (moving.isEmpty()) "卦象安靜，宜依本卦卦辭守正觀勢。" else "宜依所取爻辭/卦辭審時處事，吉凶以原文義理為準。"}"
        val asked = if (s.question.isBlank()) "未提供具體所問事項；以下僅就卦辭爻辭義理作一般性說明。"
        else "所問「${s.question}」：應以${zy.basis}為主判斷，觀其義理之宜忌進退，不可脫離原文妄斷。"
        val uncertainty = buildList {
            add("本次斷卦僅依《周易》本卦/變卦之卦辭、爻辭、用九/用六。")
            add("不取六爻裝卦等其他占法流派，亦不混入其他占法體系。")
            if (changed == null && moving.isNotEmpty()) add("卦盤衝突：有動爻但無變卦資料，無法斷定。")
            if (auxRequested) add(aux)
        }.joinToString("\n")
        return listOf(
            "${zhouYiHeadings[0]}\n$conclusion",
            "${zhouYiHeadings[1]}\n本卦：${base.name}（${base.symbol}）。變卦：${changed?.let { "${it.name}（${it.symbol}）" } ?: "無"}。$movingLine\n${zy.reason}\n斷卦依據：${zy.basis}。",
            "${zhouYiHeadings[2]}\n$citations",
            "${zhouYiHeadings[3]}\n$asked",
            "${zhouYiHeadings[4]}\n$uncertainty"
        ).joinToString("\n\n")
    }

    private fun narrateDefault(s: StructuredDivinationResult): String {
        if (!s.canInterpret) {
            return """
                ${defaultHeadings.joinToString("\n") { "$it\n資料不足，停止解讀。" }}
                九、結論
                缺少必要的結構化資料：${s.missingData.joinToString("；")}。依規則引擎紀律，不得推測或猜盤。
            """.trimIndent()
        }

        val r = s.result
        val chart = s.chart
        val graph = s.graph
        val yaoLine = if (r.movingYaoPositions.isEmpty()) "六爻俱靜" else "動爻：" + r.movingYaoPositions.joinToString("、") { "${it}爻" }
        val isLiuYao = s.readingSystem == ReadingSystem.LIU_YAO
        val modeLine = if (isLiuYao) {
            "六爻納甲模式：${s.yongShen.reason}用神＝${s.yongShen.yongShen.label}，忌神＝${s.yongShen.jiShen.label}。"
        } else {
            "梅花易數模式：以本卦、變卦、互卦、體用生克為主，不套用六親世應。"
        }
        val coreLine = if (isLiuYao) s.yongShen.reason else "以本卦卦辭、動爻爻辭與體用關係為主，不引用六親世應與用神。"
        val referenceNote = if (isLiuYao) "" else "以下納甲、作用圖與流派資料僅供對照，梅花易數模式不據以判斷。"
        val invalidLine = if (s.invalidYaoPositions.isEmpty()) "無失效爻。" else
            "失效爻：${s.invalidYaoPositions.joinToString("、")}爻，一律不論吉凶。"
        val jiaCheng = chart?.let {
            it.yaos.joinToString("\n") { y ->
                "${y.position}爻 ${y.naJia} ${y.liuQin.label} ${y.liuShen.label}" +
                    (if (y.isShi) " 世" else if (y.isYing) " 應" else "") +
                    (if (y.isVoid) " 旬空" else "") + (if (y.isMonthBreak) " 月破" else "") +
                    (y.hidden?.let { h -> " 伏${h.liuQin.label}" } ?: "")
            }
        } ?: "未提供納甲裝卦表。"
        val graphLines = graph?.edges?.joinToString("\n") {
            "${it.from} —${it.type.label}→ ${it.to}：${it.evidence}"
        }?.ifEmpty { "作用圖為空。" } ?: "未提供作用圖。"
        val specialLines = graph?.specialStates?.joinToString("\n") {
            "${it.name}：${it.description}（${it.evidence}；${if (it.resolved) "有解" else "尚無解"}）"
        }?.ifEmpty { "無特殊狀態。" } ?: "無特殊狀態。"
        val schoolLines = graph?.schoolNotes?.joinToString("\n") {
            "${it.title}：${it.options.joinToString(" / ")}；處理：${it.handling}"
        }?.ifEmpty { "無流派衝突。" } ?: "無流派衝突。"
        val timeLine = chart?.let {
            "${it.time.yearPillar} 年、${it.time.monthPillar} 月、${it.time.dayPillar} 日、${it.time.hourPillar} 時；旬空 ${it.time.xunKong.joinToString("、")}；${it.palaceName}${it.palaceStage}。"
        } ?: "未提供完整四柱。"
        val yinYang = r.yaos.mapIndexed { i, y -> "${i + 1}:${if (y.isYang) "陽" else "陰"}${if (y.isMoving) "動" else ""}" }
            .joinToString(" ")
        val danger = listOfNotNull(
            if (r.isSelfReversingZong) "自綜卦：之卦hexagramId與本卦相同，勿重複計算。" else null,
            graph?.invalidNodes?.joinToString("；") { "${it.node} ${it.reasons.joinToString("，")}" }
        ).joinToString("\n").ifEmpty { "無危險訊號。" }

        return listOf(
            "${defaultHeadings[0]}\n所占：${s.question.ifBlank { "未填寫" }}。占問類別：${s.category.label}。$modeLine",
            "${defaultHeadings[1]}\n本卦 ${r.originalHexagram.name}（${r.originalHexagram.binaryCode}），之卦 ${r.mutatedHexagram?.name ?: "無"}。$yaoLine。爻象：$yinYang。",
            "${defaultHeadings[2]}\n${s.specialPattern?.let { "${it.name}：${it.description}" } ?: "一般動爻數斷法"}。$coreLine",
            "${defaultHeadings[3]}\n${chart?.let { if (isLiuYao) "${it.palaceName}${it.palaceStage}，世爻在第${it.yaos.firstOrNull { y -> y.isShi }?.position ?: "?"}爻。" else "${it.palaceName}${it.palaceStage}（僅供對照，梅花易數模式不據世應判斷）。" } ?: "體用分析：${r.originalHexagram.name}與之卦層級見卦象。"} $invalidLine",
            "${defaultHeadings[4]}\n$referenceNote\n$jiaCheng",
            "${defaultHeadings[5]}\n$timeLine",
            "${defaultHeadings[6]}\n$graphLines",
            "${defaultHeadings[7]}\n$specialLines\n$danger\n$schoolLines",
            "${defaultHeadings[8]}\n依中繼結果：${if (r.movingYaoPositions.isEmpty()) "安靜觀卦" else "動爻${r.movingYaoPositions.joinToString("、")}為著眼處"}；$coreLine 失效爻、流派衝突與特殊狀態已在上文標明，結論不得超出上述證據。"
        ).joinToString("\n\n")
    }
}
