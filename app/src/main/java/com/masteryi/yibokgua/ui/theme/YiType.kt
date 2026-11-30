package com.masteryi.yibokgua.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 字級模組 Tokens。
 *
 * 所有尺寸與行高皆使用 sp，隨系統 fontScale 縮放，避免大字級裁切。
 * 全域統一使用系統字型，避免內嵌子集字型缺字，並確保卦象符號可顯示。
 */
object YiType {
    /** 全域統一字族：系統字型，涵蓋完整中文字與卦象符號 */
    val fontFamily = FontFamily.Default

    /** 「易卜」 */
    val display = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = 4.sp
    )

    /** 區塊標題 */
    val title = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 2.sp
    )

    /** 卦名、彈窗標題 */
    val heading = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 30.sp,
        letterSpacing = 1.sp
    )

    /** 次要標題 */
    val subtitle = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.5.sp
    )

    /** 正文、輸入框 */
    val body = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    )

    /** 農曆日期、提示 */
    val caption = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.5.sp
    )

    /** 極小印鑒風文字 */
    val seal = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 2.sp
    )
}
