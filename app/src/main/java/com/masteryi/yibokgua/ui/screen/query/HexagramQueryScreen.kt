package com.masteryi.yibokgua.ui.screen.query

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.app.Application
import com.masteryi.core.model.iching.Hexagram
import com.masteryi.core.model.iching.Trigram
import com.masteryi.core.model.iching.TrigramInfo
import com.masteryi.yibokgua.ui.components.AdaptiveScreen
import com.masteryi.yibokgua.ui.components.TrigramInfoDialog
import com.masteryi.yibokgua.ui.components.TrigramPairSection
import com.masteryi.yibokgua.ui.components.ZenCard
import com.masteryi.yibokgua.ui.components.zenThinBorder
import com.masteryi.yibokgua.ui.theme.YiType
import com.masteryi.yibokgua.ui.theme.YibokguaTheme
import com.masteryi.yibokgua.viewmodel.DivinationViewModel

/** 全局統一細框線樣式（隨主題與設定自適應） */
private val ThinBorder: BorderStroke
    @Composable get() = zenThinBorder()

@Composable
fun HexagramQueryScreen(
    viewModel: DivinationViewModel,
    autoOpenId: Int? = null,
    onAutoOpenConsumed: () -> Unit = {}
) {
    val hexagrams = remember { viewModel.getAll64Hexagrams() }
    var searchQuery by remember { mutableStateOf("") }
    var selectedHexagram by remember { mutableStateOf<Hexagram?>(null) }

    val filteredList = hexagrams.filter {
        it.name.contains(searchQuery) || it.id.toString() == searchQuery
    }

    // 從起卦結果「查看 64 卦詳情」自動開啟對應卦象
    LaunchedEffect(autoOpenId) {
        if (autoOpenId != null) {
            selectedHexagram = viewModel.getHexagramById(autoOpenId) ?: hexagrams.firstOrNull()
            onAutoOpenConsumed()
        }
    }

    MaterialTheme {
        AdaptiveScreen {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("搜尋 64 卦 (例如：乾、坤、1)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 全局自適應：以 360dp 為基準自動分欄（窄螢幕單欄、平板雙欄）
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                items(filteredList) { hexagram ->
                    ZenCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RectangleShape,
                        onClick = { selectedHexagram = hexagram }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = hexagram.symbol,
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = YiType.fontFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "${hexagram.name} ${HexagramDetailFormatter.metaLine(hexagram)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = YiType.fontFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

        selectedHexagram?.let { hexagram ->
            HexagramDetailDialog(
                hexagram = hexagram,
                getTrigramInfo = viewModel::getTrigramInfo,
                onDismiss = { selectedHexagram = null },
                onHexagramClick = { selectedHexagram = it }
            )
        }
    }
}

/** 卦象詳情彈窗：依卦象、卦辭、象、彖、逐爻爻辭與象、注解、關聯卦、八卦資料排序 */
@Composable
fun HexagramDetailDialog(
    hexagram: Hexagram,
    getTrigramInfo: (Trigram) -> TrigramInfo,
    onDismiss: () -> Unit,
    onHexagramClick: (Hexagram) -> Unit = {}
) {
    var dialogInfo by remember { mutableStateOf<TrigramInfo?>(null) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                // 全局自適應：大螢幕限制對話窗最大寬度，避免內容過度拉寬
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.92f),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = ThinBorder
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                // 可捲動內容區：完整顯示所有區塊
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = hexagram.symbol,
                                fontSize = 96.sp,
                                fontFamily = YiType.fontFamily
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = HexagramDetailFormatter.nameLine(hexagram),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = HexagramDetailFormatter.upperTrigramLine(hexagram),
                                fontSize = 20.sp,
                                fontFamily = YiType.fontFamily
                            )
                            Text(
                                text = HexagramDetailFormatter.lowerTrigramLine(hexagram),
                                fontSize = 20.sp,
                                fontFamily = YiType.fontFamily
                            )
                            Text(
                                text = hexagram.wuXingRelation,
                                fontSize = 18.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(HexagramDetailFormatter.judgement(hexagram.judgement))
                    Spacer(modifier = Modifier.height(16.dp))

                    Text("象：${HexagramDetailFormatter.imageText(hexagram.imageText)}")
                    Spacer(modifier = Modifier.height(16.dp))

                    Text("彖：${HexagramDetailFormatter.tuanZhuan(hexagram.tuanZhuan)}")
                    Spacer(modifier = Modifier.height(16.dp))

                    val xiaoBodies = HexagramDetailFormatter.xiaoXiangBodies(hexagram.yaoXiangZhuan)
                    HexagramDetailFormatter.lineTexts(hexagram.lineTexts).forEachIndexed { index, line ->
                        Text(line)
                        xiaoBodies.getOrNull(index)?.let { body ->
                            Text("象：$body")
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Spacer(modifier = Modifier.height(4.dp))

                    HexagramDetailFormatter.commentaryParagraphs(hexagram).forEach { paragraph ->
                        Text(paragraph)
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    HexagramDetailFormatter.relatedHexagrams(hexagram).forEach { (label, related) ->
                        Text(
                            text = "$label ${related.symbol} ${related.name}",
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                                .clickable {
                                    onDismiss()
                                    onHexagramClick(related)
                                }
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    if (hexagram.bianHexagrams.isNotEmpty()) {
                        Text("六爻變卦")
                        HexagramDetailFormatter.bianLines(hexagram.bianHexagrams).forEach { (label, changed) ->
                            Text(
                                text = "$label ${changed.name}",
                                modifier = Modifier
                                    .padding(vertical = 2.dp)
                                    .clickable {
                                        onDismiss()
                                        onHexagramClick(changed)
                                    }
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Text("（上下卦・八卦資料）")
                    Spacer(modifier = Modifier.height(6.dp))
                    TrigramPairSection(
                        title = "",
                        lower = getTrigramInfo(hexagram.lowerTrigram),
                        upper = getTrigramInfo(hexagram.upperTrigram),
                        showTitle = false,
                        onTrigramClick = { dialogInfo = it }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 固定底部的關閉按鈕
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("關閉") }
                }
            }
        }
    }

    // 單卦詳情彈窗（點擊上下卦小卡時顯示）
    dialogInfo?.let { info ->
        TrigramInfoDialog(info = info, onDismiss = { dialogInfo = null })
    }
}

object HexagramDetailFormatter {
    private val yaoLabelPattern = "(?:初[九六]|九[二三四五]|六[二三四五]|上[九六]|用[九六])"
    private val judgementPrefix = Regex("^[^：:。]{1,4}[：:]")
    private val lineDelimiter = Regex("^($yaoLabelPattern)[，,：:]\\s*")
    private val xiaoXiangPrefix = Regex("^($yaoLabelPattern)《小象》曰[：:]?\\s*")
    private val commentatorBoundary = Regex("(?=(?:王弼|朱熹(?:《本義》)?|孔穎達)[：:])")
    private val bianNames = listOf("初爻變", "二爻變", "三爻變", "四爻變", "五爻變", "上爻變")

    fun nameLine(hexagram: Hexagram): String = "第 ${hexagram.id} 卦 ${hexagram.name}"

    fun upperTrigramLine(hexagram: Hexagram): String {
        val upper = hexagram.upperTrigram
        return "上${upper.symbol}${upper.nameZh}${upper.number}"
    }

    fun lowerTrigramLine(hexagram: Hexagram): String {
        val lower = hexagram.lowerTrigram
        return "下${lower.symbol}${lower.nameZh}${lower.number}"
    }

    fun metaLine(hexagram: Hexagram): String {
        val upper = hexagram.upperTrigram
        val lower = hexagram.lowerTrigram
        return "上${upper.symbol}${upper.nameZh} 下${lower.symbol}${lower.nameZh} " +
            "（${upper.number}，${lower.number}）${hexagram.wuXingRelation}"
    }

    fun judgement(text: String): String = text.replaceFirst(judgementPrefix, "")

    fun lineTexts(lines: List<String>): List<String> = lines.map { line ->
        lineDelimiter.replace(line) { match -> "${match.groupValues[1]}：" }
    }

    fun imageText(text: String): String = text
        .removePrefix("《大象》曰：")
        .removePrefix("《大象》曰:")
        .trim()

    fun tuanZhuan(text: String): String = text
        .removePrefix("《彖》曰：")
        .removePrefix("《彖》曰:")
        .trim()

    fun yaoXiangZhuan(lines: List<String>): List<String> = lines.map { line ->
        xiaoXiangPrefix.replace(line) { match -> "${match.groupValues[1]}：" }
    }

    fun xiaoXiangBodies(lines: List<String>): List<String> = yaoXiangZhuan(lines).map { line ->
        line.substringAfter("：", missingDelimiterValue = line)
    }

    fun commentaryParagraphs(hexagram: Hexagram): List<String> {
        val source = hexagram.commentary.ifBlank { hexagram.interpretation }
        if (source.isBlank()) return emptyList()
        return source.split(commentatorBoundary)
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    fun relatedHexagrams(hexagram: Hexagram): List<Pair<String, Hexagram>> = listOfNotNull(
        hexagram.cuoHexagram?.let { "錯卦" to it },
        hexagram.zongHexagram?.let { "綜卦" to it },
        hexagram.huHexagram?.let { "互卦" to it }
    )

    fun bianLines(hexagrams: List<Hexagram>): List<Pair<String, Hexagram>> =
        hexagrams.mapIndexed { index, hexagram ->
            val label = bianNames.getOrElse(index) { "${index + 1}爻變" }
            label to hexagram
        }
}

/** 64 卦庫全螢幕預覽 */
@Preview(showBackground = true, showSystemUi = true, widthDp = 411, heightDp = 891)
@Composable
private fun HexagramQueryScreenPreview() {
    val application = LocalContext.current.applicationContext as Application
    YibokguaTheme {
        HexagramQueryScreen(viewModel = DivinationViewModel(application))
    }
}
