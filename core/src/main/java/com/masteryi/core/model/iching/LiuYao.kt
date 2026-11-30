package com.masteryi.core.model.iching

/** 解讀模式：兩套方法不得在無標註的情況下混用。 */
enum class DivinationMode(val label: String, val storeValue: Int) {
    ZHOU_YI("周易卦爻辭", 0),
    LIU_YAO("六爻納甲", 1)
}

/** 占問類別：由規則引擎依關鍵詞判定，語言模型不得自行增減。 */
enum class QuestionCategory(val label: String, val keywords: List<String>) {
    WEALTH("求財", listOf("財", "錢", "生意", "投資", "利潤", "買賣", "收入")),
    CAREER("事業求職", listOf("事業", "工作", "求職", "面試", "升遷", "職場", "老闆")),
    MARRIAGE("姻緣", listOf("姻緣", "感情", "婚姻", "交往", "結婚", "對象", "桃花")),
    PREGNANCY("孕產", listOf("懷孕", "孕產", "胎", "生產", "胎兒")),
    YEAR("流年", listOf("流年", "運勢", "今年", "全年", "歲運")),
    ILLNESS("疾病", listOf("病", "疾病", "健康", "手術", "醫生", "藥")),
    HOUSE("陽宅", listOf("陽宅", "房子", "搬家", "風水", "住宅", "裝修")),
    LEGAL("官非", listOf("官非", "訴訟", "官司", "法律", "法院", "車禍")),
    TRAVEL("出行", listOf("出行", "旅行", "出國", "搬遷", "路程")),
    MISSING_PERSON("行人", listOf("行人", "失蹤", "尋人", "外出未歸")),
    STUDY("學業", listOf("學業", "考試", "讀書", "升學", "證照")),
    LOST_PROPERTY("失物", listOf("失物", "遺失", "找不到", "丟失")),
    OTHER("其他", emptyList())
}

/** 六親：用神、原神、忌神、仇神皆由此表鎖定。 */
enum class LiuQin(val label: String) {
    PARENTS("父母"),
    SIBLINGS("兄弟"),
    DESCENDANTS("子孫"),
    WEALTH("妻財"),
    OFFICIALS("官鬼"),
    SELF("自身")
}

/** 六神：僅作輔助象義，不得覆蓋用神旺衰。 */
enum class LiuShen(val label: String) {
    QING_LONG("青龍"),
    ZHU_QUE("朱雀"),
    GOU_CHEN("勾陳"),
    TENG_SHE("騰蛇"),
    BAI_HU("白虎"),
    XUAN_WU("玄武")
}

data class YongShenSet(
    val category: QuestionCategory,
    val yong: LiuQin,
    val yuan: LiuQin,
    val ji: LiuQin,
    val chou: LiuQin,
    val note: String = ""
) {
    val yongShen: LiuQin get() = yong
    val yuanShen: LiuQin get() = yuan
    val jiShen: LiuQin get() = ji
    val chouShen: LiuQin get() = chou
    val reason: String get() = note
}

/** 占卦時間：月建、日辰、旬空由規則引擎算出，所有柱皆附證據。 */
data class ChartTime(
    val yearPillar: String,
    val monthPillar: String,
    val dayPillar: String,
    val hourPillar: String,
    val monthBranch: String,
    val dayBranch: String,
    val xunKong: List<String>,
    val notes: List<String> = emptyList()
) {
    val summary: String get() = "$yearPillar 年 $monthPillar 月 $dayPillar 日 $hourPillar 時"
}

/** 伏神：五行不全時由首卦補入。 */
data class HiddenYao(
    val liuQin: LiuQin,
    val wuXing: WuXing,
    val flyingPosition: Int,
    val emerged: Boolean,
    val reason: String
)

/** 裝卦後的單爻；isVoid/isMonthBreak 必須先於作用圖計算。 */
data class InstalledYao(
    val position: Int,
    val yao: Yao,
    val naJia: String,
    val wuXing: WuXing,
    val liuQin: LiuQin,
    val liuShen: LiuShen,
    val isShi: Boolean = false,
    val isYing: Boolean = false,
    val isVoid: Boolean = false,
    val isMonthBreak: Boolean = false,
    val hidden: HiddenYao? = null
)

data class LiuYaoChart(
    val hexagram: Hexagram,
    val time: ChartTime,
    val palaceName: String,
    val palaceStage: String,
    val palaceWuXing: WuXing,
    val yaos: List<InstalledYao>,
    val yongShen: YongShenSet,
    val evidences: List<String>
) {
    val shiYao: InstalledYao? get() = yaos.firstOrNull { it.isShi }
    val yingYao: InstalledYao? get() = yaos.firstOrNull { it.isYing }
}

enum class NodeKind(val label: String) {
    YAO("本卦爻"), CHANGED("變爻"), DAY("日辰"), MONTH("月建"), HIDDEN("伏神")
}

data class GraphNode(val kind: NodeKind, val position: Int? = null) {
    val label: String get() = when {
        position == null -> kind.label
        kind == NodeKind.YAO -> "${position}爻"
        kind == NodeKind.CHANGED -> "${position}爻之變"
        else -> "${kind.label}${position}"
    }
}

/** 有向作用：from → to，不得反轉。 */
enum class RelationType(val label: String) {
    SHENG("生"), KE("剋"), CHONG("沖"), HE("合"),
    MU("入墓"), JUE("絕"), FU("伏"), FEI("飛"),
    JIN("進神"), TUI("退神"), FAN_YIN("反吟"), FU_YIN("伏吟")
}

data class InteractionEdge(
    val from: GraphNode,
    val to: GraphNode,
    val type: RelationType,
    val evidence: String
)

/** 失效節點：沖空、沖脫等；一旦失效，不受任何爻生剋合。 */
data class InvalidNode(val node: GraphNode, val reasons: List<String>)

data class SpecialState(
    val name: String,
    val detail: String,
    val evidence: String,
    val resolved: Boolean = false
) {
    val description: String get() = detail
}

/** 流派衝突或資料未定義：必須原樣留給上層顯示，不得由模型調和。 */
data class SchoolNote(val topic: String, val alternatives: List<String>, val handling: String) {
    val title: String get() = topic
    val options: List<String> get() = alternatives
}

data class InteractionGraph(
    val edges: List<InteractionEdge>,
    val invalidNodes: List<InvalidNode>,
    val specialStates: List<SpecialState>,
    val schoolNotes: List<SchoolNote>
) {
    val invalidLabels: Set<String> get() = invalidNodes.map { it.node.label }.toSet()
}

/** 特殊卦型：六爻俱靜、六爻全動、獨發、獨靜；與納甲圖分開呈現。 */
data class SpecialPattern(
    val name: String,
    val detail: String,
    val schoolNote: SchoolNote? = null
) {
    val description: String get() = detail
}

/**
 * 規則引擎的完整中間結果。語言模型只能解讀此物件，不得改寫其中任何欄位。
 */
data class StructuredDivinationResult(
    val result: DivinationResult,
    val mode: DivinationMode,
    val readingSystem: ReadingSystem = ReadingSystem.MEI_HUA,
    val question: String = "",
    val category: QuestionCategory = QuestionCategory.OTHER,
    val categoryEvidence: List<String> = emptyList(),
    val yongShen: YongShenSet = YongShenSet(
        QuestionCategory.OTHER, LiuQin.WEALTH, LiuQin.DESCENDANTS,
        LiuQin.SIBLINGS, LiuQin.OFFICIALS, "尚未分類"
    ),
    val time: ChartTime? = null,
    val chart: LiuYaoChart? = null,
    val graph: InteractionGraph? = null,
    val specialPattern: SpecialPattern? = null,
    val zhouYi: ZhouYiReading? = null,
    val evidenceChain: List<String> = emptyList(),
    val missingData: List<String> = emptyList(),
    val invalidYaoPositions: List<Int> = emptyList()
) {
    val modeLabel: String get() = readingSystem.label
    val pattern: SpecialPattern? get() = specialPattern
    val evidence: List<String> get() = evidenceChain

    /** 六爻納甲模式缺少時間或裝卦表時，禁止進入解讀；周易經文/梅花模式以缺資料清單判斷。 */
    val canInterpret: Boolean
        get() = missingData.isEmpty() && (readingSystem != ReadingSystem.LIU_YAO || (time != null && chart != null && graph != null))

    val movingYaos: List<Int> get() = result.movingYaoPositions

    val zongLabel: String
        get() = if (result.isSelfReversingZong) "綜卦同本卦" else "綜卦"
}

enum class ReadingSystem(val label: String) {
    MEI_HUA("梅花易數"),
    ZHOU_YI_TEXT("周易卦爻辭"),
    LIU_YAO("六爻納甲")
}

data class ZhouYiCitation(
    val label: String,
    val original: String,
    val plainMeaning: String
)

data class ZhouYiReading(
    val basis: String,
    val reason: String,
    val citations: List<ZhouYiCitation>
)
