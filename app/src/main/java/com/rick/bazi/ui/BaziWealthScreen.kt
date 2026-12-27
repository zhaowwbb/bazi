package com.rick.bazi.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rick.bazi.data.BaziData
import com.rick.bazi.data.BaziInfo
import com.rick.bazi.data.DiZhi
import com.rick.bazi.data.TianGan
import com.rick.bazi.model.StrengthLevel
import com.rick.bazi.util.BaziFormatter
import com.rick.bazi.util.DiZhiUtil
import com.rick.bazi.util.ShiShenUtil
import com.rick.bazi.util.TianGanUtil
import com.rick.bazi.util.HazardAnalyzer
import com.rick.bazi.util.WealthFortuneAnalyzer
import com.rick.bazi.util.WealthReport
import com.rick.bazi.util.WuXingExt
import java.util.Locale

private val GradientStart = Color(0xFF667eea)
private val GradientEnd = Color(0xFF764ba2)
private val CardBg = Color(0xFFFFFFFF)
private val TextPrimary = Color(0xFF2C3E50)
private val TextSecondary = Color(0xFF95A5A6)
private val GoodColor = Color(0xFF27AE60)
private val WarningColor = Color(0xFFE67E22)
private val DangerColor = Color(0xFFE74C3C)
private val InfoColor = Color(0xFF3498DB)
private val GoldColor = Color(0xFFB8860B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BaziWealthScreen(
    onCancelButtonClicked: () -> Unit,
    onSendButtonClicked: (String, String) -> Unit,
    baziModel: BaziViewModel,
    baziInfo: BaziInfo,
    modifier: Modifier = Modifier
) {
    val data = baziInfo.baziData
    val report = remember(data) { WealthFortuneAnalyzer().analyze(data) }
    val levelColor = wealthColor(report.levelLabel)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("财运分析", fontWeight = FontWeight.Bold) },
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
            PillarsCard(data)
            CapacityCard(data, report)
            WealthStarCard(report)
            SourceCard(report)
            VerdictCard(report, levelColor)
            HazardTimelineCard(remember(data) { HazardAnalyzer.fromChart(data) })
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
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
                    onClick = { onSendButtonClicked("八字财运分析", report.summary) },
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
private fun PillarsCard(data: BaziData) {
    val tianGanUtil = TianGanUtil()
    val diZhiUtil = DiZhiUtil()
    val shiShenUtil = ShiShenUtil()
    WealthCard("四柱八字", Icons.Default.CalendarMonth, GradientEnd) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            WealthPillar("年柱", data.yearTiangan, data.yearDizhi, false, data.dayTiangan, tianGanUtil, diZhiUtil, shiShenUtil)
            WealthPillar("月柱", data.monthTiangan, data.monthDizhi, false, data.dayTiangan, tianGanUtil, diZhiUtil, shiShenUtil)
            WealthPillar("日柱", data.dayTiangan, data.dayDizhi, true, data.dayTiangan, tianGanUtil, diZhiUtil, shiShenUtil)
            WealthPillar("时柱", data.hourTiangan, data.hourDizhi, false, data.dayTiangan, tianGanUtil, diZhiUtil, shiShenUtil)
        }
    }
}

@Composable
private fun WealthPillar(
    label: String,
    tianGan: TianGan,
    diZhi: DiZhi,
    isDay: Boolean,
    dayTg: TianGan,
    tianGanUtil: TianGanUtil,
    diZhiUtil: DiZhiUtil,
    shiShenUtil: ShiShenUtil
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 12.sp, color = TextSecondary)
        Text(
            tianGanUtil.getTianGanText(tianGan) + diZhiUtil.getDiZhiText(diZhi),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            if (isDay) "日主" else BaziFormatter.shiShenToChinese(shiShenUtil.getShiShen(tianGan, dayTg)),
            fontSize = 12.sp,
            color = TextSecondary
        )
    }
}

@Composable
private fun CapacityCard(data: BaziData, report: WealthReport) {
    val strength = data.dayMasterStrength
    val blank = strength.deLingScore == 0f &&
        strength.deDiScore == 0f &&
        strength.deShiScore == 0f &&
        strength.helpScore == 0f &&
        strength.drainScore == 0f &&
        strength.ratio == 0f
    WealthCard("担财能力", Icons.Default.TrendingUp, InfoColor) {
        InfoRow("日主", "${WuXingExt.getWuXingText(strength.wuxing)} · ${levelText(strength.level)}")
        InfoRow(
            "帮身 / 克泄耗",
            if (blank) "—" else "${score(strength.helpScore)} / ${score(strength.drainScore)}"
        )
        InfoRow("身强比", if (blank) "—" else ratio(strength.ratio), GoodColor)
        InfoRow("得地帮身 / 得地克泄", "${score(report.deDiHelp)} / ${score(report.deDiDrain)}")
        Spacer(Modifier.height(8.dp))
        Text(report.capacityNote, fontSize = 13.sp, color = TextSecondary, lineHeight = 18.sp)
    }
}

@Composable
private fun WealthStarCard(report: WealthReport) {
    WealthCard("财星", Icons.Default.Paid, GoldColor) {
        InfoRow(report.zhengCaiName, "${score(report.zhengCaiScore)} · ${report.zhengCaiNote}")
        InfoRow(report.pianCaiName, "${score(report.pianCaiScore)} · ${report.pianCaiNote}", GoldColor)
        InfoRow("落点", report.placement)
    }
}

@Composable
private fun SourceCard(report: WealthReport) {
    WealthCard("财源与消耗", Icons.Default.Savings, WarningColor) {
        InfoRow("食伤财源", score(report.sourceScore))
        InfoRow("比劫", score(report.bijieScore))
        InfoRow("夺财压力", score(report.robPressure))
        InfoRow("官杀泄财", score(report.officerLeak))
        if (report.weakWealthPressure > 0f) {
            InfoRow("身弱财压", score(report.weakWealthPressure))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "比劫含月令。身强按较低比例计入夺财，身弱时财星本身也计入压力。",
            fontSize = 13.sp,
            color = TextSecondary,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun VerdictCard(report: WealthReport, levelColor: Color) {
    WealthCard("财运结论", Icons.Default.Paid, levelColor) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = levelColor.copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(report.levelLabel, color = levelColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.width(8.dp))
                Text("财运比 ${ratio(report.fortuneRatio)}", color = TextSecondary, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { report.fortuneRatio.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = levelColor,
            trackColor = Color.LightGray.copy(alpha = 0.3f)
        )
        Spacer(Modifier.height(8.dp))
        Text(report.summary, fontSize = 14.sp, color = TextPrimary, lineHeight = 20.sp)
    }
}

@Composable
private fun WealthCard(
    title: String,
    icon: ImageVector,
    tint: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = tint)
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

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color = TextPrimary) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 14.sp, color = TextSecondary, modifier = Modifier.weight(0.4f))
        Text(
            value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.6f)
        )
    }
}

private fun levelText(level: StrengthLevel): String {
    return when (level) {
        StrengthLevel.ZHUAN_WANG -> "专旺"
        StrengthLevel.STRONG -> "身强"
        StrengthLevel.SLIGHTLY_STRONG -> "偏强"
        StrengthLevel.BALANCED -> "中和"
        StrengthLevel.SLIGHTLY_WEAK -> "偏弱"
        StrengthLevel.WEAK -> "身弱"
        StrengthLevel.FOLLOW -> "从格"
    }
}

private fun wealthColor(label: String): Color {
    return when (label) {
        "财运较旺" -> GoodColor
        "财运平稳" -> GoldColor
        "财运普通" -> InfoColor
        else -> DangerColor
    }
}

private fun score(value: Float): String = String.format(Locale.US, "%.1f", value)

private fun ratio(value: Float): String = String.format(Locale.US, "%.3f", value)
