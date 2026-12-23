package com.rick.bazi.util

import com.rick.bazi.data.BaziData
import com.rick.bazi.model.DayMasterJudgeMethod
import com.rick.bazi.model.DayMasterStrength

interface DayMasterStrengthCalculator {
    fun calculate(data: BaziData): DayMasterStrength
}

fun dayMasterStrengthCalculator(method: DayMasterJudgeMethod): DayMasterStrengthCalculator =
    when (method) {
        DayMasterJudgeMethod.WEIGHT_PERCENT -> WeightPercentDayMasterCalculator()
        DayMasterJudgeMethod.SUPPORT_RATIO -> SupportRatioDayMasterCalculator()
    }
