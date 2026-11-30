package com.masteryi.engine.iching

import com.masteryi.core.model.iching.ChartTime
import com.masteryi.core.model.iching.LunarDate
import com.masteryi.core.model.iching.WuXing
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * 年月日時干支、月建、日辰、旬空。
 * 全部由表與演算產生；節氣與日柱錨點的限制明確寫入 notes，供上層標註「存疑」。
 */
object GanZhiCalculator {

    private val GAN = arrayOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")
    private val ZHI = arrayOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")

    /** 日柱錨點：2000-01-07 甲子日（流傳常用錨點，精度 limitation 已標註）。 */
    private val DAY_ANCHOR = java.time.LocalDate.of(2000, 1, 7)

    fun calculate(dateTime: LocalDateTime): ChartTime {
        val lunar = LunarDate.of(dateTime.toLocalDate())
        val yearStem = ((lunar.year - 4) % 10 + 10) % 10

        // 五虎遁：正月起寅，月干由年干推；此處以國曆月份近似節氣月建。
        val monthBranch = (dateTime.monthValue + 1) % 12
        val monthStemBase = (yearStem * 2 + 2) % 10
        val monthStem = (monthStemBase + dateTime.monthValue - 1) % 10

        val dayOffset = ChronoUnit.DAYS.between(DAY_ANCHOR, dateTime.toLocalDate()).toInt()
        val dayStem = Math.floorMod(dayOffset, 10)
        val dayBranch = Math.floorMod(dayOffset, 12)

        // 五鼠遁：甲己子時起甲、乙庚起丙、丙辛起戊、丁壬起庚、戊癸起壬。
        val hourBranch = hourBranchNumber(dateTime.hour) - 1
        val hourStem = ((dayStem % 5) * 2 + hourBranch) % 10

        val xunKong = emptyBranchesOfXun(dayStem, dayBranch)

        return ChartTime(
            yearPillar = lunar.ganZhiYear,
            monthPillar = GAN[monthStem] + ZHI[monthBranch],
            dayPillar = GAN[dayStem] + ZHI[dayBranch],
            hourPillar = GAN[hourStem] + ZHI[hourBranch],
            monthBranch = ZHI[monthBranch],
            dayBranch = ZHI[dayBranch],
            xunKong = xunKong,
            notes = listOf(
                "存疑：月建以國曆月份近似（正月寅、二月卯…），未計節氣交接，逢月初月末須以萬年曆校正",
                "存疑：日柱以 2000-01-07 甲子日為錨點推算，實際排盤請以萬年曆校對"
            )
        )
    }

    private fun emptyBranchesOfXun(dayStem: Int, dayBranch: Int): List<String> {
        val index = (0 until 60).first { it % 10 == dayStem && it % 12 == dayBranch }
        val start = index - index % 10
        val used = (0 until 10).map { (start + it) % 12 }.toSet()
        return ZHI.filterIndexed { i, _ -> i !in used }.toList()
    }

    fun branchWuXing(branch: String): WuXing = when (branch) {
        "寅", "卯" -> WuXing.MU
        "巳", "午" -> WuXing.HUO
        "申", "酉" -> WuXing.JIN
        "亥", "子" -> WuXing.SHUI
        else -> WuXing.TU
    }

    fun stemWuXing(stem: String): WuXing = when (stem) {
        "甲", "乙" -> WuXing.MU
        "丙", "丁" -> WuXing.HUO
        "庚", "辛" -> WuXing.JIN
        "壬", "癸" -> WuXing.SHUI
        else -> WuXing.TU
    }

    fun branchClash(a: String, b: String): Boolean =
        (a == "子" && b == "午") || (a == "午" && b == "子") ||
            (a == "丑" && b == "未") || (a == "未" && b == "丑") ||
            (a == "寅" && b == "申") || (a == "申" && b == "寅") ||
            (a == "卯" && b == "酉") || (a == "酉" && b == "卯") ||
            (a == "辰" && b == "戌") || (a == "戌" && b == "辰") ||
            (a == "巳" && b == "亥") || (a == "亥" && b == "巳")

    fun branchCombine(a: String, b: String): Boolean {
        val pairs = listOf("子丑", "寅亥", "卯戌", "辰酉", "巳申", "午未")
        return pairs.any { pair ->
            (pair[0].toString() == a && pair[1].toString() == b) ||
                (pair[0].toString() == b && pair[1].toString() == a)
        }
    }

    fun branchIndex(branch: String): Int = ZHI.indexOf(branch)
}
