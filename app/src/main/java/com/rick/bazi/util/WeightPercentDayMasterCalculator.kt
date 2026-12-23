package com.rick.bazi.util

import com.rick.bazi.data.BaziData
import com.rick.bazi.model.DayMasterStrength

class WeightPercentDayMasterCalculator : DayMasterStrengthCalculator {
    override fun calculate(data: BaziData): DayMasterStrength = calculateDayMasterStrength(data)
}
