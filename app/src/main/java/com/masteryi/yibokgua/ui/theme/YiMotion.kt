package com.masteryi.yibokgua.ui.theme

import androidx.compose.animation.core.CubicBezierEasing

/**
 * 動效 Tokens。
 *
 * standard 用於一般轉場與狀態切換；emphasized 用於太極起卦等重點動畫。
 */
object YiMotion {
    val standard = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val emphasized = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    const val short = 150
    const val medium = 300
    const val long = 450
}
