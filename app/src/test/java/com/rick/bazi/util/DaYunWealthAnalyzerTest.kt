package com.rick.bazi.util

import com.rick.bazi.data.BaziData
import com.rick.bazi.data.DiZhi
import com.rick.bazi.data.MALE
import com.rick.bazi.data.TianGan
import com.rick.bazi.data.WuXing
import com.rick.bazi.model.DayMasterStrength
import com.rick.bazi.model.StrengthLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DaYunWealthAnalyzerTest {
    private val analyzer = DaYunWealthAnalyzer()

    @Test
    fun test_DingHuo_DaYunWealth() {
        val data = chart("乙卯｜戊寅｜丁未｜癸卯", strength(StrengthLevel.STRONG, WuXing.WUXING_HUO, 61f, 16.8f, 0.784f, 19f, 10f))
        val dayuns = listOf(
            dayun(TianGan.TIANGAN_JI, DiZhi.DIZHI_CHOU, 1990, 1),
            dayun(TianGan.TIANGAN_GENG, DiZhi.DIZHI_ZI, 2000, 2),
            dayun(TianGan.TIANGAN_XIN, DiZhi.DIZHI_HAI, 2010, 3),
            dayun(TianGan.TIANGAN_REN, DiZhi.DIZHI_XU, 2020, 4),
            dayun(TianGan.TIANGAN_GUI, DiZhi.DIZHI_YOU, 2030, 5),
            dayun(TianGan.TIANGAN_JIA, DiZhi.DIZHI_SHEN, 2040, 6),
            dayun(TianGan.TIANGAN_YI, DiZhi.DIZHI_WEI, 2050, 7),
            dayun(TianGan.TIANGAN_BING, DiZhi.DIZHI_WU, 2060, 8)
        )
        val report = analyzer.analyzeDaYun(data, dayuns)
        assertCommon(report)
        assertGuards(report)
    }

    @Test
    fun test_GuiShui_DaYunWealth_Loss() {
        val data = chart("甲午｜丁卯｜癸丑｜丙辰", strength(StrengthLevel.WEAK, WuXing.WUXING_SHUI, 3.3f, 55.3f, 0.056f, 0f, 0f))
        val report = analyzer.analyzeDaYun(data, analyzer.eightDaYun(data))
        assertCommon(report)
        assertGuards(report)
    }

    @Test
    fun test_GengJin_CaiBeiChong() {
        val data = chart("己卯｜癸酉｜庚午｜丙子", strength(StrengthLevel.SLIGHTLY_STRONG, WuXing.WUXING_JIN, 46.25f, 26.75f, 0.633f, 10f, 8f))
        val report = analyzer.analyzeDaYun(data, analyzer.eightDaYun(data))
        assertCommon(report)
        assertGuards(report)
    }

    @Test
    fun test_BingWu_ZhuanWang_JiCai() {
        val data = chart("丙午｜丙午｜丙午｜甲午", strength(StrengthLevel.ZHUAN_WANG, WuXing.WUXING_HUO, 52f, 8f, 0.867f, 20f, 10f))
        val report = analyzer.analyzeDaYun(data, analyzer.eightDaYun(data))
        assertCommon(report)
        assertGuards(report)
    }

    @Test
    fun test_YiMu_丙午庚子乙亥丙戌() {
        val data = chart("丙午｜庚子｜乙亥｜丙戌", strength(StrengthLevel.BALANCED, WuXing.WUXING_MU, 0f, 0f, 0.496f, 0f, 0f))
        data.dayMasterStrength = SupportRatioDayMasterCalculator().calculate(data)
        val report = analyzer.analyzeDaYun(data, analyzer.eightDaYun(data))
        assertCommon(report)
        assertGuards(report)

        val great = report.daYunList.count { it.result.level == FortuneLevel.GREAT_GAIN }
        assertTrue("大发财运数应≤2，实际$great", great <= 2)

        val xinChou = report.daYunList.first { it.info.ganZhi.zhi == DiZhi.DIZHI_CHOU }
        assertTrue(
            xinChou.result.level in listOf(FortuneLevel.FLAT, FortuneLevel.SLIGHT_LOSS, FortuneLevel.LOSS)
        )

        val yiSi = report.daYunList.first {
            it.info.ganZhi.gan == TianGan.TIANGAN_YI && it.info.ganZhi.zhi == DiZhi.DIZHI_SI
        }
        val bingWu = report.daYunList.first {
            it.info.ganZhi.gan == TianGan.TIANGAN_BING && it.info.ganZhi.zhi == DiZhi.DIZHI_WU
        }
        val guiMao = report.daYunList.first {
            it.info.ganZhi.gan == TianGan.TIANGAN_GUI && it.info.ganZhi.zhi == DiZhi.DIZHI_MOU
        }
        assertTrue(yiSi.result.level.ordinal <= FortuneLevel.FLAT.ordinal)
        assertTrue(bingWu.result.loadRatio >= yiSi.result.loadRatio)
        assertTrue(guiMao.result.level.ordinal >= FortuneLevel.SLIGHT_LOSS.ordinal)

        val all = report.daYunList.flatMap { it.liuNianList }
        val fire = all.filter { isFireEarth(it.ganZhi) }
        val metal = all.filter { isMetalWater(it.ganZhi) }
        assertTrue(fire.map { it.result.loadRatio }.average() > metal.map { it.result.loadRatio }.average())
    }

    private fun assertCommon(report: DaYunWealthReport) {
        assertEquals(8, report.daYunList.size)
        report.daYunList.forEach { row ->
            assertEquals(10, row.liuNianList.size)
            assertTrue(row.liuNianList.zipWithNext().all { (a, b) -> b.year == a.year + 1 && b.age == a.age + 1 })
            (listOf(row.result) + row.liuNianList.map { it.result }).forEach { result ->
                assertTrue(result.loadRatio in 0f..1f)
            }
        }
        val gain = setOf(FortuneLevel.GREAT_GAIN, FortuneLevel.GAIN)
        val loss = setOf(FortuneLevel.SLIGHT_LOSS, FortuneLevel.LOSS, FortuneLevel.GREAT_LOSS)
        assertTrue(report.bestYears.all { year ->
            report.daYunList.flatMap { it.liuNianList }.any { it.year == year && it.result.level in gain }
        })
        assertTrue(report.worstYears.all { year ->
            report.daYunList.flatMap { it.liuNianList }.any { it.year == year && it.result.level in loss }
        })
    }

    private fun assertGuards(report: DaYunWealthReport) {
        val years = report.daYunList.flatMap { it.liuNianList }
        assertEquals(80, years.size)
        val all = report.daYunList.map { it.result } + years.map { it.result }
        all.forEach { result -> assertTrue(result.loadRatio in 0f..1f) }
        val gain = all.count { it.level == FortuneLevel.GAIN || it.level == FortuneLevel.GREAT_GAIN }
        assertTrue("发财占比应≤40%，实际$gain/${all.size}", gain * 5 <= all.size * 2)
        val great = all.count { it.level == FortuneLevel.GREAT_GAIN }
        assertTrue("大发财占比应<10%，实际$great/${all.size}", great * 10 < all.size)
        if (report.baseLevelLabel == "求财辛苦" || report.baseLevelLabel == "财多身弱") {
            val rich = report.daYunList.count {
                it.result.level == FortuneLevel.GAIN || it.result.level == FortuneLevel.GREAT_GAIN
            }
            assertTrue("原局${report.baseLevelLabel}时发财运应<5，实际$rich", rich < 5)
        }
    }

    private fun isFireEarth(gz: GanZhi): Boolean {
        val fireEarth = listOf(WuXing.WUXING_HUO, WuXing.WUXING_TU)
        return BaziFormatter.getTianGanWuxing(gz.gan) in fireEarth || mainElement(gz.zhi) in fireEarth
    }

    private fun isMetalWater(gz: GanZhi): Boolean {
        val metalWater = listOf(WuXing.WUXING_JIN, WuXing.WUXING_SHUI)
        return BaziFormatter.getTianGanWuxing(gz.gan) in metalWater || mainElement(gz.zhi) in metalWater
    }

    private fun mainElement(zhi: DiZhi): WuXing {
        return BaziFormatter.getTianGanWuxing(DiZhiUtil().getCanggan(zhi).first())
    }

    private fun dayun(gan: TianGan, zhi: DiZhi, year: Int, order: Int): DaYunInfo {
        val age = 3 + (order - 1) * 10
        return DaYunInfo(GanZhi(gan, zhi), age, age + 9, year, order)
    }

    private fun chart(pillars: String, strength: DayMasterStrength): BaziData {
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
        data.dayMasterStrength = strength
        data.birthDateYear = 1987
        data.daYunStartYear = 3
        data.daYunFirstYear = 1990
        return data
    }

    private fun strength(
        level: StrengthLevel,
        wuxing: WuXing,
        help: Float,
        drain: Float,
        ratio: Float,
        deDi: Float,
        deShi: Float
    ): DayMasterStrength {
        return DayMasterStrength(
            wuxing = wuxing,
            level = level,
            deLing = false,
            deLingScore = 0f,
            rootCount = 1,
            deDiScore = deDi,
            deShiScore = deShi,
            helpScore = help,
            drainScore = drain,
            ratio = ratio
        )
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
