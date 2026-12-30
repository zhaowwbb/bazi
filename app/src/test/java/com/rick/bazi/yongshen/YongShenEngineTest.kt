package com.rick.bazi.yongshen

import com.rick.bazi.data.BaziData
import com.rick.bazi.data.BaziGeJu
import com.rick.bazi.data.DiZhi
import com.rick.bazi.data.MALE
import com.rick.bazi.data.TianGan
import com.rick.bazi.data.WuXing
import com.rick.bazi.model.StrengthLevel
import com.rick.bazi.util.SupportRatioDayMasterCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YongShenEngineTest {
    @Test
    fun winterWood_bingRooted_promotesEarth() {
        val data = chart("丙", "申", "庚", "子", "乙", "巳", "己", "卯")
        val result = StrategyFactory.get(StrategyId.TIAOHOU_FIRST).select(data)
        assertEquals(WuXing.WUXING_TU, result.yong)
        assertTrue(WuXing.WUXING_HUO in result.xi)
        assertTrue(WuXing.WUXING_SHUI in result.ji)
        assertEquals(ShenFen.XI_SHEN, result.identities.getValue(WuXing.WUXING_HUO).fen)
        assertEquals(ShenFen.YONG_SHEN, result.identities.getValue(WuXing.WUXING_TU).fen)
        assertTrue(result.trace.any { it.contains("调候") })
        val base = SupportRatioDayMasterCalculator().calculate(data)
        val strength = result.strength!!
        assertEquals(StrengthLevel.STRONG, strength.level)
        assertEquals(base.deLingScore, strength.deLingScore)
        assertEquals(base.rootCount, strength.rootCount)
        assertEquals(base.deDiScore, strength.deDiScore)
        assertEquals(base.deShiScore, strength.deShiScore)
        assertEquals(data.gj, result.geJu)
        assertTrue(result.character.contains("用神为土"))
        assertTrue(result.careers.isNotEmpty())
        assertEquals(4, result.sixRelations.size)
    }

    @Test
    fun winterWood_noBing_usesFire() {
        val data = chart("壬", "子", "甲", "子", "乙", "卯", "辛", "亥")
        val result = StrategyFactory.get(StrategyId.TIAOHOU_FIRST).select(data)
        assertEquals(WuXing.WUXING_HUO, result.yong)
        assertTrue(WuXing.WUXING_SHUI in result.ji)
    }

    @Test
    fun winterWood_followWater() {
        val data = chart("辛", "亥", "壬", "子", "乙", "丑", "癸", "酉")
        val result = StrategyFactory.get(StrategyId.TIAOHOU_FIRST).select(data)
        assertEquals(WuXing.WUXING_SHUI, result.yong)
        assertTrue(WuXing.WUXING_HUO in result.ji)
        assertEquals(StrengthLevel.FOLLOW, result.strength?.level)
        assertEquals(BaziGeJu.GJ_NONE, result.geJu)
        assertFalse(result.character.isBlank())
    }

    @Test
    fun summerWood_waterYong_metalSource() {
        val data = chart("癸", "亥", "辛", "巳", "乙", "未", "庚", "辰")
        val result = StrategyFactory.get(StrategyId.TIAOHOU_FIRST).select(data)
        assertEquals(WuXing.WUXING_SHUI, result.yong)
        assertTrue(WuXing.WUXING_JIN in result.xi)
        assertEquals(WuXing.WUXING_JIN, result.source)
        assertTrue(WuXing.WUXING_HUO in result.ji)
        assertTrue(WuXing.WUXING_TU in result.ji)
        assertEquals(ShenFen.XI_SHEN, result.identities.getValue(WuXing.WUXING_JIN).fen)
    }

    @Test
    fun mildClimate_metalWoodClash_usesWaterBridge() {
        val data = chart("庚", "申", "甲", "辰", "乙", "卯", "甲", "申")
        val result = StrategyFactory.get(StrategyId.TIAOHOU_FIRST).select(data)
        assertEquals(WuXing.WUXING_SHUI, result.yong)
        assertTrue(result.trace.any { it.contains("进入通关") })
        assertTrue(result.trace.any { it.contains("通关神=水") })
        assertTrue(result.ji.single() == WuXing.WUXING_JIN || result.ji.single() == WuXing.WUXING_MU)
    }

    @Test
    fun earthWithoutMainRoot_doesNotBridgeWaterWithMetal() {
        val data = chart("戊", "午", "庚", "申", "癸", "卯", "壬", "子")
        val result = StrategyFactory.get(StrategyId.TIAOHOU_FIRST).select(data)
        assertTrue(result.trace.any { it.contains("无对峙可通") })
        assertTrue(result.trace.any { it.startsWith("[衰旺] 身强") })
        assertEquals(WuXing.WUXING_TU, result.yong)
        assertTrue(WuXing.WUXING_JIN in result.ji)
        assertTrue(WuXing.WUXING_SHUI in result.ji)
    }

    @Test
    fun noTiaohouNoClash_usesStrength() {
        val data = chart("庚", "申", "辛", "酉", "庚", "戌", "辛", "酉")
        val result = StrategyFactory.get(StrategyId.TIAOHOU_FIRST).select(data)
        assertTrue(result.trace.any { it.contains("进入衰旺") })
        assertEquals(WuXing.WUXING_SHUI, result.yong)
        assertTrue(result.trace.any { it.startsWith("[衰旺] 身强") })
    }

    @Test
    fun firstSatisfied_promotesSecondary() {
        val data = chart("丙", "午", "戊", "子", "乙", "巳", "甲", "寅")
        val result = StrategyFactory.get(StrategyId.TIAOHOU_FIRST).select(data)
        assertEquals(WuXing.WUXING_TU, result.yong)
        assertEquals(ShenFen.XI_SHEN, result.identities.getValue(WuXing.WUXING_HUO).fen)
    }

    @Test
    fun heBanBlocksWaterYong() {
        val data = chart("癸", "亥", "戊", "巳", "乙", "亥", "庚", "辰")
        val result = StrategyFactory.get(StrategyId.TIAOHOU_FIRST).select(data)
        assertEquals(WuXing.WUXING_SHUI, result.yong)
        assertTrue(result.blocked.any { it.startsWith("合绊") })
    }

    @Test
    fun applyUsesTheSameFieldsForBothStrategies() {
        val tiaohouChart = chart("丙", "申", "庚", "子", "乙", "巳", "己", "卯")
        val tiaohou = YongShenAlgorithms.apply(tiaohouChart, StrategyId.TIAOHOU_FIRST)
        assertEquals(StrategyId.TIAOHOU_FIRST, tiaohou.strategy)
        assertEquals(StrategyId.TIAOHOU_FIRST.name, tiaohouChart.yongShenPickMode)
        assertEquals(WuXing.WUXING_TU, tiaohouChart.yongXiJiResult.yongShen)
        assertTrue(tiaohouChart.yongShenList.isNotEmpty())
        assertTrue(tiaohouChart.tiaohouShenList.isNotEmpty())

        val legacyChart = chart("丙", "申", "庚", "子", "乙", "巳", "己", "卯")
        val legacy = YongShenAlgorithms.apply(legacyChart, StrategyId.LEGACY)
        assertEquals(StrategyId.LEGACY, legacy.strategy)
        assertEquals(StrategyId.LEGACY.name, legacyChart.yongShenPickMode)
        assertTrue(legacyChart.yongShenList.isNotEmpty())
        assertTrue(legacy.trace.isNotEmpty())
        assertEquals(legacyChart.yongXiJiResult.yongShen, legacy.yong)
        assertEquals(legacyChart.dayMasterStrength.level, legacy.strength?.level)
        assertEquals(legacyChart.gj, legacy.geJu)
        assertFalse(legacy.character.isBlank())
        assertEquals(4, legacy.sixRelations.size)
    }

    private fun chart(
        yearGan: String,
        yearZhi: String,
        monthGan: String,
        monthZhi: String,
        dayGan: String,
        dayZhi: String,
        hourGan: String,
        hourZhi: String
    ): BaziData {
        val data = BaziData(gender = MALE)
        data.yearTiangan = stem(yearGan)
        data.yearDizhi = branch(yearZhi)
        data.monthTiangan = stem(monthGan)
        data.monthDizhi = branch(monthZhi)
        data.dayTiangan = stem(dayGan)
        data.dayDizhi = branch(dayZhi)
        data.hourTiangan = stem(hourGan)
        data.hourDizhi = branch(hourZhi)
        return data
    }

    private fun stem(text: String): TianGan = when (text) {
        "甲" -> TianGan.TIANGAN_JIA
        "乙" -> TianGan.TIANGAN_YI
        "丙" -> TianGan.TIANGAN_BING
        "丁" -> TianGan.TIANGAN_DING
        "戊" -> TianGan.TIANGAN_WU
        "己" -> TianGan.TIANGAN_JI
        "庚" -> TianGan.TIANGAN_GENG
        "辛" -> TianGan.TIANGAN_XIN
        "壬" -> TianGan.TIANGAN_REN
        "癸" -> TianGan.TIANGAN_GUI
        else -> error(text)
    }

    private fun branch(text: String): DiZhi = when (text) {
        "子" -> DiZhi.DIZHI_ZI
        "丑" -> DiZhi.DIZHI_CHOU
        "寅" -> DiZhi.DIZHI_YIN
        "卯" -> DiZhi.DIZHI_MOU
        "辰" -> DiZhi.DIZHI_CHEN
        "巳" -> DiZhi.DIZHI_SI
        "午" -> DiZhi.DIZHI_WU
        "未" -> DiZhi.DIZHI_WEI
        "申" -> DiZhi.DIZHI_SHEN
        "酉" -> DiZhi.DIZHI_YOU
        "戌" -> DiZhi.DIZHI_XU
        "亥" -> DiZhi.DIZHI_HAI
        else -> error(text)
    }
}
