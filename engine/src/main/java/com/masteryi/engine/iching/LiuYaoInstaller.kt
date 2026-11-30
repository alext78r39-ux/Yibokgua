package com.masteryi.engine.iching

import com.masteryi.core.model.iching.ChartTime
import com.masteryi.core.model.iching.DivinationResult
import com.masteryi.core.model.iching.EightPalaceGroup
import com.masteryi.core.model.iching.HiddenYao
import com.masteryi.core.model.iching.InstalledYao
import com.masteryi.core.model.iching.LiuQin
import com.masteryi.core.model.iching.LiuShen
import com.masteryi.core.model.iching.LiuYaoChart
import com.masteryi.core.model.iching.WuXing
import com.masteryi.core.model.iching.YongShenSet

/** 階段 2：裝卦。卦宮、世應、納甲、六親、六神、旬空、月破全部表驅動。 */
class LiuYaoInstaller(private val palaces: List<EightPalaceGroup>) {

    fun install(result: DivinationResult, time: ChartTime, yongShen: YongShenSet): LiuYaoChart {
        val hexagram = result.originalHexagram
        val palace = palaces.firstNotNullOfOrNull { group ->
            group.hexagrams.firstOrNull { it.hexagram.id == hexagram.id }?.let { it to group.palaceTrigram.wuXing }
        } ?: error("八宮表缺少卦象 id=${hexagram.id}")

        val stage = palace.first.stage
        val palaceWuXing = palace.second
        val dayStem = time.dayPillar.first().toString()
        val shenStart = when (dayStem) {
            "甲", "乙" -> 0
            "丙", "丁" -> 1
            "戊" -> 2
            "己" -> 3
            "庚", "辛" -> 4
            else -> 5
        }
        val monthElement = GanZhiCalculator.branchWuXing(time.monthBranch)

        val yaos = result.yaos.mapIndexed { index, yao ->
            val position = index + 1
            val isLower = position <= 3
            val trigram = if (isLower) hexagram.lowerTrigram else hexagram.upperTrigram
            val naJia = NaJiaTable.naJiaOf(trigram, index % 3, isLower)
            val branch = naJia.last().toString()
            val element = GanZhiCalculator.branchWuXing(branch)
            InstalledYao(
                position = position,
                yao = yao,
                naJia = naJia,
                wuXing = element,
                liuQin = liuQinOf(palaceWuXing, element),
                liuShen = LiuShen.entries[(shenStart + index) % 6],
                isShi = position == stage.shiPosition,
                isYing = position == stage.yingPosition,
                isVoid = branch in time.xunKong,
                isMonthBreak = monthElement.controls(element)
            )
        }

        val missing = LiuQin.entries.filter { it != LiuQin.SELF && yaos.none { yao -> yao.liuQin == it } }
        val hidden = missing.firstOrNull()?.let { liuQin ->
            val element = elementForLiuQin(palaceWuXing, liuQin)
            HiddenYao(
                liuQin = liuQin,
                wuXing = element,
                flyingPosition = stage.shiPosition,
                emerged = false,
                reason = "六親不全：${liuQin.label}伏藏於${stage.shiPosition}爻；出伏與否由作用圖依飛伏規則判定"
            )
        }
        val withHidden = if (hidden == null) yaos else yaos.map {
            if (it.position == hidden.flyingPosition) it.copy(hidden = hidden) else it
        }

        return LiuYaoChart(
            hexagram = hexagram,
            time = time,
            palaceName = palace.first.palaceTrigram.nameZh,
            palaceStage = stage.label,
            palaceWuXing = palaceWuXing,
            yaos = withHidden,
            yongShen = yongShen,
            evidences = listOf(
                "卦宮：${palace.first.palaceTrigram.nameZh}宮 ${stage.label}（八宮表）",
                "世爻：${stage.shiPosition}爻，應爻：${stage.yingPosition}爻（八宮表）",
                "納甲：${NaJiaTable.schoolNote}",
                "旬空：${time.xunKong.joinToString("、")}（日柱旬空表）",
                "六神起例：日干${dayStem}起${LiuShen.entries[shenStart].label}（甲乙青龍、丙丁朱雀、戊勾陳、己騰蛇、庚辛白虎、壬癸玄武）"
            ) + time.notes
        )
    }

    private fun liuQinOf(palace: WuXing, element: WuXing): LiuQin = when {
        palace == element -> LiuQin.SIBLINGS
        palace.generates(element) -> LiuQin.DESCENDANTS
        element.generates(palace) -> LiuQin.PARENTS
        palace.controls(element) -> LiuQin.WEALTH
        else -> LiuQin.OFFICIALS
    }

    private fun elementForLiuQin(palace: WuXing, liuQin: LiuQin): WuXing = when (liuQin) {
        LiuQin.PARENTS -> WuXing.entries.first { it.generates(palace) }
        LiuQin.SIBLINGS -> palace
        LiuQin.DESCENDANTS -> WuXing.entries.first { palace.generates(it) }
        LiuQin.WEALTH -> WuXing.entries.first { palace.controls(it) }
        LiuQin.OFFICIALS, LiuQin.SELF -> WuXing.entries.first { it.controls(palace) }
    }
}
