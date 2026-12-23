package com.rick.bazi.util

import com.rick.bazi.data.BaziData
import com.rick.bazi.data.ShiShen
import com.rick.bazi.model.DayMasterStrength
import com.rick.bazi.model.StrengthLevel
import com.rick.bazi.util.BaziFormatter.getTianGanWuxing

class SupportRatioDayMasterCalculator : DayMasterStrengthCalculator {
    override fun calculate(data: BaziData): DayMasterStrength {
        val dayTg = data.dayTiangan
        val shiShenUtil = ShiShenUtil()
        val diZhiUtil = DiZhiUtil()
        val branches = listOf(
            Triple(data.yearDizhi, 5f, false),
            Triple(data.monthDizhi, 10f, true),
            Triple(data.dayDizhi, 12f, false),
            Triple(data.hourDizhi, 8f, false)
        )

        val monthMain = diZhiUtil.getCanggan(data.monthDizhi)
            .firstOrNull()
            ?.let { shiShenUtil.getShiShen(it, dayTg) }
        val deLingScore = if (monthMain == null) 0f else lingHelp(monthMain)
        var drain = if (monthMain == null) 0f else lingDrain(monthMain)

        var deDi = 0f
        var rootCount = 0
        branches.forEachIndexed { index, (dz, base, isMonth) ->
            val clash = branches.indices.any { other ->
                other != index && diZhiUtil.isDiZhiChong(dz, branches[other].first)
            }
            val factor = if (clash) 0.5f else 1f
            diZhiUtil.getCanggan(dz).forEachIndexed { qi, tg ->
                val layer = when (qi) {
                    0 -> 1f
                    1 -> 0.5f
                    else -> 0.25f
                }
                val shiShen = shiShenUtil.getShiShen(tg, dayTg)
                if (isHelp(shiShen)) {
                    val yinFactor = if (isYin(shiShen)) 0.8f else 1f
                    deDi += base * layer * yinFactor * factor
                    rootCount++
                } else if (!(isMonth && qi == 0)) {
                    drain += base * layer * factor
                }
            }
        }
        deDi = minOf(deDi, 35f)

        var deShi = 0f
        listOf(
            data.monthTiangan to 8f,
            data.hourTiangan to 8f,
            data.yearTiangan to 4f
        ).forEach { (tg, base) ->
            val shiShen = shiShenUtil.getShiShen(tg, dayTg)
            if (isHelp(shiShen)) {
                deShi += if (isYin(shiShen)) base * 0.75f else base
            } else {
                drain += base
            }
        }
        deShi = minOf(deShi, 25f)

        val help = deLingScore + deDi + deShi
        val ratio = if (help + drain == 0f) 0f else help / (help + drain)
        val deLingGot = deLingScore > 0f
        val deDiGot = deDi >= 5f
        val deShiGot = deShi > 0f
        val deCount = listOf(deLingGot, deDiGot, deShiGot).count { it }
        val level = when {
            deCount == 3 && ratio >= 0.85f && drain <= 12f ->
                StrengthLevel.ZHUAN_WANG
            deCount == 0 && drain > 0f ->
                StrengthLevel.FOLLOW
            deCount == 3 || (deCount >= 2 && ratio >= 0.65f) ->
                StrengthLevel.STRONG
            ratio >= 0.55f ->
                StrengthLevel.SLIGHTLY_STRONG
            ratio >= 0.45f ->
                StrengthLevel.BALANCED
            deCount >= 1 && ratio >= 0.35f ->
                StrengthLevel.SLIGHTLY_WEAK
            else ->
                StrengthLevel.WEAK
        }

        val dayWx = getTianGanWuxing(dayTg)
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
            deDiScore = deDi,
            deShiScore = deShi,
            helpScore = help,
            drainScore = drain,
            ratio = ratio
        )
    }

    private fun isBiJie(shiShen: ShiShen): Boolean {
        return shiShen == ShiShen.SHISHEN_BI_JIAN || shiShen == ShiShen.SHISHEN_JIE_CAI
    }

    private fun isYin(shiShen: ShiShen): Boolean {
        return shiShen == ShiShen.SHISHEN_ZHENG_YIN || shiShen == ShiShen.SHISHEN_PIAN_YIN
    }

    private fun isHelp(shiShen: ShiShen): Boolean {
        return isBiJie(shiShen) || isYin(shiShen)
    }

    private fun lingHelp(shiShen: ShiShen): Float {
        return when {
            isBiJie(shiShen) -> 40f
            isYin(shiShen) -> 32f
            else -> 0f
        }
    }

    private fun lingDrain(shiShen: ShiShen): Float {
        return when (shiShen) {
            ShiShen.SHISHEN_SHI_SHEN, ShiShen.SHISHEN_SHANG_GUAN -> 28f
            ShiShen.SHISHEN_ZHENG_CAI, ShiShen.SHISHEN_PIAN_CAI -> 32f
            ShiShen.SHISHEN_ZHENG_GUAN, ShiShen.SHISHEN_QI_SHA -> 40f
            else -> 0f
        }
    }
}
