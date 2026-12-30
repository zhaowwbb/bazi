package com.rick.bazi.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rick.bazi.model.DayMasterJudgeMethod
import com.rick.bazi.util.DayMasterJudgeSettings
import com.rick.bazi.yongshen.StrategyId
import com.rick.bazi.yongshen.YongShenSettings

private val BarColor = Color(0xFF667eea)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BaziSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var strengthMethod by remember { mutableStateOf(DayMasterJudgeSettings.get(context)) }
    var yongShenStrategy by remember { mutableStateOf(YongShenSettings.get(context)) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BarColor,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(
                text = "日主衰旺算法",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column {
                    JudgeOption(
                        label = "帮身克泄耗",
                        description = "按帮身与克泄耗的比例定级",
                        selected = strengthMethod == DayMasterJudgeMethod.SUPPORT_RATIO,
                        onSelect = {
                            strengthMethod = DayMasterJudgeMethod.SUPPORT_RATIO
                            DayMasterJudgeSettings.set(context, DayMasterJudgeMethod.SUPPORT_RATIO)
                        }
                    )
                    JudgeOption(
                        label = "五行权重",
                        description = "按日主五行占全局的比例定级",
                        selected = strengthMethod == DayMasterJudgeMethod.WEIGHT_PERCENT,
                        onSelect = {
                            strengthMethod = DayMasterJudgeMethod.WEIGHT_PERCENT
                            DayMasterJudgeSettings.set(context, DayMasterJudgeMethod.WEIGHT_PERCENT)
                        }
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "用神选取算法",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column {
                    JudgeOption(
                        label = "调候优先",
                        description = "先调候，再通关，最后按衰旺取用神",
                        selected = yongShenStrategy == StrategyId.TIAOHOU_FIRST,
                        onSelect = {
                            yongShenStrategy = StrategyId.TIAOHOU_FIRST
                            YongShenSettings.set(context, StrategyId.TIAOHOU_FIRST)
                        }
                    )
                    JudgeOption(
                        label = "衰旺优先",
                        description = "按日主衰旺、调候和通关选取",
                        selected = yongShenStrategy == StrategyId.LEGACY,
                        onSelect = {
                            yongShenStrategy = StrategyId.LEGACY
                            YongShenSettings.set(context, StrategyId.LEGACY)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun JudgeOption(
    label: String,
    description: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Column(modifier = Modifier.padding(start = 4.dp)) {
            Text(text = label, fontSize = 16.sp)
            Text(
                text = description,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
