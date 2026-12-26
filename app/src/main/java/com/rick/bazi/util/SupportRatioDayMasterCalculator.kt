package com.rick.bazi.util

import com.rick.bazi.data.BaziData
import com.rick.bazi.data.DiZhi
import com.rick.bazi.data.ShiShen
import com.rick.bazi.data.TianGan
import com.rick.bazi.data.WuXing
import com.rick.bazi.model.DayMasterStrength
import com.rick.bazi.model.RootInfo
import com.rick.bazi.model.RootType
import com.rick.bazi.model.StrengthConfig
import com.rick.bazi.model.StrengthLevel
import com.rick.bazi.model.TianGanResult
import com.rick.bazi.util.BaziFormatter.getDiZhiMainElement
import com.rick.bazi.util.BaziFormatter.getTianGanWuxing

class SupportRatioDayMasterCalculator(
    private val config: StrengthConfig = StrengthConfig()
) : DayMasterStrengthCalculator {
    private val shiShenUtil = ShiShenUtil()
    private val diZhiUtil = DiZhiUtil()
    private val tianGanUtil = TianGanUtil()

    override fun calculate(data: BaziData): DayMasterStrength {
        val dayTg = data.dayTiangan
        val dayWx = getTianGanWuxing(dayTg)
        val branches = listOf(data.yearDizhi, data.monthDizhi, data.dayDizhi, data.hourDizhi)
        val monthCang = diZhiUtil.getCanggan(branches[1])
        val monthMain = shiShenUtil.getShiShen(monthCang[0], dayTg)
        val monthMainHelps = isHelp(monthMain)
        val deLingScore = deLingScore(monthMain)
        val lingBoost = monthLingBoost(monthMain)
        val tally = Tally()
        addDeLing(tally, monthMain, deLingScore)

        var rootCount = 0
        branches.forEachIndexed { index, dz ->
            val cangGan = diZhiUtil.getCanggan(dz)
            if (isHelp(shiShenUtil.getShiShen(cangGan[0], dayTg))) rootCount++
            cangGan.forEachIndexed { qi, tg ->
                if (index == 1 && qi == 0 && monthMainHelps) return@forEachIndexed
                var raw = config.diZhiBase * cangganRatio(dz, qi)
                if (index == 1) raw *= lingBoost
                tally.add(shiShenUtil.getShiShen(tg, dayTg), raw, toDi = true)
            }
        }

        listOf(0 to data.yearTiangan, 1 to data.monthTiangan, 3 to data.hourTiangan).forEach { (pillar, tg) ->
            val result = stemResult(data, branches, tg, pillar)
            tally.add(result.shiShen, result.finalScore, toDi = false)
        }

        val help = deLingScore + tally.deDiHelp + tally.deShiHelp
        val drain = tally.drain
        val ratio = if (help + drain == 0f) 0f else help / (help + drain)
        val deCount = listOf(deLingScore > 0f, tally.deDiHelp >= 5f, tally.deShiHelp > 0f).count { it }
        val level = if (isZhuanWangPattern(tally, help + drain)) {
            StrengthLevel.ZHUAN_WANG
        } else {
            judgeLevel(deCount, ratio, drain)
        }
        val totalWeight = data.weights.values.sum()
        if (totalWeight > 0f) {
            data.dayMasterWeightPercent = (data.weights[dayWx] ?: 0f) / totalWeight * 100f
        }
        return DayMasterStrength(
            wuxing = dayWx,
            level = level,
            deLing = deLingScore > 0f,
            deLingScore = deLingScore,
            rootCount = rootCount,
            deDiScore = tally.deDiHelp,
            deShiScore = tally.deShiHelp,
            helpScore = help,
            drainScore = drain,
            ratio = ratio
        )
    }

    internal fun stemScore(data: BaziData, tg: TianGan, pillar: Int): Float {
        val branches = listOf(data.yearDizhi, data.monthDizhi, data.dayDizhi, data.hourDizhi)
        return stemResult(data, branches, tg, pillar).finalScore
    }

    private fun stemResult(
        data: BaziData,
        branches: List<DiZhi>,
        tg: TianGan,
        pillar: Int
    ): TianGanResult {
        val element = getTianGanWuxing(tg)
        val seat = sittingRoot(branches[pillar], pillar, element)
        val distantMain = branches.indices.filter { index ->
            index != pillar && !isTreasury(branches[index]) && hasQi(branches[index], element, 0)
        }
        val hasRoot = seat != null || distantMain.isNotEmpty()
        val primary = if (hasRoot) config.rootMainCoef else config.rootNoneCoef
        val hasSecond = distantMain.isNotEmpty() && (seat != null || distantMain.size >= 2)
        var score = config.tianGanBase * minOf(config.rootCoefCap, primary)
        if (hasSecond) score += config.tianGanBase * config.secondRootBonus
        val rootIndex = seat?.index ?: distantMain.firstOrNull()
        if (rootIndex != null && isChong(branches, rootIndex)) score *= config.chongFactor
        if (rootIndex != null && isHeHua(branches, rootIndex)) score *= config.heHuaFactor
        val heZou = !hasRoot && listOf(
            0 to data.yearTiangan,
            1 to data.monthTiangan,
            2 to data.dayTiangan,
            3 to data.hourTiangan
        ).any { (otherPillar, otherTg) ->
            otherPillar != pillar &&
                tianGanUtil.isTianGanHe(tg, otherTg) &&
                !stemHasRoot(branches, otherTg, otherPillar)
        }
        if (heZou) score *= config.tgHeZouFactor
        val best = when {
            seat != null -> RootInfo(matchedStem(branches[pillar], element), seat.type, pillar, config.tianGanBase, score)
            distantMain.isNotEmpty() -> RootInfo(
                matchedStem(branches[distantMain.first()], element),
                RootType.MAIN_QI,
                distantMain.first(),
                config.tianGanBase,
                score
            )
            else -> null
        }
        return TianGanResult(
            tg,
            shiShenUtil.getShiShen(tg, data.dayTiangan),
            best,
            if (hasSecond) best else null,
            heZou,
            score
        )
    }

    private fun stemHasRoot(branches: List<DiZhi>, tg: TianGan, pillar: Int): Boolean {
        val element = getTianGanWuxing(tg)
        if (sittingRoot(branches[pillar], pillar, element) != null) return true
        return branches.indices.any { index ->
            index != pillar && !isTreasury(branches[index]) && hasQi(branches[index], element, 0)
        }
    }

    private fun sittingRoot(dz: DiZhi, index: Int, element: WuXing): SittingRoot? {
        val qis = matchingQi(dz, element)
        if (qis.isEmpty()) return null
        val coef = when {
            isTreasury(dz) -> config.rootKuCoef
            0 in qis -> config.rootMainCoef
            1 in qis -> config.rootMiddleCoef
            else -> config.rootKuCoef
        }
        val type = when {
            isTreasury(dz) -> RootType.REMAINDER_QI
            0 in qis -> RootType.MAIN_QI
            1 in qis -> RootType.MIDDLE_QI
            else -> RootType.REMAINDER_QI
        }
        return SittingRoot(coef, type, index)
    }

    private fun matchingQi(dz: DiZhi, element: WuXing): List<Int> {
        return diZhiUtil.getCanggan(dz).mapIndexedNotNull { qi, tg ->
            if (getTianGanWuxing(tg) == element) qi else null
        }
    }

    private fun hasQi(dz: DiZhi, element: WuXing, qi: Int): Boolean {
        val cangGan = diZhiUtil.getCanggan(dz)
        return qi < cangGan.size && getTianGanWuxing(cangGan[qi]) == element
    }

    private fun matchedStem(dz: DiZhi, element: WuXing): TianGan {
        return diZhiUtil.getCanggan(dz).first { getTianGanWuxing(it) == element }
    }

    private fun isChong(branches: List<DiZhi>, index: Int): Boolean {
        return branches.indices.any { other ->
            other != index && diZhiUtil.isDiZhiChong(branches[index], branches[other])
        }
    }

    private fun isHeHua(branches: List<DiZhi>, index: Int): Boolean {
        val monthWx = getDiZhiMainElement(branches[1])
        val selfWx = getDiZhiMainElement(branches[index])
        return branches.indices.any { other ->
            other != index && diZhiUtil.isDiZhi6He(branches[index], branches[other]) &&
                diZhiUtil.get6HeWuXingByDiZhi(branches[index]) == monthWx &&
                selfWx != monthWx
        }
    }

    private fun deLingScore(monthMain: ShiShen): Float {
        if (isBiJie(monthMain)) return config.deLingBiJie
        if (isYin(monthMain)) return config.deLingYin
        return 0f
    }

    private fun addDeLing(tally: Tally, monthMain: ShiShen, deLingScore: Float) {
        if (deLingScore == 0f) return
        val bucket = if (isBiJie(monthMain)) ShiShen.SHISHEN_BI_JIAN else ShiShen.SHISHEN_ZHENG_YIN
        tally.add(bucket, deLingScore, toDi = false, countShi = false)
    }

    private fun monthLingBoost(monthMain: ShiShen): Float {
        return when {
            isBiJie(monthMain) -> config.lingDangLing
            isYin(monthMain) -> config.lingSheng
            else -> config.lingShiLing
        }
    }

    private fun isZhuanWangPattern(tally: Tally, total: Float): Boolean {
        if (total <= 0f) return false
        val support = (tally.bijie + tally.yin) / total
        val cai = tally.cai / total
        val guan = tally.guan / total
        return support >= config.zhuanWangSupportShare &&
            cai <= config.zhuanWangCaiMax &&
            guan <= config.zhuanWangGuanMax
    }

    private fun judgeLevel(deCount: Int, ratio: Float, drain: Float): StrengthLevel {
        return when {
            deCount == 3 && ratio >= config.rZhuanWang && drain <= config.drainFollowMax ->
                StrengthLevel.ZHUAN_WANG
            deCount == 0 && drain > 0f ->
                StrengthLevel.FOLLOW
            deCount >= 2 && ratio >= config.rStrong ->
                StrengthLevel.STRONG
            ratio >= config.rSlightlyStrong ->
                StrengthLevel.SLIGHTLY_STRONG
            ratio >= config.rBalanced ->
                StrengthLevel.BALANCED
            deCount >= 1 && ratio >= config.rSlightlyWeak ->
                StrengthLevel.SLIGHTLY_WEAK
            else ->
                StrengthLevel.WEAK
        }
    }

    private fun cangganRatio(dz: DiZhi, qi: Int): Float {
        if (qi == 0 && isPureQi(dz)) return 1f
        return when (qi) {
            0 -> config.cangMain
            1 -> config.cangMiddle
            else -> config.cangRemainder
        }
    }

    private fun isPureQi(dz: DiZhi): Boolean {
        return dz == DiZhi.DIZHI_ZI || dz == DiZhi.DIZHI_MOU || dz == DiZhi.DIZHI_YOU
    }

    private fun isTreasury(dz: DiZhi): Boolean = dz in TREASURY

    private fun isBiJie(shiShen: ShiShen): Boolean {
        return shiShen == ShiShen.SHISHEN_BI_JIAN || shiShen == ShiShen.SHISHEN_JIE_CAI
    }

    private fun isYin(shiShen: ShiShen): Boolean {
        return shiShen == ShiShen.SHISHEN_ZHENG_YIN || shiShen == ShiShen.SHISHEN_PIAN_YIN
    }

    private fun isHelp(shiShen: ShiShen): Boolean = isBiJie(shiShen) || isYin(shiShen)

    private class Tally {
        var drain = 0f
        var deDiHelp = 0f
        var deShiHelp = 0f
        var bijie = 0f
        var yin = 0f
        var cai = 0f
        var guan = 0f

        fun add(shiShen: ShiShen, score: Float, toDi: Boolean, countShi: Boolean = true) {
            when (shiShen) {
                ShiShen.SHISHEN_BI_JIAN, ShiShen.SHISHEN_JIE_CAI -> {
                    bijie += score
                    if (toDi) deDiHelp += score else if (countShi) deShiHelp += score
                }
                ShiShen.SHISHEN_ZHENG_YIN, ShiShen.SHISHEN_PIAN_YIN -> {
                    yin += score
                    if (toDi) deDiHelp += score else if (countShi) deShiHelp += score
                }
                ShiShen.SHISHEN_ZHENG_CAI, ShiShen.SHISHEN_PIAN_CAI -> {
                    cai += score
                    drain += score
                }
                ShiShen.SHISHEN_ZHENG_GUAN, ShiShen.SHISHEN_QI_SHA -> {
                    guan += score
                    drain += score
                }
                else -> drain += score
            }
        }
    }

    private data class SittingRoot(val coef: Float, val type: RootType, val index: Int = -1)

    companion object {
        private val TREASURY = setOf(
            DiZhi.DIZHI_CHEN,
            DiZhi.DIZHI_XU,
            DiZhi.DIZHI_CHOU,
            DiZhi.DIZHI_WEI
        )
    }
}
