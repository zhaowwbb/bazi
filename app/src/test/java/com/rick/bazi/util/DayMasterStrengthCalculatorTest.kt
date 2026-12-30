package com.rick.bazi.util

import com.rick.bazi.data.BaziData
import com.rick.bazi.data.DiZhi
import com.rick.bazi.data.FEMALE
import com.rick.bazi.data.MALE
import com.rick.bazi.data.TianGan
import com.rick.bazi.model.StrengthLevel
import org.junit.Assert.assertEquals
import org.junit.BeforeClass
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runners.MethodSorters

@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class DayMasterStrengthCalculatorTest {

    companion object {
        private var printedLevel: StrengthLevel? = null

        @BeforeClass
        @JvmStatic
        fun resetGroupLog() {
            printedLevel = null
        }
    }

    @Test fun aZhuanWangChart1() = check(SupportRatioDayMasterCalculator(), zhuanWangChart1, StrengthLevel.ZHUAN_WANG)

    @Test
    fun rootCountIncludesAnyWoodHiddenStem() {
        val calculator = SupportRatioDayMasterCalculator()
        val mainAndMiddle = calculator.calculate(bazi("甲寅｜庚申｜甲申｜壬亥", MALE))
        assertEquals(2, mainAndMiddle.rootCount)
        val middleAndResidual = calculator.calculate(bazi("甲辰｜庚申｜甲申｜己未", MALE))
        assertEquals(2, middleAndResidual.rootCount)
    }

    @Test
    fun aZhuanWangChart1Scores() {
        val calculator = SupportRatioDayMasterCalculator()
        val data = bazi(zhuanWangChart1.pillars, zhuanWangChart1.gender)
        val result = calculator.calculate(data)
        assertEquals(40f, result.deLingScore, 0.01f)
        assertEquals(16f, result.deDiScore, 0.01f)
        assertEquals(24.5f, result.deShiScore, 0.01f)
        assertEquals(14.75f, result.drainScore, 0.01f)
        assertEquals(80.5f, result.helpScore, 0.01f)
        assertEquals(0.845f, result.ratio, 0.001f)
        assertEquals(StrengthLevel.ZHUAN_WANG, result.level)
        assertEquals(11.5f, calculator.stemScore(data, data.yearTiangan, 0), 0.01f)
        assertEquals(3f, calculator.stemScore(data, data.monthTiangan, 1), 0.01f)
        assertEquals(10f, calculator.stemScore(data, data.hourTiangan, 3), 0.01f)
    }

    @Test fun bStrongChart1() = check(SupportRatioDayMasterCalculator(), strongChart1, StrengthLevel.STRONG)
    @Test fun bStrongChart2() = check(SupportRatioDayMasterCalculator(), strongChart2, StrengthLevel.STRONG)
    @Test fun bStrongChart3() = check(SupportRatioDayMasterCalculator(), strongChart3, StrengthLevel.STRONG)
    @Test fun bStrongChart4() = check(SupportRatioDayMasterCalculator(), strongChart4, StrengthLevel.STRONG)
    @Test fun bStrongChart5() = check(SupportRatioDayMasterCalculator(), strongChart5, StrengthLevel.STRONG)
    @Test fun bStrongChart6() = check(SupportRatioDayMasterCalculator(), strongChart6, StrengthLevel.STRONG)
    @Test fun bStrongChart7() = check(SupportRatioDayMasterCalculator(), strongChart7, StrengthLevel.STRONG)
    @Test fun bStrongChart8() = check(SupportRatioDayMasterCalculator(), strongChart8, StrengthLevel.STRONG)
    @Test fun bStrongChart9() = check(SupportRatioDayMasterCalculator(), strongChart9, StrengthLevel.STRONG)

    @Test fun cSlightlyStrongChart1() = check(SupportRatioDayMasterCalculator(), slightlyStrongChart1, StrengthLevel.SLIGHTLY_STRONG)
    @Test fun cSlightlyStrongChart2() = check(SupportRatioDayMasterCalculator(), slightlyStrongChart2, StrengthLevel.SLIGHTLY_STRONG)
    @Test fun cSlightlyStrongChart3() = check(SupportRatioDayMasterCalculator(), slightlyStrongChart3, StrengthLevel.SLIGHTLY_STRONG)
    @Test fun cSlightlyStrongChart4() = check(SupportRatioDayMasterCalculator(), slightlyStrongChart4, StrengthLevel.SLIGHTLY_STRONG)
    @Test fun cSlightlyStrongChart5() = check(SupportRatioDayMasterCalculator(), slightlyStrongChart5, StrengthLevel.SLIGHTLY_STRONG)
    @Test fun cSlightlyStrongChart6() = check(SupportRatioDayMasterCalculator(), slightlyStrongChart6, StrengthLevel.SLIGHTLY_STRONG)

    @Test fun dBalancedChart1() = check(SupportRatioDayMasterCalculator(), balancedChart1, StrengthLevel.BALANCED)
    @Test fun dBalancedChart2() = check(SupportRatioDayMasterCalculator(), balancedChart2, StrengthLevel.BALANCED)
    @Test fun dBalancedChart3() = check(SupportRatioDayMasterCalculator(), balancedChart3, StrengthLevel.BALANCED)

    @Test fun eSlightlyWeakChart1() = check(SupportRatioDayMasterCalculator(), slightlyWeakChart1, StrengthLevel.SLIGHTLY_WEAK)
    @Test fun eSlightlyWeakChart2() = check(SupportRatioDayMasterCalculator(), slightlyWeakChart2, StrengthLevel.SLIGHTLY_WEAK)
    @Test fun eSlightlyWeakChart3() = check(SupportRatioDayMasterCalculator(), slightlyWeakChart3, StrengthLevel.SLIGHTLY_WEAK)

    @Test fun fWeakChart1() = check(SupportRatioDayMasterCalculator(), weakChart1, StrengthLevel.WEAK)
    @Test fun fWeakChart2() = check(SupportRatioDayMasterCalculator(), weakChart2, StrengthLevel.WEAK)
    @Test fun fWeakChart3() = check(SupportRatioDayMasterCalculator(), weakChart3, StrengthLevel.WEAK)

    @Test
    fun stemKuAndFloatingRoots() {
        val calculator = SupportRatioDayMasterCalculator()
        val wuChen = bazi("戊辰｜丙寅｜甲午｜丁未", MALE)
        assertEquals(10f, calculator.stemScore(wuChen, wuChen.yearTiangan, 0), 0.01f)
        val guiChen = bazi("癸辰｜丙寅｜甲午｜丁未", MALE)
        assertEquals(10f, calculator.stemScore(guiChen, guiChen.yearTiangan, 0), 0.01f)
        val geng = bazi("庚子｜丙寅｜甲午｜丁未", MALE)
        assertEquals(3f, calculator.stemScore(geng, geng.yearTiangan, 0), 0.01f)
    }

    private fun check(
        calculator: DayMasterStrengthCalculator,
        chart: StrengthChart,
        expected: StrengthLevel
    ) {
        if (printedLevel != expected) {
            printedLevel = expected
            println("#######. ${expected.name} test #######")
        }
        val data = bazi(chart.pillars, chart.gender)
        val result = calculator.calculate(data)
        println("${calculator.javaClass.simpleName} ${chart.label} ${chart.pillars} $result")
        if (result.level == expected) {
            println("success: ${calculator.javaClass.simpleName} ${chart.label} ${chart.pillars}")
        } else {
            println("fail: ${calculator.javaClass.simpleName} ${chart.label} ${chart.pillars} expect=$expected actual=${result.level}")
        }
        assertEquals(expected, result.level)
    }

    private fun bazi(pillars: String, gender: String): BaziData {
        val columns = pillars.split("｜")
        check(columns.size == 4) { pillars }
        val data = BaziData(gender = gender)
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

    private data class StrengthChart(
        val label: String,
        val pillars: String,
        val gender: String = MALE
    )

    private val zhuanWangChart1 = StrengthChart("专旺1", "丙午｜甲午｜丙午｜乙未")

    private val strongChart1 = StrengthChart("身强1", "庚申｜乙酉｜庚申｜辛巳")
    private val strongChart2 = StrengthChart("身强2", "丙子｜己亥｜甲戌｜乙亥")
    private val strongChart3 = StrengthChart("身强3", "丙辰｜丁酉｜辛卯｜己丑")
    private val strongChart4 = StrengthChart("身强4", "庚辰｜甲申｜庚申｜丁亥")
    private val strongChart5 = StrengthChart("身强5", "乙卯｜己卯｜甲午｜庚午")
    private val strongChart6 = StrengthChart("身强6", "壬子｜乙卯｜甲辰｜戊辰")
    private val strongChart7 = StrengthChart("身强7", "丁酉｜己酉｜庚辰｜丙子")
    private val strongChart8 = StrengthChart("身强8", "乙卯｜戊寅｜丁未｜癸卯")
    private val strongChart9 = StrengthChart("身强9", "丁丑｜壬寅｜己巳｜丙寅")

    private val slightlyStrongChart1 = StrengthChart("偏强1", "壬申｜丁未｜己酉｜甲子")
    private val slightlyStrongChart2 = StrengthChart("偏强2", "甲寅｜丙子｜癸卯｜辛酉", FEMALE)
    private val slightlyStrongChart3 = StrengthChart("偏强3", "壬戌｜庚戌｜戊申｜甲寅")
    private val slightlyStrongChart4 = StrengthChart("偏强4", "己卯｜癸酉｜庚午｜丙子")
    private val slightlyStrongChart5 = StrengthChart("偏强5", "丙戌｜丙申｜庚寅｜壬午")
    private val slightlyStrongChart6 = StrengthChart("偏强6", "丙寅｜丁酉｜丁丑｜癸卯")

    private val balancedChart1 = StrengthChart("中和1", "庚申｜甲午｜丙辰｜己丑")
    private val balancedChart2 = StrengthChart("中和2", "戊申｜甲寅｜丙戌｜壬辰")
    private val balancedChart3 = StrengthChart("中和3", "辛未｜丁酉｜壬午｜乙巳")

    private val slightlyWeakChart1 = StrengthChart("偏弱1", "辛亥｜丙申｜丁丑｜丙午")
    private val slightlyWeakChart2 = StrengthChart("偏弱2", "乙丑｜乙酉｜丙辰｜辛卯")
    private val slightlyWeakChart3 = StrengthChart("偏弱3", "壬申｜甲辰｜丙寅｜丙申")

    private val weakChart1 = StrengthChart("身弱1", "甲午｜丁卯｜癸丑｜丙辰")
    private val weakChart2 = StrengthChart("身弱2", "癸巳｜辛酉｜丁巳｜戊申")
    private val weakChart3 = StrengthChart("身弱3", "庚申｜乙酉｜丙子｜己丑")
}
