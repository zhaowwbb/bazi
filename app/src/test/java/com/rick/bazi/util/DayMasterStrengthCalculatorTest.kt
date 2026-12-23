package com.rick.bazi.util

import com.rick.bazi.data.BaziData
import com.rick.bazi.data.DiZhi
import com.rick.bazi.data.MALE
import com.rick.bazi.data.TianGan
import com.rick.bazi.model.StrengthLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class DayMasterStrengthCalculatorTest {

//    @Test fun weightPercentChart1() = check(WeightPercentDayMasterCalculator(), chart1)
//    @Test fun weightPercentChart2() = check(WeightPercentDayMasterCalculator(), chart2)
//    @Test fun weightPercentChart3() = check(WeightPercentDayMasterCalculator(), chart3)
//    @Test fun weightPercentChart4() = check(WeightPercentDayMasterCalculator(), chart4)
//    @Test fun weightPercentChart5() = check(WeightPercentDayMasterCalculator(), chart5)

    @Test fun supportRatioChart1() = check(SupportRatioDayMasterCalculator(), chart1)
    @Test fun supportRatioChart2() = check(SupportRatioDayMasterCalculator(), chart2)
    @Test fun supportRatioChart3() = check(SupportRatioDayMasterCalculator(), chart3)
    @Test fun supportRatioChart4() = check(SupportRatioDayMasterCalculator(), chart4)
    @Test fun supportRatioChart5() = check(SupportRatioDayMasterCalculator(), chart5)

    private fun check(calculator: DayMasterStrengthCalculator, chart: StrongChart) {
        val data = bazi(chart.pillars)
        val result = calculator.calculate(data)
        println("${calculator.javaClass.simpleName} ${chart.label} ${chart.pillars} $result")
        val expected = StrengthLevel.STRONG
        if (result.level == expected) {
            println("success: ${calculator.javaClass.simpleName} ${chart.label} ${chart.pillars}")
        } else {
            println("fail: ${calculator.javaClass.simpleName} ${chart.label} ${chart.pillars} expect=$expected actual=${result.level}")
        }
        assertEquals(expected, result.level)
    }

    private fun bazi(pillars: String): BaziData {
        val columns = pillars.split("｜")
        check(columns.size == 4) { pillars }
        val data = BaziData(gender = MALE)
        data.yearTiangan = stem(columns[0][0])
        data.yearDizhi = branch(columns[0][1])
        data.monthTiangan = stem(columns[1][0])
        data.monthDizhi = branch(columns[1][1])
        data.dayTiangan = stem(columns[2][0])
        data.dayDizhi = branch(columns[2][1])
        data.hourTiangan = stem(columns[3][0])
        data.hourDizhi = branch(columns[3][1])
        RootCounter.calculateRootCounts(data)
        calculateTotalWuXingWeightsV2(data)
        return data
    }

    private fun stem(char: Char): TianGan = when (char) {
        '甲' -> TianGan.TIANGAN_JIA
        '乙' -> TianGan.TIANGAN_YI
        '丙' -> TianGan.TIANGAN_BING
        '丁' -> TianGan.TIANGAN_DING
        '戊' -> TianGan.TIANGAN_WU
        '己' -> TianGan.TIANGAN_JI
        '庚' -> TianGan.TIANGAN_GENG
        '辛' -> TianGan.TIANGAN_XIN
        '壬' -> TianGan.TIANGAN_REN
        '癸' -> TianGan.TIANGAN_GUI
        else -> error("unknown stem $char")
    }

    private fun branch(char: Char): DiZhi = when (char) {
        '子' -> DiZhi.DIZHI_ZI
        '丑' -> DiZhi.DIZHI_CHOU
        '寅' -> DiZhi.DIZHI_YIN
        '卯' -> DiZhi.DIZHI_MOU
        '辰' -> DiZhi.DIZHI_CHEN
        '巳' -> DiZhi.DIZHI_SI
        '午' -> DiZhi.DIZHI_WU
        '未' -> DiZhi.DIZHI_WEI
        '申' -> DiZhi.DIZHI_SHEN
        '酉' -> DiZhi.DIZHI_YOU
        '戌' -> DiZhi.DIZHI_XU
        '亥' -> DiZhi.DIZHI_HAI
        else -> error("unknown branch $char")
    }

    private data class StrongChart(val label: String, val pillars: String)

    private val chart1 = StrongChart("八字1", "庚申｜乙酉｜庚申｜辛巳")
    private val chart2 = StrongChart("八字2", "丙午｜甲午｜丙午｜乙未")
    private val chart3 = StrongChart("八字3", "丙子｜己亥｜甲戌｜乙亥")
    private val chart4 = StrongChart("八字4", "丙辰｜丁酉｜辛卯｜己丑")
    private val chart5 = StrongChart("八字5", "庚辰｜甲申｜庚申｜丁亥")
}
