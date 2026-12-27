package com.rick.bazi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rick.bazi.data.BaziData
import com.rick.bazi.data.BaziInfo
import com.rick.bazi.data.BaziUIDataGenerator
import com.rick.bazi.model.BaziDataUI
import com.rick.bazi.model.HiddenGan
import com.rick.bazi.model.Pillar
import com.rick.bazi.util.BaziFormatter
import com.rick.bazi.util.DaYunUtil
import java.time.Year

private val GradientStart = Color(0xFF667eea)
private val GradientEnd = Color(0xFF764ba2)
private val CardBgLight = Color(0xFFFFF8E1)
private val AccentGold = Color(0xFFFFD700)
private val AccentGreen = Color(0xFF27AE60)
private val TextWhite = Color(0xFFFFFFFF)
private val TextDark = Color(0xFF2C3E50)
private val ChipSelected = Color(0xFF3D3480)

private data class LuckStep(
    val startAge: Int,
    val gan: String,
    val zhi: String,
    val god: String,
    val hidden: List<HiddenGan>,
    val startYear: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BaziXiPanScreen(
    onCancelButtonClicked: () -> Unit,
    baziInfo: BaziInfo,
    modifier: Modifier = Modifier
) {
    val raw = baziInfo.baziData
    val header = BaziUIDataGenerator().generateBaziPanData(raw)
    val started = BaziFormatter.getCurrentDaYunIndex(raw) > 0
    val steps = remember(raw.daYunFirstYear, raw.dayTiangan, raw.monthTiangan, raw.monthDizhi) {
        luckSteps(raw)
    }
    val initialLuck = remember(steps, started) {
        val current = BaziFormatter.getCurrentDaYunIndex(raw)
        when {
            current in 1..steps.size -> current - 1
            current > steps.size -> steps.lastIndex
            else -> 0
        }
    }
    var selectedLuck by remember(initialLuck) { mutableIntStateOf(initialLuck) }
    var selectedYear by remember(initialLuck, steps) {
        mutableIntStateOf(defaultYear(steps.getOrNull(initialLuck), started))
    }
    val scroll = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("专业细盘") },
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
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .background(Brush.verticalGradient(listOf(GradientStart, GradientEnd)))
                .verticalScroll(scroll)
                .padding(16.dp)
        ) {
            val shownYear = if (started) selectedYear else Year.now().value
            DayMasterHeader(header, ageText(raw, shownYear))
            Spacer(Modifier.height(12.dp))
            BoardCard(
                pillars = header.pillars,
                luck = if (started) steps.getOrNull(selectedLuck) else null,
                year = if (started) {
                    steps.getOrNull(selectedLuck)?.let { yearColumn(raw, selectedYear) }
                } else {
                    yearColumn(raw, Year.now().value)
                }
            )
            if (!started) {
                Text(
                    text = "大运尚未开始",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TextWhite.copy(alpha = 0.16f))
                        .padding(14.dp),
                    color = TextWhite,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = "大运",
                    color = TextWhite,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    steps.forEachIndexed { index, step ->
                        SelectChip(
                            lines = listOf(
                                "${step.startYear}",
                                "${step.startAge}岁",
                                "${step.gan}${step.zhi}"
                            ),
                            selected = index == selectedLuck,
                            onClick = {
                                selectedLuck = index
                                selectedYear = defaultYear(step, true)
                            },
                            modifier = Modifier.weight(1f),
                            fontSize = 13.sp
                        )
                    }
                }
                Text(
                    text = "流年",
                    color = TextWhite,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
                )
                val step = steps.getOrNull(selectedLuck)
                if (step != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        (step.startYear until step.startYear + 10).chunked(5).forEach { rowYears ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowYears.forEach { year ->
                                    val gz = BaziFormatter.getGanZhiByYear(year)
                                    SelectChip(
                                        lines = listOf(
                                            "$year",
                                            "${BaziFormatter.convertTianganToChar(gz.first)}${BaziFormatter.convertDizhiToChar(gz.second)}"
                                        ),
                                        selected = year == selectedYear,
                                        onClick = { selectedYear = year },
                                        modifier = Modifier.weight(1f),
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DayMasterHeader(data: BaziDataUI, age: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, contentDescription = null, tint = AccentGold, modifier = Modifier.width(28.dp).height(28.dp))
                Spacer(Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(12.dp), color = AccentGold.copy(alpha = 0.3f)) {
                    Text(
                        text = data.gender,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        color = AccentGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
            if (age.isNotEmpty()) {
                Surface(shape = RoundedCornerShape(12.dp), color = TextWhite.copy(alpha = 0.18f)) {
                    Text(
                        text = age,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
            Surface(shape = RoundedCornerShape(16.dp), color = AccentGold.copy(alpha = 0.2f), shadowElevation = 4.dp) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("日主", fontSize = 12.sp, color = AccentGold.copy(alpha = 0.8f))
                    Spacer(Modifier.width(8.dp))
                    Text(data.dayMaster, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AccentGreen)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.DateRange, contentDescription = null, tint = TextWhite.copy(alpha = 0.7f), modifier = Modifier.width(16.dp).height(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(data.birthTime, fontSize = 13.sp, color = TextWhite.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun BoardCard(pillars: List<Pillar>, luck: LuckStep?, year: YearColumn?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBgLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            pillars.forEach { pillar ->
                XiColumn(
                    label = pillar.label,
                    god = pillar.ganShiShen,
                    stem = pillar.tianGan,
                    branch = pillar.diZhi,
                    hidden = pillar.hiddenGans,
                    marked = pillar.label == "日柱",
                    modifier = Modifier.weight(1f)
                )
            }
            XiColumn(
                label = "大运",
                god = luck?.god ?: "",
                stem = luck?.gan ?: "—",
                branch = luck?.zhi ?: "",
                hidden = luck?.hidden ?: emptyList(),
                marked = true,
                modifier = Modifier.weight(1f)
            )
            XiColumn(
                label = "流年",
                god = year?.god ?: "",
                stem = year?.gan ?: "",
                branch = year?.zhi ?: "",
                hidden = year?.hidden ?: emptyList(),
                marked = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private data class YearColumn(
    val gan: String,
    val zhi: String,
    val god: String,
    val hidden: List<HiddenGan>
)

@Composable
private fun XiColumn(
    label: String,
    god: String,
    stem: String,
    branch: String,
    hidden: List<HiddenGan>,
    marked: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (marked && label != "日柱") Color(0xFF667eea).copy(alpha = 0.12f) else Color.Transparent)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextDark, maxLines = 1)
        Text(god, fontSize = 12.sp, color = TextDark.copy(alpha = 0.55f), maxLines = 1)
        Text(stem, fontSize = 24.sp, fontWeight = FontWeight.Medium, color = stemColor(stem), maxLines = 1)
        if (branch.isNotEmpty()) {
            Text(
                branch,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = TextDark,
                maxLines = 1,
                modifier = if (label == "日柱") {
                    Modifier.background(Color(0xFF9B59B6).copy(alpha = 0.18f), RoundedCornerShape(6.dp)).padding(horizontal = 4.dp)
                } else {
                    Modifier
                }
            )
        }
        hidden.forEach { item ->
            Text(
                "${item.gan}(${item.shiShen})",
                fontSize = 11.sp,
                color = Color(0xFF5D6D7E),
                textAlign = TextAlign.Center,
                lineHeight = 14.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SelectChip(
    lines: List<String>,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 14.sp
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color.White else TextWhite.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 0.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        lines.forEach { line ->
            Text(
                text = line,
                color = if (selected) ChipSelected else TextWhite,
                fontSize = fontSize,
                textAlign = TextAlign.Center,
                lineHeight = (fontSize.value + 2f).sp,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private fun luckSteps(raw: BaziData): List<LuckStep> {
    val util = DaYunUtil()
    return (0 until 8).map { index ->
        val gz = util.getDaYun(index + 1, raw)
        val startYear = raw.daYunFirstYear + index * 10
        LuckStep(
            startAge = ageInYear(raw, startYear),
            gan = BaziFormatter.convertTianganToChar(gz.tg),
            zhi = BaziFormatter.convertDizhiToChar(gz.dz),
            god = BaziFormatter.convertToShiShenCn(raw.dayTiangan, gz.tg),
            hidden = BaziFormatter.getHiddenGanList(gz.dz, raw.dayTiangan),
            startYear = startYear
        )
    }
}

private fun yearColumn(raw: BaziData, year: Int): YearColumn {
    val gz = BaziFormatter.getGanZhiByYear(year)
    return YearColumn(
        gan = BaziFormatter.convertTianganToChar(gz.first),
        zhi = BaziFormatter.convertDizhiToChar(gz.second),
        god = BaziFormatter.convertToShiShenCn(raw.dayTiangan, gz.first),
        hidden = BaziFormatter.getHiddenGanList(gz.second, raw.dayTiangan)
    )
}

private fun ageInYear(raw: BaziData, year: Int): Int {
    return if (raw.birthDateYear > 0) year - raw.birthDateYear else raw.daYunStartYear
}

private fun ageText(raw: BaziData, year: Int): String {
    return if (raw.birthDateYear > 0) "${year - raw.birthDateYear}岁" else ""
}

private fun defaultYear(step: LuckStep?, started: Boolean): Int {
    if (step == null) return Year.now().value
    val today = Year.now().value
    return if (started && today in step.startYear until step.startYear + 10) today else step.startYear
}

private fun stemColor(stem: String): Color {
    return when (stem) {
        "甲", "乙" -> Color(0xFF1E8F4E)
        "丙", "丁" -> Color(0xFFD6453D)
        "戊", "己" -> Color(0xFF8B4513)
        "庚", "辛" -> Color(0xFF5F6E7A)
        "壬", "癸" -> Color(0xFF2E86C1)
        else -> TextDark
    }
}
