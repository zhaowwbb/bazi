package com.rick.bazi.util

import com.rick.bazi.data.BaziData
import com.rick.bazi.data.DiZhi
import com.rick.bazi.data.MALE
import com.rick.bazi.data.TianGan
import org.junit.Assert.assertEquals
import org.junit.Test

class WealthFortuneAnalyzerTest {

    @Test
    fun xinChenYouMaoChouIsSteadyWealth() {
        val data = bazi("丙辰｜丁酉｜辛卯｜己丑")
        data.dayMasterStrength = SupportRatioDayMasterCalculator().calculate(data)
        val report = WealthFortuneAnalyzer().analyze(data)

        assertEquals(63.5f, data.dayMasterStrength.helpScore, 0.05f)
        assertEquals(22.5f, data.dayMasterStrength.drainScore, 0.05f)
        assertEquals(0.738f, data.dayMasterStrength.ratio, 0.001f)
        assertEquals(13.5f, report.deDiHelp, 0.05f)
        assertEquals(16.5f, report.deDiDrain, 0.05f)
        assertEquals(0f, report.zhengCaiScore, 0.05f)
        assertEquals(12.5f, report.pianCaiScore, 0.05f)
        assertEquals("不现", report.zhengCaiNote)
        assertEquals("暗财有根", report.pianCaiNote)
        assertEquals("年支辰中气 2.5，日支卯本气 10", report.placement)
        assertEquals(4f, report.sourceScore, 0.05f)
        assertEquals(41.5f, report.bijieScore, 0.05f)
        assertEquals(6f, report.officerScore, 0.05f)
        assertEquals(8.3f, report.robPressure, 0.05f)
        assertEquals(1.8f, report.officerLeak, 0.05f)
        assertEquals(14.5f, report.usable, 0.05f)
        assertEquals(10.1f, report.pressure, 0.05f)
        assertEquals(0.589f, report.fortuneRatio, 0.001f)
        assertEquals("财运平稳", report.levelLabel)
    }

    private fun bazi(pillars: String): BaziData {
        val columns = pillars.split("｜")
        val data = BaziData(gender = MALE)
        data.yearTiangan = stem(columns[0][0])
        data.yearDizhi = branch(columns[0][1])
        data.monthTiangan = stem(columns[1][0])
        data.monthDizhi = branch(columns[1][1])
        data.dayTiangan = stem(columns[2][0])
        data.dayDizhi = branch(columns[2][1])
        data.hourTiangan = stem(columns[3][0])
        data.hourDizhi = branch(columns[3][1])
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
}
