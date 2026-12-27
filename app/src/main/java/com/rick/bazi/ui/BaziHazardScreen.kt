package com.rick.bazi.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rick.bazi.data.BaziData
import com.rick.bazi.data.BaziInfo
import com.rick.bazi.model.StrengthLevel
import com.rick.bazi.util.BaziFormatter.convertDizhiToChar
import com.rick.bazi.util.BaziFormatter.convertTianganToChar
import com.rick.bazi.util.CalamityLevel
import com.rick.bazi.util.GeJuUtil
import com.rick.bazi.util.HazardAnalyzer
import com.rick.bazi.util.HazardDaYunNode
import com.rick.bazi.util.HazardHit
import com.rick.bazi.util.HazardLiuNianNode
import com.rick.bazi.util.HazardReport
import com.rick.bazi.util.WuXingExt
import java.util.Locale

private val GradientStart = Color(0xFF667eea)
private val GradientEnd = Color(0xFF764ba2)
private val CardBg = Color(0xFFFFFFFF)
private val TextPrimary = Color(0xFF2C3E50)
private val TextSecondary = Color(0xFF95A5A6)
private val DangerColor = Color(0xFFE74C3C)
private val WarningColor = Color(0xFFE67E22)
private val GoodColor = Color(0xFF27AE60)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BaziHazardScreen(
    onCancelButtonClicked: () -> Unit,
    onSendButtonClicked: (String, String) -> Unit,
    baziModel: BaziViewModel,
    baziInfo: BaziInfo,
    modifier: Modifier = Modifier
) {
    val data = baziInfo.baziData
    val report = remember(data) { HazardAnalyzer.fromChart(data) }
    val shareText = buildString {
        append(report.natal?.summary ?: "原局为顺遂。")
        report.daYun.forEach { node ->
            append("\n${node.ageRange} ${node.ganZhi.text()} （${node.tenGod}） ${node.level.label}")
            node.years.forEach { year ->
                append("\n${year.year} ${year.ganZhi.text()} （${year.tenGod}） ${year.hit.level.label}")
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("凶祸分析", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onCancelButtonClicked) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = GradientStart,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HazardOverviewCard(data, report)
            HazardTimelineCard(report)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = onCancelButtonClicked,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("返回")
                }
                Button(
                    onClick = { onSendButtonClicked("八字凶祸分析", shareText) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GradientEnd)
                ) {
                    Text("分享分析")
                }
            }
        }
    }
}

@Composable
private fun HazardOverviewCard(data: BaziData, report: HazardReport) {
    val strength = data.dayMasterStrength
    val blank = strength.helpScore == 0f && strength.drainScore == 0f && strength.ratio == 0f
    HazardCard("命局") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            PillarText("年柱", data.yearTiangan, data.yearDizhi)
            PillarText("月柱", data.monthTiangan, data.monthDizhi)
            PillarText("日柱", data.dayTiangan, data.dayDizhi)
            PillarText("时柱", data.hourTiangan, data.hourDizhi)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "日主${WuXingExt.getWuXingText(strength.wuxing)} · ${strengthLabel(strength.level)}",
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (blank) "身强比 —" else "帮身 ${score(strength.helpScore)} / 克泄耗 ${score(strength.drainScore)}，身强比 ${ratio(strength.ratio)}",
            color = TextSecondary,
            fontSize = 14.sp
        )
        Text(
            "用神${WuXingExt.getWuXingText(report.yongShen)}，喜神${WuXingExt.getWuXingText(report.xiShen)}，忌神${report.jiShen.joinToString("、") { WuXingExt.getWuXingText(it) }.ifEmpty { "—" }}",
            color = TextSecondary,
            fontSize = 14.sp
        )
        Text("格局${GeJuUtil().getGJText(data.gj)}", color = TextSecondary, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        if (report.natal == null) {
            Text("原局为顺遂。", color = GoodColor, fontSize = 14.sp)
        } else {
            HazardHitBody(report.natal)
        }
    }
}

@Composable
private fun PillarText(label: String, gan: com.rick.bazi.data.TianGan, zhi: com.rick.bazi.data.DiZhi) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 12.sp, color = TextSecondary)
        Text(
            convertTianganToChar(gan) + convertDizhiToChar(zhi),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
    }
}

@Composable
fun HazardTimelineCard(report: HazardReport) {
    HazardCard("大运流年凶祸") {
        Text("大运与其下流年都为顺遂时，只显示大运。流年只列出不吉和大凶。", color = TextSecondary, fontSize = 13.sp)
        if (report.daYun.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            report.daYun.forEach { DaYunBlock(it) }
        }
    }
}

@Composable
private fun DaYunBlock(node: HazardDaYunNode) {
    Column(Modifier.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(node.ageRange, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 15.sp)
            Spacer(Modifier.width(8.dp))
            Text("${node.ganZhi.text()} （${node.tenGod}）", color = TextPrimary, fontSize = 15.sp)
            Spacer(Modifier.width(8.dp))
            Text(
                node.level.label,
                color = levelColor(node.level),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
        if (node.hit != null) HazardHitBody(node.hit)
        node.years.forEach { year ->
            Column(Modifier.padding(start = 16.dp, top = 6.dp)) {
                LiuNianHeader(year)
                HazardHitBody(year.hit)
            }
        }
    }
}

@Composable
private fun LiuNianHeader(year: HazardLiuNianNode) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("${year.year}", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 14.sp)
        Spacer(Modifier.width(8.dp))
        Text("${year.ganZhi.text()} （${year.tenGod}）", color = TextPrimary, fontSize = 14.sp)
        Spacer(Modifier.width(8.dp))
        Text(
            year.hit.level.label,
            color = levelColor(year.hit.level),
            fontWeight = if (year.hit.level == CalamityLevel.MAJOR_XIONG) FontWeight.Bold else FontWeight.Normal,
            fontSize = if (year.hit.level == CalamityLevel.MAJOR_XIONG) 20.sp else 13.sp
        )
    }
}

@Composable
private fun HazardHitBody(hit: HazardHit) {
    hit.signals.forEach { signal ->
        val color = levelColor(hit.level)
        Text(
            "${signal.name} ${signal.reason}",
            color = TextSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Text(signal.impact, color = color, fontSize = 13.sp, lineHeight = 18.sp)
        if (signal.relief != null) {
            Text(signal.relief, color = TextSecondary, fontSize = 12.sp)
        }
    }
}

private fun levelColor(level: CalamityLevel): Color {
    return when (level) {
        CalamityLevel.MAJOR_XIONG -> DangerColor
        CalamityLevel.MINOR_XIONG -> WarningColor
        CalamityLevel.JI -> GoodColor
    }
}

@Composable
private fun HazardCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = DangerColor)
                Spacer(Modifier.width(8.dp))
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = Color.LightGray.copy(alpha = 0.3f)
            )
            content()
        }
    }
}

private fun strengthLabel(level: StrengthLevel): String = when (level) {
    StrengthLevel.ZHUAN_WANG -> "专旺"
    StrengthLevel.STRONG -> "身强"
    StrengthLevel.SLIGHTLY_STRONG -> "偏强"
    StrengthLevel.BALANCED -> "中和"
    StrengthLevel.SLIGHTLY_WEAK -> "偏弱"
    StrengthLevel.WEAK -> "身弱"
    StrengthLevel.FOLLOW -> "从格"
}

private fun score(value: Float): String = String.format(Locale.US, "%.2f", value)

private fun ratio(value: Float): String = String.format(Locale.US, "%.3f", value)
