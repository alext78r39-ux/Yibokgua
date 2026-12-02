package com.masteryi.yibokgua.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 墨紙系色彩 Tokens。
 *
 * 硃砂紅僅用於「起卦」按鈕與按壓 ripple，其餘一律使用墨色系。
 * 深色模式使用 [YiDarkPalette]；透過 [LocalYiColors] 由 [YibokguaTheme] 提供。
 */
@Immutable
data class YiPalette(
    /** 宣紙底：全局背景 */
    val paper: Color,
    /** 紙色提升：卡片／輸入框底 */
    val paperElevated: Color,
    /** 紙色內縮：次要區塊底 */
    val paperMuted: Color,
    /** 墨黑：主文字、太極陰 */
    val ink: Color,
    /** 次級文字 */
    val inkSecondary: Color,
    /** placeholder、提示 */
    val inkTertiary: Color,
    /** 硃砂紅：唯一強調色（使用紀律見檔頭） */
    val cinnabar: Color,
    /** 硃砂紅 12%：選中底、按壓態 */
    val cinnabarSoft: Color,
    /** 硃砂紅淡底：容器用（不直接大面積使用） */
    val cinnabarContainer: Color,
    /** 髮絲邊框：墨黑 40% */
    val hairline: Color,
    /** 極淡邊框／八卦環軌道：墨黑 15% */
    val hairlineFaint: Color,
    /** 實色框線：Material outline */
    val outline: Color,
    /** 極淡實色框線：Material outlineVariant */
    val outlineVariant: Color,
    /** 太極陽 */
    val yang: Color,
    /** 紙張頂部內高光（PaperCard 實作細節） */
    val paperHighlight: Color
)

val YiLightPalette = YiPalette(
    paper = Color(0xFFFFEDDD),
    paperElevated = Color(0xFFFFEDDD),
    paperMuted = Color(0xFFFFEDDD),
    ink = Color(0xFF030303),
    inkSecondary = Color(0xFF030303),
    inkTertiary = Color(0xFF030303),
    cinnabar = Color(0xFFA63A2E),
    cinnabarSoft = Color(0x1FA63A2E),
    cinnabarContainer = Color(0xFFFFEDDD),
    hairline = Color(0x66030303),
    hairlineFaint = Color(0x26030303),
    outline = Color(0xFF030303),
    outlineVariant = Color(0xFF030303),
    yang = Color(0xFFFFEDDD),
    paperHighlight = Color.Transparent
)

val YiDarkPalette = YiPalette(
    paper = Color(0xFF101010),
    paperElevated = Color(0xFF101010),
    paperMuted = Color(0xFF101010),
    ink = Color(0xFFF0F0F0),
    inkSecondary = Color(0xFFF0F0F0),
    inkTertiary = Color(0xFFF0F0F0),
    cinnabar = Color(0xFFD4685A),
    cinnabarSoft = Color(0x33D4685A),
    cinnabarContainer = Color(0xFF101010),
    hairline = Color(0x66F0F0F0),
    hairlineFaint = Color(0x26F0F0F0),
    outline = Color(0xFFF0F0F0),
    outlineVariant = Color(0xFFF0F0F0),
    yang = Color(0xFF101010),
    paperHighlight = Color.Transparent
)

/** 由 [YibokguaTheme] 依明暗模式提供 */
val LocalYiColors = staticCompositionLocalOf { YiLightPalette }

/** 目前主題的墨紙色票；僅可在 Composable 或 Composable 預設參數中讀取。 */
val YiColors: YiPalette
    @Composable get() = LocalYiColors.current
