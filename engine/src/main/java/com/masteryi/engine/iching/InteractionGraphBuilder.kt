package com.masteryi.engine.iching

import com.masteryi.core.model.iching.DivinationResult
import com.masteryi.core.model.iching.GraphNode
import com.masteryi.core.model.iching.InteractionEdge
import com.masteryi.core.model.iching.InteractionGraph
import com.masteryi.core.model.iching.InstalledYao
import com.masteryi.core.model.iching.InvalidNode
import com.masteryi.core.model.iching.LiuYaoChart
import com.masteryi.core.model.iching.NodeKind
import com.masteryi.core.model.iching.RelationType
import com.masteryi.core.model.iching.SchoolNote
import com.masteryi.core.model.iching.SpecialState
import com.masteryi.core.model.iching.WuXing

/**
 * 階段 3：有向作用圖。
 * 先標記失效爻（沖空、沖脫），之後所有關係一律跳過失效節點。
 */
class InteractionGraphBuilder {

    fun build(chart: LiuYaoChart, result: DivinationResult): InteractionGraph {
        val edges = mutableListOf<InteractionEdge>()
        val invalidNodes = mutableListOf<InvalidNode>()
        val specialStates = mutableListOf<SpecialState>()
        val dayBranch = chart.time.dayBranch
        val monthBranch = chart.time.monthBranch
        val monthElement = GanZhiCalculator.branchWuXing(monthBranch)
        val dayElement = GanZhiCalculator.branchWuXing(dayBranch)

        fun branchOf(yao: InstalledYao) = yao.naJia.last().toString()

        chart.yaos.forEach { yao ->
            val reasons = mutableListOf<String>()
            if (yao.isVoid && GanZhiCalculator.branchClash(branchOf(yao), dayBranch)) {
                reasons += "旬空之爻逢日沖：沖空，吉凶皆不成"
            }
            if (yao.yao.isMoving && GanZhiCalculator.branchClash(branchOf(yao), dayBranch)) {
                reasons += "動爻逢日沖：沖脫，吉凶皆不成"
            }
            if (reasons.isNotEmpty()) invalidNodes += InvalidNode(GraphNode(NodeKind.YAO, yao.position), reasons)
        }

        val invalidPositions = invalidNodes.mapNotNull { it.node.position }.toSet()
        val invalidChanged = mutableSetOf<Int>()
        result.movingYaoPositions.forEach { position ->
            if (position in invalidPositions) invalidChanged += position
        }

        val active = chart.yaos.filter { it.position !in invalidPositions }
        val moving = active.filter { it.yao.isMoving }

        fun edge(from: GraphNode, to: GraphNode, type: RelationType, evidence: String) {
            edges += InteractionEdge(from, to, type, evidence)
        }

        fun relation(fromElement: WuXing, fromBranch: String, toElement: WuXing, toBranch: String): RelationType? =
            when {
                fromElement.generates(toElement) -> RelationType.SHENG
                fromElement.controls(toElement) -> RelationType.KE
                GanZhiCalculator.branchClash(fromBranch, toBranch) -> RelationType.CHONG
                GanZhiCalculator.branchCombine(fromBranch, toBranch) -> RelationType.HE
                else -> null
            }

        fun shengKe(fromElement: WuXing, toElement: WuXing): RelationType? = when {
            fromElement.generates(toElement) -> RelationType.SHENG
            fromElement.controls(toElement) -> RelationType.KE
            else -> null
        }

        moving.forEach { source ->
            active.filter { it.position != source.position }.forEach { target ->
                relation(source.wuXing, branchOf(source), target.wuXing, branchOf(target))?.let {
                    edge(GraphNode(NodeKind.YAO, source.position), GraphNode(NodeKind.YAO, target.position), it,
                        "動爻${source.position}爻(${source.naJia})對旁爻${target.position}爻(${target.naJia})發動${it.label}")
                }
            }
        }

        active.filter { !it.yao.isMoving }.forEach { source ->
            if (GanZhiCalculator.branchClash(branchOf(source), dayBranch)) {
                active.filter { it.position != source.position }.forEach { target ->
                    shengKe(source.wuXing, target.wuXing)?.let {
                        edge(GraphNode(NodeKind.YAO, source.position), GraphNode(NodeKind.YAO, target.position), it,
                            "日辰${dayBranch}沖${source.position}爻成暗動，暗動只有生剋、無沖合")
                    }
                }
            }
        }

        active.forEach { target ->
            shengKe(monthElement, target.wuXing)?.let {
                edge(GraphNode(NodeKind.MONTH), GraphNode(NodeKind.YAO, target.position), it,
                    "月建${monthBranch}對${target.position}爻${it.label}；爻不得反作用月建")
            }
            relation(dayElement, dayBranch, target.wuXing, branchOf(target))?.let {
                edge(GraphNode(NodeKind.DAY), GraphNode(NodeKind.YAO, target.position), it,
                    "日辰${chart.time.dayPillar}對${target.position}爻${it.label}")
            }
            if (target.isMonthBreak) {
                specialStates += SpecialState("月破", "${target.position}爻逢月破", "月建${monthBranch}剋${target.naJia}", false)
            }
            if (target.isVoid && GanZhiCalculator.branchCombine(branchOf(target), dayBranch)) {
                specialStates += SpecialState("空合", "${target.position}爻六合逢旬空，虛約難成", "旬空＋日合", false)
            }
        }

        val mutated = result.mutatedHexagram
        result.movingYaoPositions.forEach { position ->
            val original = chart.yaos[position - 1]
            val changedNode = GraphNode(NodeKind.CHANGED, position)
            if (position in invalidPositions || position in invalidChanged || mutated == null) {
                if (position in invalidPositions) {
                    invalidNodes += InvalidNode(changedNode, listOf("本爻已失效，本爻與變爻皆不能用"))
                    invalidChanged += position
                }
                return@forEach
            }
            val mutatedTrigram = if (position <= 3) mutated.lowerTrigram else mutated.upperTrigram
            val changedBranch = NaJiaTable.naJiaOf(mutatedTrigram, (position - 1) % 3, position <= 3).last().toString()
            val changedElement = GanZhiCalculator.branchWuXing(changedBranch)
            val originalBranch = branchOf(original)
            val back = relation(changedElement, changedBranch, original.wuXing, originalBranch)

            if (back != null) {
                edge(changedNode, GraphNode(NodeKind.YAO, position), back,
                    "變爻對本動爻形成回頭${back.label}，依嚴格流派只作用本動爻")
                when (back) {
                    RelationType.KE -> {
                        val resolved = dayElement.generates(original.wuXing) ||
                            chart.yaos.any { it.hidden?.wuXing?.generates(original.wuXing) == true } ||
                            dayElement.controls(changedElement)
                        specialStates += SpecialState(
                            "回頭剋", if (resolved) "回頭剋有解（日生動爻／伏藏生動爻／日剋變爻）" else "剋盡無救",
                            "變爻${changedBranch}剋本爻${original.naJia}", resolved
                        )
                    }
                    RelationType.CHONG -> {
                        val resolved = GanZhiCalculator.branchCombine(originalBranch, dayBranch)
                        specialStates += SpecialState("反吟（回頭沖）",
                            if (resolved) "沖中逢合，先敗後成" else "回頭沖無解", "日合動爻方解；日合變爻解力甚微", resolved)
                    }
                    else -> Unit
                }
            } else {
                active.filter { it.position != position }.forEach { target ->
                    shengKe(changedElement, target.wuXing)?.let {
                        edge(changedNode, GraphNode(NodeKind.YAO, target.position), it,
                            "變爻對本爻無回頭作用，方可對旁爻${it.label}；變爻不與變爻互作")
                    }
                }
            }

            advanceRetreat(originalBranch, changedBranch)?.let { (type, label) ->
                specialStates += SpecialState(label, "${originalBranch}化${changedBranch}：$label", "僅論木土金之進退", false)
                edge(changedNode, GraphNode(NodeKind.YAO, position), type, "$label（${originalBranch}→${changedBranch}）")
            }
            if (changedElement == original.wuXing && changedBranch == originalBranch) {
                specialStates += SpecialState("伏吟", "${position}爻化出原爻，進退兩難", "須日合動爻、伏爻來合或旁爻發動來合", false)
            }
        }

        chart.yaos.mapNotNull { it.hidden }.filter { it.emerged }.forEach { hidden ->
            active.forEach { target ->
                if (hidden.wuXing.generates(target.wuXing) || hidden.wuXing.controls(target.wuXing)) {
                    edge(GraphNode(NodeKind.HIDDEN), GraphNode(NodeKind.YAO, target.position),
                        if (hidden.wuXing.generates(target.wuXing)) RelationType.SHENG else RelationType.KE,
                        "出伏之爻不必發動即有生剋力：${hidden.reason}")
                }
            }
        }

        detectSanHe(chart, active, dayBranch, specialStates)
        detectSanXing(active, dayBranch, specialStates)

        val notes = mutableListOf(
            SchoolNaJaNote,
            SchoolNote("變爻回頭作用範圍",
                listOf("嚴格版：有回頭作用則只作用本動爻", "寬鬆版：仍可生剋其他旁爻、不得沖合"),
                "依嚴格版實作；切換流派須另開設定，不得在同一段解讀混用"),
            SchoolNote("五行絕處",
                listOf("只論酉絕於寅、子絕於巳", "其餘受剋或相沖亦論絕"),
                "依前者；其他情況標為受剋或相沖，不論絕"),
            SchoolNote("沖空日條件",
                listOf("通例：任何日沖旬空皆為沖空", "流派：僅戊己日占卦有沖空之爻象"),
                "採通例；五日流派條件保留為中繼資料")
        )
        if (moving.size == 4) {
            notes += SchoolNote("四動二靜",
                listOf("朱熹：以之卦二不變之下爻為主", "《占卜秘解》：以本卦二靜之下爻為主"),
                "存疑，兩說並列，模型不得自行調和")
        }

        return InteractionGraph(edges, invalidNodes, specialStates, notes)
    }

    private val SchoolNaJaNote = SchoolNote("納甲表", listOf("京房八宮納甲"), NaJiaTable.schoolNote)

    private fun advanceRetreat(from: String, to: String): Pair<RelationType, String>? = when {
        from == "寅" && to == "卯" -> RelationType.JIN to "進神"
        from == "丑" && to == "辰" -> RelationType.JIN to "進神"
        from == "未" && to == "戌" -> RelationType.JIN to "進神"
        from == "申" && to == "酉" -> RelationType.JIN to "進神"
        from == "卯" && to == "寅" -> RelationType.TUI to "退神"
        from == "辰" && to == "丑" -> RelationType.TUI to "退神"
        from == "戌" && to == "未" -> RelationType.TUI to "退神"
        from == "酉" && to == "申" -> RelationType.TUI to "退神"
        else -> null
    }

    private fun detectSanHe(
        chart: LiuYaoChart,
        active: List<InstalledYao>,
        dayBranch: String,
        states: MutableList<SpecialState>
    ) {
        val groups = listOf(setOf("申", "子", "辰"), setOf("亥", "卯", "未"), setOf("寅", "午", "戌"), setOf("巳", "酉", "丑"))
        val branches = active.map { it.naJia.last().toString() } + dayBranch
        groups.forEach { group ->
            if (group.all { it in branches }) {
                val hasBackKe = chart.yaos.any { yao ->
                    yao.yao.isMoving && yao.naJia.last().toString() in group &&
                        active.any { it.position != yao.position && it.wuXing.controls(GanZhiCalculator.branchWuXing(yao.naJia.last().toString())) }
                }
                if (hasBackKe) {
                    states += SpecialState("三合不成", "本爻動化之變有回頭剋，三合局不成", "${group.joinToString("")}三合", false)
                } else {
                    states += SpecialState("三合成局", "${group.joinToString("")}三合成局，其勢旺", "三合局僅作勢旺象義，不取代世應用神主判斷", false)
                }
            }
        }
    }

    private fun detectSanXing(active: List<InstalledYao>, dayBranch: String, states: MutableList<SpecialState>) {
        val groups = listOf(setOf("丑", "未", "戌"), setOf("寅", "巳", "申"), setOf("子", "卯"))
        val branches = active.map { it.naJia.last().toString() } + dayBranch
        groups.forEach { group ->
            if (group.all { it in branches }) {
                states += SpecialState("三刑", "${group.joinToString("")}構成三刑", "三刑需符合成立條件；任一爻逢他爻或日合可解，月合解力甚微", false)
            }
        }
    }
}
