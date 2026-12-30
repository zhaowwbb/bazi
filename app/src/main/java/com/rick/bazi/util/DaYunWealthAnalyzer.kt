package com.rick.bazi.util

import com.rick.bazi.data.BaziData
import com.rick.bazi.data.DiZhi
import com.rick.bazi.data.TianGan
import com.rick.bazi.data.WuXing
import com.rick.bazi.model.StrengthLevel
import com.rick.bazi.util.BaziFormatter.convertDizhiToChar
import com.rick.bazi.util.BaziFormatter.convertTianganToChar
import com.rick.bazi.util.BaziFormatter.getTianGanWuxing

data class GanZhi(val gan: TianGan, val zhi: DiZhi)

data class DaYunInfo(
    val ganZhi: GanZhi,
    val startAge: Int,
    val endAge: Int,
    val startYear: Int,
    val order: Int
)

enum class FortuneLevel {
    GREAT_GAIN,
    GAIN,
    SLIGHT_GAIN,
    FLAT,
    SLIGHT_LOSS,
    LOSS,
    GREAT_LOSS
}

enum class WealthTrigger {
    CAI_GAN_TOU,
    CAI_ZHI_GEN,
    SHI_SHENG_CAI,
    GUAN_HU_CAI,
    YIN_SHENG_SHEN,
    CAI_RU_KU,
    CAI_HE_RU,
    CHONG_KU_DE_CAI,
    BI_JIE_DUO_CAI,
    CAI_BEI_CHONG,
    CAI_BEI_HE_HUA,
    CAI_DUO_SHEN_RUO,
    CAI_HUAI_YIN,
    YONG_SHEN_BEI_DUO
}

data class FortuneResult(
    val level: FortuneLevel,
    val score: Float,
    val loadRatio: Float,
    val usable: Float,
    val pressure: Float,
    val capacity: Float,
    val caiScore: Float,
    val sourceScore: Float,
    val bijieScore: Float,
    val triggers: List<WealthTrigger>,
    val reasons: List<String>,
    val amountHint: String,
    val advice: String
)

data class LiuNianWealth(
    val year: Int,
    val age: Int,
    val ganZhi: GanZhi,
    val result: FortuneResult
)

data class DaYunWealth(
    val info: DaYunInfo,
    val result: FortuneResult,
    val liuNianList: List<LiuNianWealth>
)

private data class FortuneEval(
    val ratio: Float,
    val baseRatio: Float,
    val delta: Float,
    val parts: WealthFortuneAnalyzer.WealthParts,
    val usable: Float,
    val pressure: Float,
    val bias: Float
)

data class DaYunWealthReport(
    val baseCapacity: Float,
    val baseLevelLabel: String,
    val daYunList: List<DaYunWealth>,
    val bestYears: List<Int>,
    val worstYears: List<Int>,
    val wealthDaYun: List<GanZhi>,
    val lossDaYun: List<GanZhi>
)

class DaYunWealthAnalyzer(
    private val fortune: WealthFortuneAnalyzer = WealthFortuneAnalyzer()
) {
    private val diZhiUtil = DiZhiUtil()

    fun analyzeDaYun(data: BaziData, daYunList: List<DaYunInfo>): DaYunWealthReport {
        val base = fortune.buildBaseParts(data).parts
        val level = data.dayMasterStrength.level
        val baseReport = fortune.analyze(data)
        val baseRatio = baseReport.fortuneRatio
        val rows = daYunList.map { dy ->
            val dayunEval = evalFortune(base, baseRatio, data, dy.ganZhi, null)
            val years = (0 until 10).map { offset ->
                val year = dy.startYear + offset
                val gz = yearToGanZhi(year)
                LiuNianWealth(
                    year,
                    dy.startAge + offset,
                    gz,
                    toResult(evalFortune(base, baseRatio, data, dy.ganZhi, gz), data, false)
                )
            }
            DaYunWealth(dy, toResult(dayunEval, data, true), years)
        }
        val years = rows.flatMap { it.liuNianList }
        return DaYunWealthReport(
            baseCapacity = fortune.capacityOf(level),
            baseLevelLabel = baseReport.levelLabel,
            daYunList = rows,
            bestYears = years.filter { it.result.level == FortuneLevel.GREAT_GAIN || it.result.level == FortuneLevel.GAIN }.map { it.year },
            worstYears = years.filter { it.result.level == FortuneLevel.SLIGHT_LOSS || it.result.level == FortuneLevel.LOSS || it.result.level == FortuneLevel.GREAT_LOSS }.map { it.year },
            wealthDaYun = rows.filter { it.result.level == FortuneLevel.GREAT_GAIN || it.result.level == FortuneLevel.GAIN }.map { it.info.ganZhi },
            lossDaYun = rows.filter { it.result.level == FortuneLevel.GREAT_LOSS || it.result.level == FortuneLevel.LOSS }.map { it.info.ganZhi }
        )
    }

    fun eightDaYun(data: BaziData): List<DaYunInfo> {
        val util = DaYunUtil()
        val startYear = when {
            data.daYunFirstYear > 0 -> data.daYunFirstYear
            data.birthDateYear > 0 -> data.birthDateYear + data.daYunStartYear
            else -> 1984
        }
        val startAge = if (data.birthDateYear > 0) startYear - data.birthDateYear else data.daYunStartYear
        return (0 until 8).map { index ->
            val gz = util.getDaYun(index + 1, data)
            val age = startAge + index * 10
            DaYunInfo(GanZhi(gz.tg, gz.dz), age, age + 9, startYear + index * 10, index + 1)
        }
    }

    private fun evalFortune(
        base: WealthFortuneAnalyzer.WealthParts,
        baseRatio: Float,
        data: BaziData,
        dy: GanZhi?,
        ly: GanZhi?
    ): FortuneEval {
        val parts = base.copy()
        dy?.let { fortune.applyGanZhi(parts, it.gan, it.zhi, data) }
        ly?.let { fortune.applyGanZhi(parts, it.gan, it.zhi, data) }
        val level = data.dayMasterStrength.level
        val capacity = fortune.capacityOf(level)
        val usable = parts.cai * capacity + parts.source * 0.5f
        val weakWealth = if (fortune.isWeak(level)) parts.cai * 0.5f else 0f
        var pressure = parts.bijie * fortune.robFactorOf(level) + parts.guan * 0.3f + weakWealth
        val strong = level == StrengthLevel.STRONG || level == StrengthLevel.SLIGHTLY_STRONG
        val robRatio = if (parts.cai > 0f) parts.bijie / parts.cai else 0f
        val robHit = robRatio > if (strong) 2f else 1.2f
        val caiDuoShenRuo = parts.cai > 0f && parts.cai > data.dayMasterStrength.helpScore *
            (if (fortune.isWeak(level)) 0.35f else 0.5f)
        if (robHit) pressure += parts.bijie * 0.3f
        if (caiDuoShenRuo && weakWealth == 0f) pressure += parts.cai * 0.5f
        var ratio = if (usable + pressure == 0f) 0f else usable / (usable + pressure)
        val bias = yunLiuBias(dy, ly, data)
        ratio = (ratio + bias * 0.1f).coerceIn(0f, 1f)
        if (bias < -0.3f) ratio = (ratio - 0.05f).coerceIn(0f, 1f)
        return FortuneEval(ratio, baseRatio, ratio - baseRatio, parts, usable, pressure, bias)
    }

    private fun toResult(eval: FortuneEval, data: BaziData, dayun: Boolean): FortuneResult {
        val level = data.dayMasterStrength.level
        val grade = if (dayun) toDaYunLevel(eval, level) else toLevel(eval, level)
        val triggers = pressureTriggers(eval.parts, data.dayMasterStrength.helpScore, level)
        return FortuneResult(
            level = grade,
            score = eval.ratio,
            loadRatio = eval.ratio,
            usable = eval.usable,
            pressure = eval.pressure,
            capacity = fortune.capacityOf(level),
            caiScore = eval.parts.cai,
            sourceScore = eval.parts.source,
            bijieScore = eval.parts.bijie,
            triggers = triggers,
            reasons = triggers.map { reasonOf(it) },
            amountHint = amountOf(grade),
            advice = adviceOf(grade)
        )
    }

    private fun pressureTriggers(
        parts: WealthFortuneAnalyzer.WealthParts,
        helpScore: Float,
        level: StrengthLevel
    ): List<WealthTrigger> {
        val triggers = mutableListOf<WealthTrigger>()
        val strong = level == StrengthLevel.STRONG || level == StrengthLevel.SLIGHTLY_STRONG
        val robRatio = if (parts.cai > 0f) parts.bijie / parts.cai else 0f
        if (robRatio > if (strong) 2f else 1.2f) triggers += WealthTrigger.BI_JIE_DUO_CAI
        val factor = if (fortune.isWeak(level)) 0.35f else 0.5f
        if (parts.cai > 0f && parts.cai > helpScore * factor) triggers += WealthTrigger.CAI_DUO_SHEN_RUO
        return triggers
    }

    private fun yunLiuBias(dy: GanZhi?, ly: GanZhi?, data: BaziData): Float {
        var bias = 0f
        listOfNotNull(dy, ly).forEach { gz ->
            bias += ganBias(gz.gan, data)
            bias += zhiBias(gz.zhi, data)
        }
        return bias.coerceIn(-0.5f, 0.5f)
    }

    private fun ganBias(gan: TianGan, data: BaziData): Float {
        return wuXingBias(getTianGanWuxing(gan), data) * 0.15f
    }

    private fun zhiBias(zhi: DiZhi, data: BaziData): Float {
        var score = 0f
        diZhiUtil.getCanggan(zhi).forEachIndexed { qi, tg ->
            val weight = when (qi) {
                0 -> 1f
                1 -> 0.6f
                else -> 0.3f
            }
            score += wuXingBias(getTianGanWuxing(tg), data) * weight
        }
        return score * 0.15f
    }

    private fun wuXingBias(wx: WuXing, data: BaziData): Float {
        val resolved = resolvedBias(wx, data)
        if (resolved != null) return resolved
        val level = data.dayMasterStrength.level
        val day = getTianGanWuxing(data.dayTiangan)
        val weakOrMid = isWeakOrMid(level)
        return when {
            wx == day -> if (weakOrMid) 0.5f else -0.3f
            wx == shengWo(day) -> if (weakOrMid) 0.6f else -0.3f
            wx == woSheng(day) -> 0.4f
            wx == woKe(day) -> 0.3f
            wx == keWo(day) -> if (weakOrMid) -0.6f else 0.3f
            else -> 0f
        }
    }

    private fun resolvedBias(wx: WuXing, data: BaziData): Float? {
        if (data.yongXiJiResult.yongShenName.isEmpty()) return null
        val yong = data.yongXiJiResult.yongShen
        val xi = data.yongXiJiResult.xiShen ?: yong
        val ji = data.yongXiJiResult.jiShenList
        return when (wx) {
            yong -> 0.6f
            xi -> 0.4f
            in ji -> -0.6f
            else -> 0f
        }
    }

    private fun isWeakOrMid(level: StrengthLevel): Boolean {
        return level == StrengthLevel.BALANCED || fortune.isWeak(level)
    }

    private fun toLevel(eval: FortuneEval, level: StrengthLevel): FortuneLevel {
        val delta = eval.delta
        val ratio = eval.ratio
        val strong = level == StrengthLevel.STRONG || level == StrengthLevel.SLIGHTLY_STRONG
        return when {
            strong && delta >= 0.30f && ratio >= 0.80f -> FortuneLevel.GREAT_GAIN
            delta >= 0.20f && ratio >= (if (strong) 0.70f else 0.62f) -> FortuneLevel.GAIN
            delta >= 0.10f && ratio >= (if (strong) 0.60f else 0.55f) -> FortuneLevel.SLIGHT_GAIN
            delta <= -0.15f && ratio < 0.45f -> FortuneLevel.LOSS
            delta <= -0.08f -> FortuneLevel.SLIGHT_LOSS
            else -> FortuneLevel.FLAT
        }
    }

    private fun toDaYunLevel(eval: FortuneEval, level: StrengthLevel): FortuneLevel {
        val delta = eval.delta
        val ratio = eval.ratio
        val strong = level == StrengthLevel.STRONG || level == StrengthLevel.SLIGHTLY_STRONG
        return when {
            strong && delta >= 0.30f && ratio >= 0.80f -> FortuneLevel.GREAT_GAIN
            delta >= 0.18f && ratio >= (if (strong) 0.68f else 0.60f) -> FortuneLevel.GAIN
            delta >= 0.08f && ratio >= (if (strong) 0.58f else 0.52f) -> FortuneLevel.SLIGHT_GAIN
            delta <= -0.12f && ratio < 0.46f -> FortuneLevel.LOSS
            delta <= -0.06f -> FortuneLevel.SLIGHT_LOSS
            else -> FortuneLevel.FLAT
        }
    }

    private fun amountOf(level: FortuneLevel): String {
        return when (level) {
            FortuneLevel.GREAT_GAIN -> "重大进账（大额投资回报/升职/意外之财）"
            FortuneLevel.GAIN -> "明显进财（项目获利/奖金）"
            FortuneLevel.SLIGHT_GAIN -> "小额进账（加薪/副业）"
            FortuneLevel.FLAT -> "持平"
            FortuneLevel.SLIGHT_LOSS -> "小额损耗"
            FortuneLevel.LOSS -> "明显破财（投资失利/被拖欠）"
            FortuneLevel.GREAT_LOSS -> "重大损失（被骗/官司/大亏）"
        }
    }

    private fun adviceOf(level: FortuneLevel): String {
        return when (level) {
            FortuneLevel.GREAT_GAIN -> "宜积极布局、扩大投入"
            FortuneLevel.GAIN -> "可主动求财"
            FortuneLevel.SLIGHT_GAIN -> "稳中求进"
            FortuneLevel.FLAT -> "守成为主"
            FortuneLevel.SLIGHT_LOSS -> "控制开支"
            FortuneLevel.LOSS -> "忌扩张、防合伙纠纷"
            FortuneLevel.GREAT_LOSS -> "宜静守、避高风险"
        }
    }

    private fun reasonOf(trigger: WealthTrigger): String {
        return when (trigger) {
            WealthTrigger.CAI_GAN_TOU -> "财星透干"
            WealthTrigger.CAI_ZHI_GEN -> "财星得地支根"
            WealthTrigger.SHI_SHENG_CAI -> "食伤生财"
            WealthTrigger.GUAN_HU_CAI -> "官杀护财"
            WealthTrigger.YIN_SHENG_SHEN -> "印比扶身"
            WealthTrigger.CAI_RU_KU -> "财星入墓库"
            WealthTrigger.CAI_HE_RU -> "财来合我"
            WealthTrigger.CHONG_KU_DE_CAI -> "冲开财库得财"
            WealthTrigger.BI_JIE_DUO_CAI -> "比劫夺财"
            WealthTrigger.CAI_BEI_CHONG -> "财被冲"
            WealthTrigger.CAI_BEI_HE_HUA -> "财被合化"
            WealthTrigger.CAI_DUO_SHEN_RUO -> "财多身弱"
            WealthTrigger.CAI_HUAI_YIN -> "财坏印"
            WealthTrigger.YONG_SHEN_BEI_DUO -> "用神被夺"
        }
    }
}

fun yearToGanZhi(year: Int): GanZhi {
    val pair = BaziFormatter.getGanZhiByYear(year)
    return GanZhi(pair.first, pair.second)
}

fun gzText(gz: GanZhi): String {
    return convertTianganToChar(gz.gan) + convertDizhiToChar(gz.zhi)
}
