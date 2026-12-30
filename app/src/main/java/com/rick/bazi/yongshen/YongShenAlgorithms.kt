package com.rick.bazi.yongshen

import com.rick.bazi.data.BaziData
import com.rick.bazi.data.WuXing
import com.rick.bazi.model.YongXiJiResult
import com.rick.bazi.util.BaziFormatter.getShiShenListByWuXingList
import com.rick.bazi.util.BaziFormatter.getShiShenSetByWuXingSet
import com.rick.bazi.util.WuXingExt
import com.rick.bazi.util.determineYongXiJi
import com.rick.bazi.util.updateBaziDataWithYongXiJi

object YongShenAlgorithms {
    fun apply(data: BaziData, id: StrategyId): YongShenResult {
        val result = when (id) {
            StrategyId.TIAOHOU_FIRST -> applyTiaohou(data)
            else -> applyLegacy(data)
        }
        data.yongShenPickMode = id.name
        data.yongShenResult = result
        return result
    }

    private fun applyLegacy(data: BaziData): YongShenResult {
        val old = determineYongXiJi(
            data = data,
            weights = data.weights,
            strengthLevel = data.dayMasterStrength.level,
            dayMasterPercent = data.dayMasterWeightPercent
        )
        updateBaziDataWithYongXiJi(data, old)
        val xi = listOfNotNull(old.xiShen).filter { it != old.yongShen }
        val ji = old.jiShenList.filter { it != old.yongShen && it !in xi }
        val named = setOf(old.yongShen) + xi + ji
        return YongShenResult(
            strategy = StrategyId.LEGACY,
            yong = old.yongShen,
            xi = xi,
            xian = WuXing.entries.filter { it !in named },
            ji = ji,
            identities = identities(old.yongShen, xi, ji, setOf("衰旺喜")),
            source = old.xiShen,
            blocked = emptyList(),
            trace = listOf(old.yongShenReason)
        ).let { YongShenPortrait.attach(data, it, null) }
    }

    private fun applyTiaohou(data: BaziData): YongShenResult {
        val picked = StrategyFactory.get(StrategyId.TIAOHOU_FIRST).select(data)
        val day = data.dayTiangan
        val yong = listOfNotNull(picked.yong)
        data.yongShenList = getShiShenListByWuXingList(yong, day)
        data.xiyongShenSet = getShiShenSetByWuXingSet(picked.xi.toSet(), day)
        val protectedGods = data.yongShenList.toSet() + data.xiyongShenSet
        data.jiShenList = getShiShenListByWuXingList(picked.ji, day).filterNot { it in protectedGods }
        val hitTiaohou = picked.trace.any { it.startsWith("[调候] 命中") }
        val hitTongGuan = picked.trace.any { it.contains("通关神") }
        data.tiaohouShenList = if (hitTiaohou) getShiShenListByWuXingList(yong, day) else emptyList()
        data.tongguanShenList = if (hitTongGuan) getShiShenListByWuXingList(yong, day) else emptyList()
        val yongWx = picked.yong ?: data.dayMasterStrength.wuxing
        data.yongXiJiResult = YongXiJiResult(
            yongShen = yongWx,
            yongShenName = WuXingExt.getWuXingText(yongWx),
            yongShenReason = picked.trace.joinToString("\n"),
            xiShen = picked.xi.firstOrNull(),
            xiShenName = picked.xi.joinToString("、") { WuXingExt.getWuXingText(it) },
            jiShenList = picked.ji,
            jiShenNames = picked.ji.map { WuXingExt.getWuXingText(it) },
            tiaoHouShen = if (hitTiaohou) yongWx else null,
            tongGuanShen = if (hitTongGuan) yongWx else null,
            dayMasterPercent = data.dayMasterWeightPercent,
            strengthLevel = data.dayMasterStrength.level,
            patternType = data.yongXiJiResult.patternType
        )
        return picked
    }

    private fun identities(
        yong: WuXing,
        xi: List<WuXing>,
        ji: List<WuXing>,
        yongTags: Set<String>
    ): Map<WuXing, ShenIdentity> {
        val map = mutableMapOf<WuXing, ShenIdentity>()
        map[yong] = ShenIdentity(yong, ShenFen.YONG_SHEN, yongTags)
        xi.forEach { map[it] = ShenIdentity(it, ShenFen.XI_SHEN) }
        ji.forEach { if (it !in map) map[it] = ShenIdentity(it, ShenFen.JI_SHEN) }
        WuXing.entries
            .filter { it !in map }
            .forEach { map[it] = ShenIdentity(it, ShenFen.XIAN_SHEN) }
        return map
    }
}
