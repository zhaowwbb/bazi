package com.rick.bazi.util

import com.rick.bazi.data.DiZhi
import com.rick.bazi.data.TianGan
import com.rick.bazi.data.WuXing
import com.rick.bazi.model.StrengthLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HazardAnalyzerTest {

    @Test
    fun bingWuZhuanWangHasNoGuanShaAttack() {
        val input = fixture(
            pillars = listOf(gz(TG.BING, DZ.WU), gz(TG.BING, DZ.WU), gz(TG.BING, DZ.WU), gz(TG.JIA, DZ.WU)),
            day = TG.BING,
            help = 52f, drain = 8f, ratio = 0.867f, deCount = 3,
            level = StrengthLevel.ZHUAN_WANG,
            yong = WuXing.WUXING_MU, xi = WuXing.WUXING_HUO,
            ji = listOf(WuXing.WUXING_JIN, WuXing.WUXING_SHUI),
            cai = 0f, guan = 0f, shi = 2f, bijie = 40f, yin = 10f,
            qiYunAge = 3
        )
        val report = HazardAnalyzer.analyze(input)
        assertCommon(input, report)
        assertFalse(hasType(report, HazardType.A1_GUAN_SHA_GONG_SHEN))
    }

    @Test
    fun guiShuiWeakShowsGuanShaAttack() {
        val input = fixture(
            pillars = listOf(gz(TG.JIA, DZ.WU), gz(TG.DING, DZ.MOU), gz(TG.GUI, DZ.CHOU), gz(TG.BING, DZ.CHEN)),
            day = TG.GUI,
            help = 3.3f, drain = 55.3f, ratio = 0.056f, deCount = 0,
            level = StrengthLevel.WEAK,
            yong = WuXing.WUXING_JIN, xi = WuXing.WUXING_SHUI,
            ji = listOf(WuXing.WUXING_MU, WuXing.WUXING_HUO, WuXing.WUXING_TU),
            cai = 14.5f, guan = 22f, shi = 18.8f, bijie = 3.3f, yin = 0f,
            qiYunAge = 4
        )
        val report = HazardAnalyzer.analyze(input)
        assertCommon(input, report)
        assertTrue(report.natal?.signals?.any { it.type == HazardType.A1_GUAN_SHA_GONG_SHEN } == true)
        assertFalse(report.daYun.any { node ->
            node.hit?.signals?.any { it.type == HazardType.A1_GUAN_SHA_GONG_SHEN } == true ||
                node.years.any { year -> year.hit.signals.any { it.type == HazardType.A1_GUAN_SHA_GONG_SHEN } }
        })
    }

    @Test
    fun gengJinShowsChong() {
        val input = fixture(
            pillars = listOf(gz(TG.JI, DZ.MOU), gz(TG.GUI, DZ.YOU), gz(TG.GENG, DZ.WU), gz(TG.BING, DZ.ZI)),
            day = TG.GENG,
            help = 46.25f, drain = 26.75f, ratio = 0.633f, deCount = 3,
            level = StrengthLevel.SLIGHTLY_STRONG,
            yong = WuXing.WUXING_TU, xi = WuXing.WUXING_JIN,
            ji = listOf(WuXing.WUXING_SHUI, WuXing.WUXING_MU, WuXing.WUXING_HUO),
            cai = 3f, guan = 9.75f, shi = 11f, bijie = 40f, yin = 3.75f,
            qiYunAge = 5
        )
        val report = HazardAnalyzer.analyze(input)
        assertCommon(input, report)
        assertTrue(report.natal?.signals?.any { it.type == HazardType.A6_CHONG_HAI_PO } == true)
    }

    @Test
    fun bingHuoShowsSanXing() {
        val input = fixture(
            pillars = listOf(gz(TG.REN, DZ.SHEN), gz(TG.JIA, DZ.CHEN), gz(TG.BING, DZ.YIN), gz(TG.BING, DZ.SHEN)),
            day = TG.BING,
            help = 35.25f, drain = 36.5f, ratio = 0.491f, deCount = 2,
            level = StrengthLevel.BALANCED,
            yong = WuXing.WUXING_MU, xi = WuXing.WUXING_HUO,
            ji = listOf(WuXing.WUXING_JIN, WuXing.WUXING_SHUI, WuXing.WUXING_TU),
            cai = 12f, guan = 9f, shi = 15.5f, bijie = 8.75f, yin = 26.5f,
            qiYunAge = 6
        )
        val report = HazardAnalyzer.analyze(input)
        assertCommon(input, report)
        assertTrue(hasType(report, HazardType.A5_SAN_XING))
    }

    @Test
    fun dingHuoHasNoGuanShaAttack() {
        val input = fixture(
            pillars = listOf(gz(TG.YI, DZ.MOU), gz(TG.WU, DZ.YIN), gz(TG.DING, DZ.WEI), gz(TG.GUI, DZ.MOU)),
            day = TG.DING,
            help = 61f, drain = 16.8f, ratio = 0.784f, deCount = 3,
            level = StrengthLevel.STRONG,
            yong = WuXing.WUXING_JIN, xi = WuXing.WUXING_HUO,
            ji = listOf(WuXing.WUXING_MU, WuXing.WUXING_SHUI),
            cai = 0f, guan = 3f, shi = 13.8f, bijie = 5.5f, yin = 55.5f,
            qiYunAge = 2
        )
        val report = HazardAnalyzer.analyze(input)
        assertCommon(input, report)
        assertFalse(hasType(report, HazardType.A1_GUAN_SHA_GONG_SHEN))
    }

    private fun assertCommon(input: BaziInput, report: HazardReport) {
        assertEquals(6, input.daYunList.size)
        assertEquals(60, input.daYunList.sumOf { it.liuNian.size })
        val hits = listOfNotNull(report.natal) + report.daYun.flatMap { node ->
            listOfNotNull(node.hit) + node.years.map { it.hit }
        }
        assertTrue(hits.all { it.severity >= 0.8f && it.level != CalamityLevel.JI })
        assertTrue(hits.flatMap { it.signals }.all { it.severity > 0f && it.severity <= 1.5f })
        assertEquals(6, report.daYun.size)
        report.daYun.forEach { node ->
            assertEquals(2, node.tenGod.length)
            assertEquals(node.years.map { it.year }, node.years.map { it.year }.sorted())
            if (node.level == CalamityLevel.JI) {
                assertTrue(node.hit == null)
            } else {
                assertEquals(node.level, node.hit?.level)
            }
            node.years.forEach { year ->
                assertEquals(2, year.tenGod.length)
                assertTrue(year.hit.level == CalamityLevel.MINOR_XIONG || year.hit.level == CalamityLevel.MAJOR_XIONG)
            }
        }
    }

    private fun hasType(report: HazardReport, type: HazardType): Boolean {
        if (report.natal?.signals?.any { it.type == type } == true) return true
        return report.daYun.any { node ->
            node.hit?.signals?.any { it.type == type } == true ||
                node.years.any { year -> year.hit.signals.any { it.type == type } }
        }
    }

    private fun fixture(
        pillars: List<HazardGanZhi>,
        day: TianGan,
        help: Float,
        drain: Float,
        ratio: Float,
        deCount: Int,
        level: StrengthLevel,
        yong: WuXing,
        xi: WuXing,
        ji: List<WuXing>,
        cai: Float,
        guan: Float,
        shi: Float,
        bijie: Float,
        yin: Float,
        qiYunAge: Int
    ): BaziInput {
        return BaziInput(
            pillars = pillars,
            dayMaster = day,
            help = help,
            drain = drain,
            ratio = ratio,
            deCount = deCount,
            level = level,
            yongShen = yong,
            xiShen = xi,
            jiShen = ji,
            caiScore = cai,
            guanScore = guan,
            shiScore = shi,
            biJieScore = bijie,
            yinScore = yin,
            zhiCangGan = emptyMap(),
            chongHeMap = ChongHeResult(emptyList(), emptyList(), emptyList()),
            daYunList = sixDaYun(qiYunAge),
            qiYunAge = qiYunAge
        )
    }

    private fun sixDaYun(qiYunAge: Int): List<HazardDaYun> {
        val years = liuNian(0 until 60)
        return (0 until 6).map { index ->
            val slice = years.subList(index * 10, index * 10 + 10)
            val start = qiYunAge + index * 10
            HazardDaYun(slice.first(), start, start + 9, 0, slice)
        }
    }

    private fun liuNian(range: IntRange): List<HazardGanZhi> {
        return range.map { offset ->
            HazardGanZhi(TianGan.values()[offset % 10], DiZhi.values()[offset % 12])
        }
    }

    private fun gz(gan: TianGan, zhi: DiZhi) = HazardGanZhi(gan, zhi)

    private object TG {
        val JIA = TianGan.TIANGAN_JIA
        val YI = TianGan.TIANGAN_YI
        val BING = TianGan.TIANGAN_BING
        val DING = TianGan.TIANGAN_DING
        val WU = TianGan.TIANGAN_WU
        val JI = TianGan.TIANGAN_JI
        val GENG = TianGan.TIANGAN_GENG
        val GUI = TianGan.TIANGAN_GUI
        val REN = TianGan.TIANGAN_REN
    }

    private object DZ {
        val ZI = DiZhi.DIZHI_ZI
        val CHOU = DiZhi.DIZHI_CHOU
        val YIN = DiZhi.DIZHI_YIN
        val MOU = DiZhi.DIZHI_MOU
        val CHEN = DiZhi.DIZHI_CHEN
        val WU = DiZhi.DIZHI_WU
        val WEI = DiZhi.DIZHI_WEI
        val SHEN = DiZhi.DIZHI_SHEN
        val YOU = DiZhi.DIZHI_YOU
    }
}
