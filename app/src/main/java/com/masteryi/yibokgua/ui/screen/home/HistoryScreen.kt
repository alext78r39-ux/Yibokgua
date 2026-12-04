package com.masteryi.yibokgua.ui.screen.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.masteryi.core.model.iching.DivinationResult
import com.masteryi.core.model.iching.Hexagram
import com.masteryi.yibokgua.ui.components.AdaptiveScreen
import com.masteryi.yibokgua.ui.components.ZenCard
import com.masteryi.yibokgua.ui.export.shareDetailCardAsImage
import com.masteryi.yibokgua.viewmodel.DivinationViewModel
import java.text.SimpleDateFormat
import java.util.*
import com.masteryi.yibokgua.ui.theme.YiType

private val MOVING_YAO_NAMES = listOf("初爻", "二爻", "三爻", "四爻", "五爻", "上爻")

@Composable
fun HistoryScreen(
    viewModel: DivinationViewModel,
    onNavigateToDetail: (Int) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val results = uiState.historyList
    val context = LocalContext.current

    AdaptiveScreen {
        if (results.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("尚無起卦記錄", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(results, key = { it.timestamp }) { result ->
                    val analysis = remember(result) { viewModel.analyzeResult(result) }
                    val timeStr = remember(result.timestamp) {
                        SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
                            .format(Date(result.timestamp))
                    }
                    HistoryCard(
                        result = result,
                        timeStr = timeStr,
                        onNavigateToDetail = onNavigateToDetail,
                        onShare = { shareDetailCardAsImage(context, result, analysis) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(
    result: DivinationResult,
    timeStr: String,
    onNavigateToDetail: (Int) -> Unit,
    onShare: () -> Unit
) {
    ZenCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    result.divinationType,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    timeStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            result.question.takeIf { it.isNotBlank() }?.let { question ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "所占之事：$question",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            result.divinationText.takeIf { it.isNotBlank() }?.let { text ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "占字：$text",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HistoryHexagramBlock(
                    label = "本卦",
                    hexagram = result.originalHexagram,
                    onClick = { onNavigateToDetail(result.originalHexagram.id) },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "→",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HistoryHexagramBlock(
                    label = "變卦",
                    hexagram = result.mutatedHexagram,
                    onClick = result.mutatedHexagram?.let { mutated ->
                        { onNavigateToDetail(mutated.id) }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "動爻：${movingYaoText(result)}",
                style = YiType.body,
                fontWeight = if (result.movingYaoPositions.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                color = if (result.movingYaoPositions.isEmpty()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onShare) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("導出詳情卡片")
                }
            }
        }
    }
}

@Composable
private fun HistoryHexagramBlock(
    label: String,
    hexagram: Hexagram?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val clickModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }

    Column(
        modifier = clickModifier.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            hexagram?.symbol ?: "—",
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = YiType.fontFamily
        )
        Text(
            hexagram?.name ?: "無變卦",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        if (hexagram != null) {
            Text(
                "${hexagram.upperTrigram.symbol} ${hexagram.lowerTrigram.symbol}・第 ${hexagram.id} 卦",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun movingYaoText(result: DivinationResult): String =
    result.movingYaoPositions
        .takeIf { it.isNotEmpty() }
        ?.joinToString("、") { position ->
            MOVING_YAO_NAMES.getOrElse(position - 1) { "第${position}爻" }
        }
        ?: "六爻俱靜"
