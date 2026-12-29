package com.rick.bazi.util

import com.rick.bazi.data.BaziData
import com.rick.bazi.data.DiZhi
import com.rick.bazi.data.ShiShen
import com.rick.bazi.data.TianGan
import com.rick.bazi.data.WuXing
import com.rick.bazi.model.StrengthConfig
import com.rick.bazi.model.StrengthLevel
import com.rick.bazi.util.BaziFormatter.convertDizhiToChar
import com.rick.bazi.util.BaziFormatter.convertTianganToChar
import com.rick.bazi.util.BaziFormatter.getTianGanWuxing
import java.util.Locale

data class WealthReport(
    val deDiHelp: Float,
    val deDiDrain: Float,
    val wealthScore: Float,
    val zhengCaiScore: Float,
    val pianCaiScore: Float,
    val zhengCaiName: String,
    val pianCaiName: String,
    val zhengCaiNote: String,
    val pianCaiNote: String,
    val placement: String,
    val sourceScore: Float,
    val bijieScore: Float,
    val robPressure: Float,
    val officerScore: Float,
    val officerLeak: Float,
    val weakWealthPressure: Float,
    val capacity: Float,
    val usable: Float,
    val pressure: Float,
    val fortuneRatio: Float,
    val levelLabel: String,
    val capacityNote: String,
    val summary: String
)

class WealthFortuneAnalyzer(
    private val config: StrengthConfig = StrengthConfig()
) {
    private val shiShenUtil = ShiShenUtil()
    private val diZhiUtil = DiZhiUtil()
    private val calculator = SupportRatioDayMasterCalculator(config)

    fun analyze(data: BaziData): WealthReport {
        val dayTg = data.dayTiangan
        val built = buildBaseParts(data)
        val parts = built.parts
        val hits = built.hits

        val strength = data.dayMasterStrength
        val capacity = capacityOf(strength.level)
        val robFactor = robFactorOf(strength.level)
        val weak = isWeak(strength.level)
        val usable = parts.cai * capacity + parts.source * 0.5f
        val weakWealth = if (weak) parts.cai * 0.5f else 0f
        val robPressure = parts.bijie * robFactor
        val officerLeak = parts.guan * 0.3f
        val pressure = robPressure + officerLeak + weakWealth
        val fortuneRatio = if (usable + pressure == 0f) 0f else usable / (usable + pressure)
        val label = if (weak && parts.cai > 0f && parts.cai > strength.helpScore * 0.5f) {
            "财多身弱"
        } else {
            when {
                fortuneRatio >= 0.70f -> "财运较旺"
                fortuneRatio >= 0.55f -> "财运平稳"
                fortuneRatio >= 0.40f -> "财运普通"
                else -> "求财辛苦"
            }
        }
        val zhengName = "正财 ${convertTianganToChar(shiShenUtil.getShiShenTianGan(ShiShen.SHISHEN_ZHENG_CAI, dayTg))}"
        val pianName = "偏财 ${convertTianganToChar(shiShenUtil.getShiShenTianGan(ShiShen.SHISHEN_PIAN_CAI, dayTg))}"
        val zhengNote = starNote(parts.zhengCai, parts.zhengStem, parts.zhengRooted)
        val pianNote = starNote(parts.pianCai, parts.pianStem, parts.pianRooted)
        return WealthReport(
            deDiHelp = parts.deDiHelp,
            deDiDrain = parts.deDiDrain,
            wealthScore = parts.cai,
            zhengCaiScore = parts.zhengCai,
            pianCaiScore = parts.pianCai,
            zhengCaiName = zhengName,
            pianCaiName = pianName,
            zhengCaiNote = zhengNote,
            pianCaiNote = pianNote,
            placement = if (hits.isEmpty()) "财星不在地支" else hits.joinToString("，"),
            sourceScore = parts.source,
            bijieScore = parts.bijie,
            robPressure = robPressure,
            officerScore = parts.guan,
            officerLeak = officerLeak,
            weakWealthPressure = weakWealth,
            capacity = capacity,
            usable = usable,
            pressure = pressure,
            fortuneRatio = fortuneRatio,
            levelLabel = label,
            capacityNote = capacityNote(strength.level, capacity),
            summary = summary(parts, usable, pressure, strength.level, label, zhengNote, pianNote)
        )
    }

    private fun summary(
        parts: WealthParts,
        usable: Float,
        pressure: Float,
        level: StrengthLevel,
        label: String,
        zhengNote: String,
        pianNote: String
    ): String {
        val body = buildString {
            append("可用财 ${num(usable)}，压力 ${num(pressure)}。")
            append(
                when (level) {
                    StrengthLevel.STRONG, StrengthLevel.SLIGHTLY_STRONG -> "身能担财。"
                    StrengthLevel.BALANCED -> "担财中等。"
                    StrengthLevel.ZHUAN_WANG -> "印比太满，财不容易留下。"
                    StrengthLevel.FOLLOW -> "从格，财按顺势看。"
                    else -> "日主担财不足。"
                }
            )
            if (parts.cai == 0f) {
                append("财星不现。")
            } else {
                if (parts.zhengCai == 0f) append("正财不现。")
                else append("正财 ${num(parts.zhengCai)}，$zhengNote。")
                if (parts.pianCai == 0f) append("偏财不现。")
                else append("偏财 ${num(parts.pianCai)}，$pianNote。")
            }
            if (parts.source < 5f) append("食伤财源 ${num(parts.source)}，偏弱。")
            else append("食伤财源 ${num(parts.source)}。")
            append(
                when (label) {
                    "财多身弱" -> "财星压过日主，不宜硬扛大财。"
                    "财运较旺" -> "财星够用，适合主动求财。"
                    "财运平稳" -> "求财靠自己去取。"
                    "财运普通" -> "财来不快，宜守成。"
                    else -> "财星或担财不足，求财辛苦。"
                }
            )
        }
        return body
    }

    internal fun buildBaseParts(data: BaziData): BuiltParts {
        val dayTg = data.dayTiangan
        val branches = listOf(data.yearDizhi, data.monthDizhi, data.dayDizhi, data.hourDizhi)
        val monthMain = shiShenUtil.getShiShen(diZhiUtil.getCanggan(branches[1])[0], dayTg)
        val monthMainHelps = isHelp(monthMain)
        val lingBoost = monthLingBoost(monthMain)
        val parts = WealthParts()
        if (isBiJie(monthMain)) parts.bijie += deLingScore(monthMain)

        val hits = mutableListOf<String>()
        branches.forEachIndexed { index, dz ->
            diZhiUtil.getCanggan(dz).forEachIndexed { qi, tg ->
                if (index == 1 && qi == 0 && monthMainHelps) return@forEachIndexed
                var raw = config.diZhiBase * cangganRatio(dz, qi)
                if (index == 1) raw *= lingBoost
                val god = shiShenUtil.getShiShen(tg, dayTg)
                parts.add(god, raw, fromBranch = true)
                if (isCai(god)) {
                    hits += "${BRANCH_LABEL[index]}${convertDizhiToChar(dz)}${layerName(qi)} ${num(raw)}"
                }
            }
        }

        listOf(0 to data.yearTiangan, 1 to data.monthTiangan, 3 to data.hourTiangan).forEach { (pillar, tg) ->
            val god = shiShenUtil.getShiShen(tg, dayTg)
            val score = calculator.stemScore(data, tg, pillar)
            parts.add(god, score, fromBranch = false)
            if (god == ShiShen.SHISHEN_ZHENG_CAI) {
                parts.zhengStem = true
                if (stemHasRoot(branches, tg, pillar)) parts.zhengRooted = true
            }
            if (god == ShiShen.SHISHEN_PIAN_CAI) {
                parts.pianStem = true
                if (stemHasRoot(branches, tg, pillar)) parts.pianRooted = true
            }
        }
        return BuiltParts(parts, hits)
    }

    internal fun applyGanZhi(parts: WealthParts, gan: TianGan, zhi: DiZhi, data: BaziData) {
        val dayTg = data.dayTiangan
        val stemGod = shiShenUtil.getShiShen(gan, dayTg)
        parts.add(stemGod, calculator.stemScore(data, gan, 1), fromBranch = false)
        diZhiUtil.getCanggan(zhi).forEachIndexed { qi, tg ->
            val raw = config.diZhiBase * cangganRatio(zhi, qi)
            parts.add(shiShenUtil.getShiShen(tg, dayTg), raw, fromBranch = true)
        }
    }

    private fun capacityNote(level: StrengthLevel, capacity: Float): String {
        val factor = num(capacity)
        return when (level) {
            StrengthLevel.STRONG -> "身强，担财系数 $factor。财星按喜用看。"
            StrengthLevel.SLIGHTLY_STRONG -> "偏强，担财系数 $factor。财星按喜用看。"
            StrengthLevel.BALANCED -> "中和，担财系数 $factor。担财中等。"
            StrengthLevel.ZHUAN_WANG -> "专旺，担财系数 $factor。印比太满，财不容易留下。"
            StrengthLevel.SLIGHTLY_WEAK -> "偏弱，担财系数 $factor。财星按负担看。"
            StrengthLevel.WEAK -> "身弱，担财系数 $factor。财星按负担看。"
            StrengthLevel.FOLLOW -> "从格，担财系数 $factor。财星按负担看。"
        }
    }

    private fun starNote(score: Float, stemSeen: Boolean, stemRooted: Boolean): String {
        return when {
            score == 0f -> "不现"
            stemSeen && stemRooted -> "透干有根"
            stemSeen -> "透干无根"
            else -> "暗财有根"
        }
    }

    internal fun capacityOf(level: StrengthLevel): Float {
        return when (level) {
            StrengthLevel.STRONG -> 1.0f
            StrengthLevel.SLIGHTLY_STRONG -> 0.8f
            StrengthLevel.BALANCED -> 0.65f
            StrengthLevel.SLIGHTLY_WEAK -> 0.45f
            StrengthLevel.WEAK -> 0.25f
            StrengthLevel.FOLLOW -> 0.2f
            StrengthLevel.ZHUAN_WANG -> 0.4f
        }
    }

    internal fun robFactorOf(level: StrengthLevel): Float {
        return when (level) {
            StrengthLevel.STRONG -> 0.2f
            StrengthLevel.SLIGHTLY_STRONG -> 0.35f
            StrengthLevel.BALANCED -> 0.5f
            StrengthLevel.SLIGHTLY_WEAK -> 0.7f
            StrengthLevel.ZHUAN_WANG -> 0.25f
            else -> 0.9f
        }
    }

    internal fun isWeak(level: StrengthLevel): Boolean {
        return level == StrengthLevel.SLIGHTLY_WEAK ||
            level == StrengthLevel.WEAK ||
            level == StrengthLevel.FOLLOW
    }

    private fun stemHasRoot(branches: List<DiZhi>, tg: TianGan, pillar: Int): Boolean {
        val element = getTianGanWuxing(tg)
        if (diZhiUtil.getCanggan(branches[pillar]).any { getTianGanWuxing(it) == element }) return true
        return branches.indices.any { index ->
            index != pillar && !isTreasury(branches[index]) && hasMain(branches[index], element)
        }
    }

    private fun hasMain(dz: DiZhi, element: WuXing): Boolean {
        val cangGan = diZhiUtil.getCanggan(dz)
        return cangGan.isNotEmpty() && getTianGanWuxing(cangGan[0]) == element
    }

    private fun deLingScore(monthMain: ShiShen): Float {
        if (isBiJie(monthMain)) return config.deLingBiJie
        if (isYin(monthMain)) return config.deLingYin
        return 0f
    }

    private fun monthLingBoost(monthMain: ShiShen): Float {
        return when {
            isBiJie(monthMain) -> config.lingDangLing
            isYin(monthMain) -> config.lingSheng
            else -> config.lingShiLing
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

    internal fun isBiJie(shiShen: ShiShen): Boolean {
        return shiShen == ShiShen.SHISHEN_BI_JIAN || shiShen == ShiShen.SHISHEN_JIE_CAI
    }

    internal fun isYin(shiShen: ShiShen): Boolean {
        return shiShen == ShiShen.SHISHEN_ZHENG_YIN || shiShen == ShiShen.SHISHEN_PIAN_YIN
    }

    private fun isHelp(shiShen: ShiShen): Boolean = isBiJie(shiShen) || isYin(shiShen)

    internal fun isCai(shiShen: ShiShen): Boolean {
        return shiShen == ShiShen.SHISHEN_ZHENG_CAI || shiShen == ShiShen.SHISHEN_PIAN_CAI
    }

    internal class WealthParts {
        var deDiHelp = 0f
        var deDiDrain = 0f
        var cai = 0f
        var zhengCai = 0f
        var pianCai = 0f
        var source = 0f
        var bijie = 0f
        var guan = 0f
        var zhengStem = false
        var pianStem = false
        var zhengRooted = false
        var pianRooted = false

        fun add(shiShen: ShiShen, score: Float, fromBranch: Boolean) {
            when (shiShen) {
                ShiShen.SHISHEN_BI_JIAN, ShiShen.SHISHEN_JIE_CAI -> {
                    bijie += score
                    if (fromBranch) deDiHelp += score
                }
                ShiShen.SHISHEN_ZHENG_YIN, ShiShen.SHISHEN_PIAN_YIN -> {
                    if (fromBranch) deDiHelp += score
                }
                ShiShen.SHISHEN_ZHENG_CAI -> {
                    cai += score
                    zhengCai += score
                    if (fromBranch) deDiDrain += score
                }
                ShiShen.SHISHEN_PIAN_CAI -> {
                    cai += score
                    pianCai += score
                    if (fromBranch) deDiDrain += score
                }
                ShiShen.SHISHEN_ZHENG_GUAN, ShiShen.SHISHEN_QI_SHA -> {
                    guan += score
                    if (fromBranch) deDiDrain += score
                }
                else -> {
                    source += score
                    if (fromBranch) deDiDrain += score
                }
            }
        }

        fun copy(): WealthParts {
            val next = WealthParts()
            next.deDiHelp = deDiHelp
            next.deDiDrain = deDiDrain
            next.cai = cai
            next.zhengCai = zhengCai
            next.pianCai = pianCai
            next.source = source
            next.bijie = bijie
            next.guan = guan
            next.zhengStem = zhengStem
            next.pianStem = pianStem
            next.zhengRooted = zhengRooted
            next.pianRooted = pianRooted
            return next
        }
    }

    internal data class BuiltParts(val parts: WealthParts, val hits: List<String>)

    companion object {
        private val TREASURY = setOf(
            DiZhi.DIZHI_CHEN,
            DiZhi.DIZHI_XU,
            DiZhi.DIZHI_CHOU,
            DiZhi.DIZHI_WEI
        )
        private val BRANCH_LABEL = arrayOf("年支", "月支", "日支", "时支")

        private fun num(value: Float): String {
            return String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }

        private fun layerName(qi: Int): String {
            return when (qi) {
                0 -> "本气"
                1 -> "中气"
                else -> "余气"
            }
        }
    }
}
