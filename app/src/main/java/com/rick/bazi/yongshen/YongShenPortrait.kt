package com.rick.bazi.yongshen

import com.rick.bazi.data.BaziData
import com.rick.bazi.data.BaziGeJu
import com.rick.bazi.data.ShiShen
import com.rick.bazi.data.WuXing
import com.rick.bazi.model.DayMasterStrength
import com.rick.bazi.model.StrengthLevel
import com.rick.bazi.util.BaziFormatter.getShiShenListByWuXingList
import com.rick.bazi.util.BaziFormatter.getTianGanWuxing
import com.rick.bazi.util.BaziFormatter.shiShenToChinese
import com.rick.bazi.util.DiZhiUtil
import com.rick.bazi.util.ShiShenUtil
import com.rick.bazi.util.SupportRatioDayMasterCalculator
import com.rick.bazi.util.WuXingExt
import com.rick.bazi.util.geJuToChinese
import com.rick.bazi.util.getGeJuFeature
import com.rick.bazi.util.keWo
import com.rick.bazi.util.shengWo
import com.rick.bazi.util.woKe
import com.rick.bazi.util.woSheng

internal object YongShenPortrait {
    fun attach(data: BaziData, result: YongShenResult, tiaohouLevel: String?): YongShenResult {
        val strength = if (result.strategy == StrategyId.TIAOHOU_FIRST) {
            tiaohouStrength(data, tiaohouLevel)
        } else {
            data.dayMasterStrength
        }
        val geJu = if (result.strategy == StrategyId.TIAOHOU_FIRST) {
            tiaohouGeJu(data, tiaohouLevel, result.yong)
        } else {
            data.gj
        }
        val filled = result.copy(strength = strength, geJu = geJu)
        return filled.copy(
            character = character(data, filled),
            careers = careers(data, filled),
            sixRelations = relations(data, filled)
        )
    }

    private fun tiaohouStrength(data: BaziData, levelHint: String?): DayMasterStrength {
        val base = SupportRatioDayMasterCalculator().calculate(data)
        val ratio = powerRatio(data)
        val level = when (levelHint) {
            "从" -> StrengthLevel.FOLLOW
            "强" -> StrengthLevel.STRONG
            "弱" -> StrengthLevel.WEAK
            "中和" -> StrengthLevel.BALANCED
            else -> when {
                ratio >= 0.55f -> StrengthLevel.STRONG
                ratio <= 0.45f -> StrengthLevel.WEAK
                else -> StrengthLevel.BALANCED
            }
        }
        return base.copy(level = level, ratio = ratio)
    }

    private fun powerRatio(data: BaziData): Float {
        val power = data.wuXingPower ?: return 0.5f
        val day = getTianGanWuxing(data.dayTiangan)
        val help = power.get(day) + power.get(shengWo(day))
        val drain = power.get(woSheng(day)) + power.get(woKe(day)) + power.get(keWo(day))
        val total = help + drain
        return if (total <= 0f) 0.5f else help / total
    }

    private fun tiaohouGeJu(data: BaziData, levelHint: String?, yong: WuXing?): BaziGeJu {
        if (levelHint != "从" || yong == null) return data.gj
        val day = getTianGanWuxing(data.dayTiangan)
        return when (yong) {
            woKe(day) -> BaziGeJu.GJ_CONG_CAI
            keWo(day) -> BaziGeJu.GJ_CONG_SHA
            woSheng(day) -> BaziGeJu.GJ_CONG_ER
            day -> when (day) {
                WuXing.WUXING_MU -> BaziGeJu.GJ_QU_ZHI
                WuXing.WUXING_HUO -> BaziGeJu.GJ_YAN_SHANG
                WuXing.WUXING_TU -> BaziGeJu.GJ_JIA_SE
                WuXing.WUXING_JIN -> BaziGeJu.GJ_CONG_GE
                WuXing.WUXING_SHUI -> BaziGeJu.GJ_RUN_XIA
            }
            else -> data.gj
        }
    }

    private fun character(data: BaziData, result: YongShenResult): String {
        val day = getTianGanWuxing(data.dayTiangan)
        val yongName = result.yong?.let { WuXingExt.getWuXingText(it) } ?: "未定"
        val yongGods = gods(data, result.yong)
        val xiGods = gods(data, result.xi)
        val jiGods = gods(data, result.ji)
        val geJu = result.geJu ?: data.gj
        return buildString {
            append("日主")
            append(WuXingExt.getWuXingText(day))
            append("，")
            append(dayNature(day))
            append(strengthNature(result.strength?.level))
            append("用神为")
            append(yongName)
            if (yongGods.isNotEmpty()) {
                append("，对应")
                append(yongGods.joinToString("、"))
            }
            append("。")
            append(godNature(yongGods))
            if (xiGods.isNotEmpty()) {
                append("喜神")
                append(xiGods.joinToString("、"))
                append("，宜顺着这些方面发挥。")
            }
            if (jiGods.isNotEmpty()) {
                append("忌神")
                append(jiGods.joinToString("、"))
                append("，这些方面容易过头，宜节制。")
            }
            append("格局为")
            append(geJuToChinese(geJu))
            append("，")
            append(getGeJuFeature(geJu))
            append("。")
        }
    }

    private fun careers(data: BaziData, result: YongShenResult): List<String> {
        val element = result.yong ?: getTianGanWuxing(data.dayTiangan)
        val kinds = gods(data, result.yong).map { godKind(it) }.distinct()
        val jobs = linkedSetOf<String>()
        kinds.forEach { kind -> jobs += kindJobs(kind) }
        jobs += elementJobs(element)
        if (result.strength?.level == StrengthLevel.FOLLOW) {
            jobs += "宜顺用神所在行业发展，不宜改行去碰忌神"
        }
        return jobs.toList()
    }

    private fun relations(data: BaziData, result: YongShenResult): List<Pair<String, String>> {
        val ss = ShiShenUtil()
        val day = data.dayTiangan
        val male = data.gender == "Male"
        val year = ss.getShiShen(data.yearTiangan, day)
        val month = ss.getShiShen(data.monthTiangan, day)
        val spouse = ss.getShiShen(DiZhiUtil().getTianGan(data.dayDizhi), day)
        val hour = ss.getShiShen(data.hourTiangan, day)
        val yongGods = godsOf(data, listOfNotNull(result.yong))
        val xiGods = godsOf(data, result.xi)
        val jiGods = godsOf(data, result.ji)
        return listOf(
            "祖辈缘分" to relationText("年干", year, yongGods, xiGods, jiGods, male, elder = true),
            "父母缘分" to relationText("月干", month, yongGods, xiGods, jiGods, male, elder = true),
            "配偶缘分" to relationText("日支", spouse, yongGods, xiGods, jiGods, male, spouse = true),
            "子女缘分" to relationText("时干", hour, yongGods, xiGods, jiGods, male, child = true)
        )
    }

    private fun relationText(
        pillar: String,
        god: ShiShen,
        yongGods: Set<ShiShen>,
        xiGods: Set<ShiShen>,
        jiGods: Set<ShiShen>,
        male: Boolean,
        elder: Boolean = false,
        spouse: Boolean = false,
        child: Boolean = false
    ): String {
        val name = shiShenToChinese(god)
        val stance = when {
            god in yongGods -> "此十神为用神，这段缘分能帮到命主，宜主动来往。"
            god in xiGods -> "此十神为喜神，相处能补益命局，宜多亲近。"
            god in jiGods -> "此十神为忌神，相处容易消耗，宜少争、留有界限。"
            else -> "此十神为闲神，缘分平常，靠长期相处。"
        }
        val role = when {
            spouse && male && godKind(name) == "财" -> "男命以财为妻星。"
            spouse && !male && godKind(name) == "官杀" -> "女命以官杀为夫星。"
            child && male && godKind(name) == "官杀" -> "男命以官杀为子女星。"
            child && !male && godKind(name) == "食伤" -> "女命以食伤为子女星。"
            elder && godKind(name) == "印" -> "印星也主长辈庇护。"
            else -> ""
        }
        return "${pillar}为$name。$stance$role"
    }

    private fun gods(data: BaziData, wx: WuXing?): List<String> =
        gods(data, listOfNotNull(wx))

    private fun gods(data: BaziData, wx: List<WuXing>): List<String> =
        getShiShenListByWuXingList(wx, data.dayTiangan).map { shiShenToChinese(it) }

    private fun godsOf(data: BaziData, wx: List<WuXing>): Set<ShiShen> =
        getShiShenListByWuXingList(wx, data.dayTiangan).toSet()

    private fun dayNature(day: WuXing): String = when (day) {
        WuXing.WUXING_MU -> "木主仁，心性宽和，有上进心，也容易固执。"
        WuXing.WUXING_HUO -> "火主礼，热情外向，反应快，也容易急躁。"
        WuXing.WUXING_TU -> "土主信，踏实守诺，能包容，也容易迟缓。"
        WuXing.WUXING_JIN -> "金主义，果断好胜，重规矩，也容易刚硬。"
        WuXing.WUXING_SHUI -> "水主智，灵活善变，想法多，也容易游移。"
    }

    private fun strengthNature(level: StrengthLevel?): String = when (level) {
        StrengthLevel.STRONG, StrengthLevel.SLIGHTLY_STRONG -> "身强，能担事，也要有出口，不宜只进不泄。"
        StrengthLevel.WEAK, StrengthLevel.SLIGHTLY_WEAK -> "身弱，宜借印比扶助，不宜硬扛财官压力。"
        StrengthLevel.FOLLOW -> "命局从势，宜顺用神，逆抗反而不利。"
        StrengthLevel.ZHUAN_WANG -> "日主专旺，宜顺其旺势，克制过重反伤。"
        else -> "中和，宜守成，不宜走极端。"
    }

    private fun godNature(names: List<String>): String {
        val kinds = names.map { godKind(it) }.distinct()
        if (kinds.isEmpty()) return ""
        return kinds.joinToString("") { kind ->
            when (kind) {
                "印" -> "用神落在印星，学习、资质和贵人是主要依托。"
                "财" -> "用神落在财星，对经营、资源和现实事务敏感。"
                "官杀" -> "用神落在官杀，责任、规矩和竞争是主要舞台。"
                "食伤" -> "用神落在食伤，表达、技艺和把想法做出来更有利。"
                else -> "用神落在比劫，自主、同辈和行动力更关键。"
            }
        }
    }

    private fun godKind(name: String): String = when (name) {
        "正印", "偏印" -> "印"
        "正财", "偏财" -> "财"
        "正官", "七杀" -> "官杀"
        "食神", "伤官" -> "食伤"
        else -> "比劫"
    }

    private fun elementJobs(wx: WuXing): List<String> = when (wx) {
        WuXing.WUXING_MU -> listOf("教育文化", "医药养生", "园林设计")
        WuXing.WUXING_HUO -> listOf("传播礼仪", "能源餐饮", "演艺展示")
        WuXing.WUXING_TU -> listOf("地产建筑", "农业仓储", "行政管理")
        WuXing.WUXING_JIN -> listOf("金融法律", "机械质检", "军警安保")
        WuXing.WUXING_SHUI -> listOf("贸易物流", "研究咨询", "信息流动")
    }

    private fun kindJobs(kind: String): List<String> = when (kind) {
        "印" -> listOf("学术研究", "文书教育")
        "财" -> listOf("经营理财", "商务贸易")
        "官杀" -> listOf("管理公职", "纪律执法")
        "食伤" -> listOf("技术创作", "策划表达")
        else -> listOf("销售合伙", "自主创业")
    }
}
