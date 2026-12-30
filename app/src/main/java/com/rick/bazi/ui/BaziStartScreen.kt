package com.rick.bazi.ui

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.rick.bazi.BaziScreen
import com.rick.bazi.R
import com.rick.bazi.data.BaziInfo
import com.rick.bazi.data.FEMALE
import com.rick.bazi.data.MALE
import com.rick.bazi.ui.theme.BaziTheme
import com.rick.bazi.util.BaziPaiPanUtil
import com.rick.bazi.util.DateUtils
import com.rick.bazi.util.DayMasterJudgeSettings
import com.rick.bazi.yongshen.YongShenSettings
import java.util.Calendar

private val GradientStart = Color(0xFF667eea)
private val GradientEnd = Color(0xFF764ba2)
private val CardBg = Color(0xFFFFFFFF)
private val TextPrimary = Color(0xFF2C3E50)
private val TextSecondary = Color(0xFF95A5A6)
private val MaleColor = Color(0xFF3498DB)
private val FemaleColor = Color(0xFFE91E63)
private val ExitColor = Color(0xFFE74C3C)
private val WheelMark = Color(0xFFF3F0FF)
private const val YEAR_START = 1900

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun BaziStartScreen(
    onNextButtonClicked: (Int) -> Unit = {},
    onSelectionChanged: (String) -> Unit = {},
    navController: NavHostController,
    baziModel: BaziViewModel,
    baziInfo: BaziInfo,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedValue by rememberSaveable { mutableStateOf(MALE) }
    val today = remember { Calendar.getInstance() }
    var currentYear by remember { mutableIntStateOf(today.get(Calendar.YEAR)) }
    var currentMonth by remember { mutableIntStateOf(today.get(Calendar.MONTH) + 1) }
    var currentDay by remember { mutableIntStateOf(today.get(Calendar.DAY_OF_MONTH)) }
    var currentHour by remember { mutableIntStateOf(baziModel.selectedHour) }
    var currentMinute by remember { mutableIntStateOf(baziModel.selectedMinute) }
    var isLoading by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        baziModel.selectedDateMillis?.let { millis ->
            val date = DateUtils().convertMillisToLocalDate(millis)
            currentYear = date.year.coerceIn(YEAR_START, today.get(Calendar.YEAR))
            currentMonth = date.monthValue
            currentDay = date.dayOfMonth
        }
        currentHour = baziModel.selectedHour
        currentMinute = baziModel.selectedMinute
        val maxDay = daysInMonth(currentYear, currentMonth)
        if (currentDay > maxDay) currentDay = maxDay
    }

    val years = remember(today.get(Calendar.YEAR)) { (YEAR_START..today.get(Calendar.YEAR)).toList() }
    val months = remember { (1..12).toList() }
    val days = remember(currentYear, currentMonth) { (1..daysInMonth(currentYear, currentMonth)).toList() }
    val hours = remember { (0..23).toList() }
    val minutes = remember { (0..59).toList() }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = {
                Text("退出应用", fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Text("确定要退出八字排盘应用吗？", color = TextSecondary)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        (context as? android.app.Activity)?.finishAffinity()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExitColor),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("退出")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("取消", color = TextSecondary)
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(GradientStart, GradientEnd)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(36.dp))
            Text(
                text = "八字排盘",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "请输入您的出生信息",
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(8.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GenderSegment(
                            text = stringResource(R.string.app_bazi_male),
                            selected = selectedValue == MALE,
                            color = MaleColor,
                            onClick = {
                                selectedValue = MALE
                                baziModel.setGender(MALE)
                                onSelectionChanged(MALE)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        GenderSegment(
                            text = stringResource(R.string.app_bazi_female),
                            selected = selectedValue == FEMALE,
                            color = FemaleColor,
                            onClick = {
                                selectedValue = FEMALE
                                baziModel.setGender(FEMALE)
                                onSelectionChanged(FEMALE)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        BirthWheel(
                            label = "年",
                            values = years,
                            selected = currentYear.coerceIn(years.first(), years.last()),
                            onSelected = { year ->
                                currentYear = year
                                val maxDay = daysInMonth(year, currentMonth)
                                if (currentDay > maxDay) currentDay = maxDay
                            },
                            modifier = Modifier.weight(1.3f)
                        )
                        BirthWheel(
                            label = "月",
                            values = months,
                            selected = currentMonth,
                            onSelected = { month ->
                                currentMonth = month
                                val maxDay = daysInMonth(currentYear, month)
                                if (currentDay > maxDay) currentDay = maxDay
                            },
                            modifier = Modifier.weight(1f)
                        )
                        BirthWheel(
                            label = "日",
                            values = days,
                            selected = currentDay.coerceIn(1, days.last()),
                            onSelected = { currentDay = it },
                            modifier = Modifier.weight(1f)
                        )
                        BirthWheel(
                            label = "时",
                            values = hours,
                            selected = currentHour,
                            onSelected = { currentHour = it },
                            format = { "%02d".format(it) },
                            modifier = Modifier.weight(1f)
                        )
                        BirthWheel(
                            label = "分",
                            values = minutes,
                            selected = currentMinute,
                            onSelected = { currentMinute = it },
                            format = { "%02d".format(it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            isLoading = true
                            baziModel.setBirthDateYear(currentYear)
                            baziModel.setBirthDateMonth(currentMonth)
                            baziModel.setBirthDateDay(currentDay)
                            baziModel.setBirthHour(currentHour)
                            baziModel.setBirthMinute(currentMinute)
                            baziModel.setGender(selectedValue)
                            val millis = Calendar.getInstance().apply {
                                set(Calendar.YEAR, currentYear)
                                set(Calendar.MONTH, currentMonth - 1)
                                set(Calendar.DAY_OF_MONTH, currentDay)
                                set(Calendar.HOUR_OF_DAY, currentHour)
                                set(Calendar.MINUTE, currentMinute)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.timeInMillis
                            baziModel.saveSelectedDate(millis)
                            baziModel.saveSelectedTime(currentHour, currentMinute)
                            val baziData = BaziPaiPanUtil().baziPaiPan(
                                currentYear,
                                currentMonth,
                                currentDay,
                                currentHour,
                                currentMinute,
                                selectedValue,
                                baziModel,
                                baziInfo,
                                DayMasterJudgeSettings.get(context),
                                YongShenSettings.get(context)
                            )
                            baziModel.setBaziDataFromObject(baziData)
                            isLoading = false
                            navController.navigate(BaziScreen.Pan.name)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GradientEnd),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.width(22.dp).height(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.width(22.dp).height(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.app_bazi_paipan),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    TextButton(
                        onClick = { showExitDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("退出应用", color = ExitColor, fontSize = 16.sp)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "© 八字排盘 v2.2",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.5f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GenderSegment(
    text: String,
    selected: Boolean,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .background(
                if (selected) color else Color(0xFFF7F5FF),
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun BirthWheel(
    label: String,
    values: List<Int>,
    selected: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    format: (Int) -> String = { it.toString() }
) {
    val itemHeight = 36.dp
    val selectedIndex = values.indexOf(selected).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    LaunchedEffect(selectedIndex, values.size) {
        if (!listState.isScrollInProgress && centeredValueIndex(listState) != selectedIndex) {
            listState.scrollToItem(selectedIndex)
        }
    }
    LaunchedEffect(listState.isScrollInProgress, values) {
        if (listState.isScrollInProgress || listState.layoutInfo.visibleItemsInfo.isEmpty()) return@LaunchedEffect
        val value = values.getOrNull(centeredValueIndex(listState)) ?: return@LaunchedEffect
        if (value != selected) onSelected(value)
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 12.sp, color = TextSecondary)
        Box(Modifier.height(itemHeight * 3).fillMaxWidth()) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(itemHeight)
                    .background(WheelMark, RoundedCornerShape(8.dp))
            )
            LazyColumn(
                state = listState,
                flingBehavior = rememberSnapFlingBehavior(listState),
                modifier = Modifier.fillMaxSize()
            ) {
                item { Spacer(Modifier.height(itemHeight)) }
                items(values.size) { index ->
                    val value = values[index]
                    val centered = value == selected
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(itemHeight)
                            .clickable { onSelected(value) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = format(value),
                            fontSize = if (centered) 18.sp else 13.sp,
                            fontWeight = if (centered) FontWeight.Medium else FontWeight.Normal,
                            color = if (centered) TextPrimary else TextSecondary
                        )
                    }
                }
                item { Spacer(Modifier.height(itemHeight)) }
            }
        }
    }
}

private fun centeredValueIndex(state: LazyListState): Int {
    val info = state.layoutInfo
    if (info.visibleItemsInfo.isEmpty()) return state.firstVisibleItemIndex
    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
    val nearest = info.visibleItemsInfo.minBy { kotlin.math.abs((it.offset + it.size / 2) - center) }
    return (nearest.index - 1).coerceIn(0, info.totalItemsCount - 3)
}

private fun daysInMonth(year: Int, month: Int): Int {
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, 1)
    }.getActualMaximum(Calendar.DAY_OF_MONTH)
}

@RequiresApi(Build.VERSION_CODES.O)
@Preview(showBackground = true)
@Composable
fun BaziStartScreenPreview() {
    BaziTheme {
        BaziStartScreen(
            onNextButtonClicked = {},
            onSelectionChanged = {},
            navController = rememberNavController(),
            baziInfo = BaziInfo(name = ""),
            baziModel = viewModel(),
            modifier = Modifier
                .fillMaxSize()
                .padding(dimensionResource(R.dimen.padding_medium))
        )
    }
}
