package com.masteryi.yibokgua.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import com.masteryi.yibokgua.ui.theme.YiColors
import com.masteryi.yibokgua.ui.theme.YiShape
import com.masteryi.yibokgua.ui.theme.YiStroke

/**
 * 扁平紙張卡片：無陰影、細邊框、紙色底，頂部 1dp 內高光模擬紙張厚度。
 *
 * @param selected 選中態：邊框 1dp 硃砂紅、底為硃砂紅 12%。
 * @param onClick 非 null 時可點擊；按壓態底色轉 [YiColors.paper]、邊框轉 [YiColors.cinnabarSoft]。
 */
@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    shape: Shape = YiShape.medium,
    border: BorderStroke? = null,
    background: Color = YiColors.paperElevated,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val interactive = onClick != null && enabled

    val resolvedBackground = when {
        selected -> YiColors.cinnabarSoft
        pressed && interactive -> YiColors.paper
        else -> background
    }
    val resolvedBorder = when {
        selected -> BorderStroke(YiStroke.hairlineWidth, YiColors.cinnabar)
        pressed && interactive -> BorderStroke(YiStroke.hairlineWidth, YiColors.cinnabarSoft)
        else -> border ?: YiStroke.hairline()
    }
    val highlightColor = YiColors.paperHighlight

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            enabled = enabled,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(resolvedBackground)
            .then(resolvedBorder?.let { Modifier.border(it, shape) } ?: Modifier)
            .drawWithContent {
                drawContent()
                drawLine(
                    color = highlightColor,
                    start = Offset(0f, YiStroke.hairlineWidth.toPx() / 2f),
                    end = Offset(size.width, YiStroke.hairlineWidth.toPx() / 2f),
                    strokeWidth = YiStroke.hairlineWidth.toPx()
                )
            }
            .then(clickModifier),
        content = content
    )
}
