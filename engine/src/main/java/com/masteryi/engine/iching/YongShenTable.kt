package com.masteryi.engine.iching

import com.masteryi.core.model.iching.LiuQin
import com.masteryi.core.model.iching.QuestionCategory
import com.masteryi.core.model.iching.YongShenSet

/** 占問類型 → 用神表：語言模型不得另行發明用神。 */
object YongShenTable {

    fun resolve(category: QuestionCategory, question: String = ""): YongShenSet = when (category) {
        QuestionCategory.WEALTH -> YongShenSet(
            category, LiuQin.WEALTH, LiuQin.DESCENDANTS, LiuQin.SIBLINGS, LiuQin.OFFICIALS,
            "依六爻納甲通例：世為自身，財為用神，子孫為原神，兄弟為忌神"
        )

        QuestionCategory.CAREER -> YongShenSet(
            category, LiuQin.OFFICIALS, LiuQin.PARENTS, LiuQin.DESCENDANTS, LiuQin.WEALTH,
            "依通例：官鬼為職位用神、應爻為職場；朱雀臨父母可作求職文書之象（六神僅輔助）"
        )

        QuestionCategory.MARRIAGE -> {
            val female = question.contains("女占") || question.contains("我是女生") ||
                question.contains("我女友") || question.contains("她")
            val male = question.contains("男占") || question.contains("我是男生") ||
                question.contains("我男友") || question.contains("他")
            when {
                female -> YongShenSet(
                    category, LiuQin.OFFICIALS, LiuQin.WEALTH, LiuQin.DESCENDANTS, LiuQin.SIBLINGS,
                    "依女占例：官鬼為對方；子孫為剋官之忌神"
                )
                male -> YongShenSet(
                    category, LiuQin.WEALTH, LiuQin.DESCENDANTS, LiuQin.SIBLINGS, LiuQin.OFFICIALS,
                    "依男占例：妻財為對方"
                )
                else -> YongShenSet(
                    category, LiuQin.WEALTH, LiuQin.DESCENDANTS, LiuQin.SIBLINGS, LiuQin.OFFICIALS,
                    "存疑：姻緣男女取用不同，問題未指明性別；此處暫依男占，請補充性別後重算"
                )
            }
        }

        QuestionCategory.PREGNANCY -> YongShenSet(
            category, LiuQin.DESCENDANTS, LiuQin.WEALTH, LiuQin.PARENTS, LiuQin.OFFICIALS,
            "依通例：子孫為胎、父母為忌；世爻為孕身，與用神並列"
        )

        QuestionCategory.YEAR -> YongShenSet(
            category, LiuQin.OFFICIALS, LiuQin.PARENTS, LiuQin.SIBLINGS, LiuQin.WEALTH,
            "流年取用流派不一：此處依「官為災非、財為利、兄弟耗財」；世爻為己，不可取代用神"
        )

        QuestionCategory.ILLNESS -> YongShenSet(
            category, LiuQin.OFFICIALS, LiuQin.DESCENDANTS, LiuQin.PARENTS, LiuQin.WEALTH,
            "依通例：官鬼為病、子孫為醫藥；世爻為己身"
        )

        QuestionCategory.HOUSE -> YongShenSet(
            category, LiuQin.PARENTS, LiuQin.WEALTH, LiuQin.DESCENDANTS, LiuQin.OFFICIALS,
            "依通例：父母為宅；爻位取象（初爻地基至六爻屋頂）僅作輔助"
        )

        QuestionCategory.LEGAL -> YongShenSet(
            category, LiuQin.OFFICIALS, LiuQin.PARENTS, LiuQin.DESCENDANTS, LiuQin.WEALTH,
            "依通例：官鬼為法庭、應爻為對方、世爻為我方"
        )

        QuestionCategory.TRAVEL -> YongShenSet(
            category, LiuQin.OFFICIALS, LiuQin.PARENTS, LiuQin.DESCENDANTS, LiuQin.WEALTH,
            "存疑：出行取用各派不同；此處依「官鬼為旅途風險、父母為舟車」"
        )

        QuestionCategory.MISSING_PERSON -> YongShenSet(
            category, LiuQin.DESCENDANTS, LiuQin.PARENTS, LiuQin.OFFICIALS, LiuQin.WEALTH,
            "存疑：行人取用資料不一致；此處依「子孫為行人」，應爻為去處"
        )

        QuestionCategory.STUDY -> YongShenSet(
            category, LiuQin.PARENTS, LiuQin.WEALTH, LiuQin.DESCENDANTS, LiuQin.SIBLINGS,
            "依通例：父母為文書學業"
        )

        QuestionCategory.LOST_PROPERTY -> YongShenSet(
            category, LiuQin.WEALTH, LiuQin.DESCENDANTS, LiuQin.SIBLINGS, LiuQin.OFFICIALS,
            "依通例：妻財為失物；子孫為尋獲之原神"
        )

        QuestionCategory.OTHER -> YongShenSet(
            category, LiuQin.WEALTH, LiuQin.DESCENDANTS, LiuQin.SIBLINGS, LiuQin.OFFICIALS,
            "資料未定義：其他占問暫依求財取用，僅供參考，不得作必然判斷"
        )
    }
}
