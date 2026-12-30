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
import com.rick.bazi.util.BaziFormatter.getDiZhiMainElement
import com.rick.bazi.util.BaziFormatter.getTianGanWuxing
import java.util.Locale
import kotlin.math.min

enum class CalamityLevel(val label: String) {
    MAJOR_XIONG("大凶"),
    MINOR_XIONG("不吉"),
    JI("顺遂")
}

enum class HazardType(val title: String) {
    S1_SUI_YUN_BING_LIN("岁运并临"),
    S2_FU_YIN_FAN_YIN("伏吟反吟"),
    S3_SHANG_GUAN_JIAN_GUAN("伤官见官"),
    S4_XIAO_SHEN_DUO_SHI("枭神夺食"),
    S5_QUN_BI_ZHENG_CAI("群比争财"),
    A1_GUAN_SHA_GONG_SHEN("官杀攻身"),
    A2_CAI_DUO_SHEN_RUO("财多身弱"),
    A3_CAI_HUAI_YIN("财坏印"),
    A4_YANG_REN_FENG_CHONG("羊刃逢冲"),
    A5_SAN_XING("三刑"),
    A6_CHONG_HAI_PO("六冲害破")
}

data class HazardGanZhi(val gan: TianGan, val zhi: DiZhi) {
    fun text(): String = convertTianganToChar(gan) + convertDizhiToChar(zhi)
}

data class HazardCangGan(val gan: TianGan, val weight: Float)

data class ChongHeResult(val chong: List<String>, val hai: List<String>, val po: List<String>)

data class HazardDaYun(
    val ganZhi: HazardGanZhi,
    val startAge: Int,
    val endAge: Int,
    val startYear: Int = 0,
    val liuNian: List<HazardGanZhi>
)

data class BaziInput(
    val pillars: List<HazardGanZhi>,
    val dayMaster: TianGan,
    val help: Float,
    val drain: Float,
    val ratio: Float,
    val deCount: Int,
    val level: StrengthLevel,
    val yongShen: WuXing,
    val xiShen: WuXing,
    val jiShen: List<WuXing>,
    val caiScore: Float,
    val guanScore: Float,
    val shiScore: Float,
    val biJieScore: Float,
    val yinScore: Float,
    val zhiCangGan: Map<DiZhi, List<HazardCangGan>>,
    val chongHeMap: ChongHeResult,
    val daYunList: List<HazardDaYun>,
    val qiYunAge: Int
)

data class HazardSignal(
    val type: HazardType,
    val name: String,
    val severity: Float,
    val reason: String,
    val impact: String,
    val relief: String?
)

data class HazardHit(
    val severity: Float,
    val level: CalamityLevel,
    val signals: List<HazardSignal>,
    val summary: String
)

data class HazardLiuNianNode(
    val year: Int,
    val age: Int,
    val ganZhi: HazardGanZhi,
    val tenGod: String,
    val hit: HazardHit
)

data class HazardDaYunNode(
    val ageRange: String,
    val ganZhi: HazardGanZhi,
    val tenGod: String,
    val level: CalamityLevel,
    val hit: HazardHit?,
    val years: List<HazardLiuNianNode>,
    val startYear: Int = 0,
    val startAge: Int = 0,
    val endAge: Int = 0
)

data class HazardReport(
    val yongShen: WuXing,
    val xiShen: WuXing,
    val jiShen: List<WuXing>,
    val natal: HazardHit?,
    val daYun: List<HazardDaYunNode>
)

object HazardAnalyzer {
    private const val STEM_POINT = 10f
    private const val OUTPUT_MIN = 0.8f
    private val shiShenUtil = ShiShenUtil()
    private val diZhiUtil = DiZhiUtil()
    private val tianGanUtil = TianGanUtil()
    private val config = StrengthConfig()

    fun analyze(input: BaziInput): HazardReport {
        val natalSignals = scopeSignals(input, null, null)
        val nodes = input.daYunList.map { daYun ->
            val withDayun = scopeSignals(input, daYun.ganZhi, null)
            val freshDayun = novel(natalSignals, withDayun)
            val dayunLevel = calamityLevel(freshDayun)
            val years = daYun.liuNian.mapIndexedNotNull { index, liuNian ->
                val fresh = novel(natalSignals + withDayun, scopeSignals(input, daYun.ganZhi, liuNian))
                val hit = pack(fresh) ?: return@mapIndexedNotNull null
                val year = if (daYun.startYear > 0) daYun.startYear + index else daYun.startAge + index
                HazardLiuNianNode(
                    year = year,
                    age = daYun.startAge + index,
                    ganZhi = liuNian,
                    tenGod = dayunTenGod(input.dayMaster, liuNian),
                    hit = hit
                )
            }
            HazardDaYunNode(
                ageRange = "${daYun.startAge}-${daYun.endAge}岁",
                ganZhi = daYun.ganZhi,
                tenGod = dayunTenGod(input.dayMaster, daYun.ganZhi),
                level = dayunLevel,
                hit = if (dayunLevel == CalamityLevel.JI) null else pack(freshDayun),
                years = years,
                startYear = daYun.startYear,
                startAge = daYun.startAge,
                endAge = daYun.endAge
            )
        }
        return HazardReport(
            yongShen = input.yongShen,
            xiShen = input.xiShen,
            jiShen = input.jiShen,
            natal = pack(natalSignals),
            daYun = nodes
        )
    }

    fun fromChart(data: BaziData): HazardReport = analyze(chartInput(data))

    private fun scopeSignals(
        input: BaziInput,
        daYun: HazardGanZhi?,
        liuNian: HazardGanZhi?
    ): List<HazardSignal> {
        val extra = listOfNotNull(daYun, liuNian)
        val stems = input.pillars.filterIndexed { index, _ -> index != 2 }.map { it.gan } + extra.map { it.gan }
        val gods = stems.map { shiShenUtil.getShiShen(it, input.dayMaster) }
        val scores = addedScores(input, extra.map { it.gan })
        return (
            listOfNotNull(
                if (daYun != null && liuNian != null) suiYunBingLin(input, daYun, liuNian) else null,
                fuYinFanYin(input, daYun, liuNian)
            ) + shangGuanJianGuan(gods) + xiaoShenDuoShi(gods) +
                qunBiZhengCai(input, scores, extra) +
                guanShaGongShen(input, scores) +
                caiDuoShenRuo(scores) +
                caiHuaiYin(input, gods) +
                listOfNotNull(yangRenFengChong(input, daYun, liuNian)) +
                sanXing(input, daYun, liuNian) +
                chongHaiPo(input, daYun, liuNian)
            ).distinctBy { identity(it) }
    }

    private fun novel(previous: List<HazardSignal>, current: List<HazardSignal>): List<HazardSignal> {
        val seen = previous.map { identity(it) }.toSet()
        return current.filter { identity(it) !in seen }
    }

    private fun identity(signal: HazardSignal): String {
        return when (signal.type) {
            HazardType.S3_SHANG_GUAN_JIAN_GUAN,
            HazardType.S4_XIAO_SHEN_DUO_SHI,
            HazardType.S5_QUN_BI_ZHENG_CAI,
            HazardType.A1_GUAN_SHA_GONG_SHEN,
            HazardType.A2_CAI_DUO_SHEN_RUO,
            HazardType.A3_CAI_HUAI_YIN -> signal.type.name
            else -> signal.type.name + "|" + signal.reason
        }
    }

    private fun calamityLevel(signals: List<HazardSignal>): CalamityLevel {
        val severity = aggregate(signals)
        return when {
            severity >= 1.2f -> CalamityLevel.MAJOR_XIONG
            severity >= OUTPUT_MIN -> CalamityLevel.MINOR_XIONG
            else -> CalamityLevel.JI
        }
    }

    private fun pack(signals: List<HazardSignal>): HazardHit? {
        val level = calamityLevel(signals)
        if (level == CalamityLevel.JI) return null
        return HazardHit(
            severity = aggregate(signals),
            level = level,
            signals = signals,
            summary = "${level.label}：" + signals.joinToString("、") { it.name }
        )
    }

    private fun dayunTenGod(day: TianGan, ganZhi: HazardGanZhi): String {
        val branchMain = diZhiUtil.getCanggan(ganZhi.zhi)[0]
        return shortTenGod(day, ganZhi.gan) + shortTenGod(day, branchMain)
    }

    private fun shortTenGod(day: TianGan, gan: TianGan): String {
        return when (shiShenUtil.getShiShen(gan, day)) {
            ShiShen.SHISHEN_BI_JIAN -> "比"
            ShiShen.SHISHEN_JIE_CAI -> "劫"
            ShiShen.SHISHEN_SHI_SHEN -> "食"
            ShiShen.SHISHEN_SHANG_GUAN -> "伤"
            ShiShen.SHISHEN_PIAN_CAI -> "财"
            ShiShen.SHISHEN_ZHENG_CAI -> "才"
            ShiShen.SHISHEN_QI_SHA -> "杀"
            ShiShen.SHISHEN_ZHENG_GUAN -> "官"
            ShiShen.SHISHEN_PIAN_YIN -> "枭"
            ShiShen.SHISHEN_ZHENG_YIN -> "印"
        }
    }

    private fun suiYunBingLin(input: BaziInput, daYun: HazardGanZhi, liuNian: HazardGanZhi): HazardSignal? {
        if (daYun != liuNian) return null
        val elements = listOf(getTianGanWuxing(daYun.gan), getDiZhiMainElement(daYun.zhi))
        val hitsJi = elements.any { it in input.jiShen }
        val hitsGood = elements.any { it == input.yongShen || it == input.xiShen }
        val factor = if (!hitsJi && hitsGood) 0.5f else 1f
        val relief = if (factor < 1f) "并临用神或喜神，凶性减半" else null
        return signal(
            HazardType.S1_SUI_YUN_BING_LIN,
            1f * factor,
            "大运与流年同为${daYun.text()}",
            "事态加倍，用神并临反主机遇，忌神并临主重压、病灾",
            relief
        )
    }

    private fun fuYinFanYin(
        input: BaziInput,
        daYun: HazardGanZhi?,
        liuNian: HazardGanZhi?
    ): HazardSignal? {
        val palaces = arrayOf("年柱祖上", "月柱父母兄弟", "日柱自身配偶", "时柱子女")
        val fu = mutableListOf<String>()
        val fan = mutableListOf<String>()
        if (liuNian != null) {
            input.pillars.forEachIndexed { index, pillar ->
                markPalace(liuNian, pillar, palaces[index], fu, fan)
            }
        } else if (daYun != null) {
            input.pillars.forEachIndexed { index, pillar ->
                markPalace(daYun, pillar, palaces[index], fu, fan)
            }
        } else {
            val pillars = input.pillars
            for (i in pillars.indices) {
                for (j in i + 1 until pillars.size) {
                    markPalace(pillars[i], pillars[j], "${palaces[i]}与${palaces[j]}", fu, fan)
                }
            }
        }
        if (fu.isEmpty() && fan.isEmpty()) return null
        val severity = if (fan.isNotEmpty()) 0.9f else 0.8f
        val reason = buildString {
            if (fu.isNotEmpty()) append("伏吟${fu.joinToString("、")}")
            if (fan.isNotEmpty()) {
                if (isNotEmpty()) append("；")
                append("反吟${fan.joinToString("、")}")
            }
        }
        val impact = buildString {
            if (fu.isNotEmpty()) append("伏吟主悲痛反复")
            if (fan.isNotEmpty()) {
                if (isNotEmpty()) append("；")
                append("反吟主动荡变动")
            }
        }
        return signal(HazardType.S2_FU_YIN_FAN_YIN, severity, reason, impact, null)
    }

    private fun markPalace(
        left: HazardGanZhi,
        right: HazardGanZhi,
        palace: String,
        fu: MutableList<String>,
        fan: MutableList<String>
    ) {
        if (left == right) fu += palace
        val stemKe = tianGanUtil.isTianGanKe(left.gan, right.gan) || tianGanUtil.isTianGanKe(right.gan, left.gan)
        if (stemKe && clashes(left.zhi, right.zhi)) fan += palace
    }

    private fun shangGuanJianGuan(gods: List<ShiShen>): List<HazardSignal> {
        val hasShang = ShiShen.SHISHEN_SHANG_GUAN in gods
        val hasGuan = ShiShen.SHISHEN_ZHENG_GUAN in gods
        if (!hasShang || !hasGuan) return emptyList()
        val hasCai = gods.any { isCai(it) }
        val hasYin = gods.any { isYin(it) }
        if (hasCai && hasYin) return emptyList()
        val factor = when {
            hasCai -> 0.5f
            hasYin -> 0.3f
            else -> 1f
        }
        val relief = when {
            hasCai -> "见财通关"
            hasYin -> "见印制伤"
            else -> null
        }
        return listOf(
            signal(
                HazardType.S3_SHANG_GUAN_JIAN_GUAN,
                0.7f * factor,
                "伤官与正官同透",
                "口舌官非、忤上惹事",
                relief
            )
        )
    }

    private fun xiaoShenDuoShi(gods: List<ShiShen>): List<HazardSignal> {
        if (ShiShen.SHISHEN_PIAN_YIN !in gods || ShiShen.SHISHEN_SHI_SHEN !in gods) return emptyList()
        val hasCai = gods.any { isCai(it) }
        return listOf(
            signal(
                HazardType.S4_XIAO_SHEN_DUO_SHI,
                0.7f * if (hasCai) 0.4f else 1f,
                "偏印与食神同透",
                "饮食、子息、创意受损，计划受阻",
                if (hasCai) "有财破枭" else null
            )
        )
    }

    private fun qunBiZhengCai(
        input: BaziInput,
        scores: YearScores,
        extra: List<HazardGanZhi>
    ): List<HazardSignal> {
        if (scores.cai <= 0f) return emptyList()
        val ratio = scores.bijie / scores.cai
        if (ratio <= 2f) return emptyList()
        var severity = 0.6f + (ratio - 2f) * 0.2f
        val floating = caiIsFloating(input, extra)
        if (floating) severity *= 1.3f
        val reason = buildString {
            append("比劫/财=${num(ratio)}")
            if (floating) append("，财星透干无根")
        }
        return listOf(
            signal(HazardType.S5_QUN_BI_ZHENG_CAI, severity, reason, "破财、被分利、合作纠纷", null)
        )
    }

    private fun guanShaGongShen(input: BaziInput, scores: YearScores): List<HazardSignal> {
        if (input.ratio >= 0.65f || scores.help <= 0f) return emptyList()
        val attack = scores.guan / scores.help
        if (attack < 1.5f) return emptyList()
        val severity = min(1f, 0.5f + (attack - 1.5f) * 0.3f)
        return listOf(
            signal(
                HazardType.A1_GUAN_SHA_GONG_SHEN,
                severity,
                "官杀/帮身=${num(attack)}",
                "压力重、官非、慢性病",
                null
            )
        )
    }

    private fun caiDuoShenRuo(scores: YearScores): List<HazardSignal> {
        val load = scores.cai + scores.shi + scores.guan
        if (load <= 0f || scores.help <= 0f) return emptyList()
        val carry = scores.help / load
        if (carry >= 0.8f) return emptyList()
        val severity = 0.6f + (0.8f - carry) * 0.5f
        return listOf(
            signal(
                HazardType.A2_CAI_DUO_SHEN_RUO,
                severity,
                "帮身/(财食官)=${num(carry)}",
                "富屋贫人、因财致祸",
                null
            )
        )
    }

    private fun caiHuaiYin(input: BaziInput, gods: List<ShiShen>): List<HazardSignal> {
        if (gods.none { isCai(it) } || gods.none { isYin(it) }) return emptyList()
        val yinIsYong = input.yongShen == shengWo(getTianGanWuxing(input.dayMaster))
        return listOf(
            signal(
                HazardType.A3_CAI_HUAI_YIN,
                0.6f * if (yinIsYong) 1.3f else 1f,
                if (yinIsYong) "财星与印星同透，印为用神" else "财星与印星同透",
                "名誉受损、学业受阻、贵人远离",
                null
            )
        )
    }

    private fun yangRenFengChong(
        input: BaziInput,
        daYun: HazardGanZhi?,
        liuNian: HazardGanZhi?
    ): HazardSignal? {
        val blade = YANG_REN[input.dayMaster] ?: return null
        val natalHas = input.pillars.any { it.zhi == blade }
        val bladeText = convertDizhiToChar(blade)
        if (liuNian != null) {
            if (!clashes(liuNian.zhi, blade)) return null
            if (!natalHas && daYun?.zhi != blade) return null
            return signal(
                HazardType.A4_YANG_REN_FENG_CHONG,
                0.8f,
                "羊刃${bladeText}被流年${convertDizhiToChar(liuNian.zhi)}冲",
                "血光、手术、刚烈伤身",
                null
            )
        }
        if (daYun != null) {
            if (!natalHas || !clashes(daYun.zhi, blade)) return null
            return signal(
                HazardType.A4_YANG_REN_FENG_CHONG,
                0.8f,
                "羊刃${bladeText}被大运${convertDizhiToChar(daYun.zhi)}冲",
                "血光、手术、刚烈伤身",
                null
            )
        }
        val attackers = input.pillars.map { it.zhi }.distinct().filter { it != blade && clashes(it, blade) }
        if (!natalHas || attackers.isEmpty()) return null
        return signal(
            HazardType.A4_YANG_REN_FENG_CHONG,
            0.8f,
            "羊刃${bladeText}被原局${attackers.joinToString("、") { convertDizhiToChar(it) }}冲",
            "血光、手术、刚烈伤身",
            null
        )
    }

    private fun sanXing(input: BaziInput, daYun: HazardGanZhi?, liuNian: HazardGanZhi?): List<HazardSignal> {
        val natal = input.pillars.map { it.zhi }
        val luck = listOfNotNull(daYun?.zhi, liuNian?.zhi)
        val branches = natal + luck
        val signals = mutableListOf<HazardSignal>()
        sanXingGroup(branches, SAN_XING_YIN, "寅巳申无恩之刑", "伤病、官非")?.let { signals += it }
        sanXingGroup(branches, SAN_XING_CHOU, "丑未戌持势之刑", "恃势、官非")?.let { signals += it }
        if (DiZhi.DIZHI_ZI in branches && DiZhi.DIZHI_MOU in branches) {
            signals += signal(HazardType.A5_SAN_XING, 0.7f, "子卯无礼之刑", "伤病、无礼相犯", null)
        }
        SELF_XING.forEach { branch ->
            val natalCount = natal.count { it == branch }
            val luckHits = luck.any { it == branch }
            val name = "自刑${convertDizhiToChar(branch)}"
            if (luckHits && (natalCount >= 1 || luck.count { it == branch } >= 2)) {
                signals += signal(HazardType.A5_SAN_XING, 1f, "$name，岁运加临", "自寻烦恼、反复损伤", null)
            } else if (natalCount >= 2) {
                signals += signal(HazardType.A5_SAN_XING, 0.7f, "$name，原局", "自寻烦恼、反复损伤", null)
            }
        }
        return signals
    }

    private fun sanXingGroup(
        branches: List<DiZhi>,
        group: Set<DiZhi>,
        reason: String,
        impact: String
    ): HazardSignal? {
        val count = group.count { it in branches }
        val severity = when (count) {
            3 -> 1f
            2 -> 0.5f
            else -> 0f
        }
        if (severity == 0f) return null
        val state = if (count == 3) "三字成刑" else "两字半刑"
        return signal(HazardType.A5_SAN_XING, severity, "$reason，$state", impact, null)
    }

    private fun chongHaiPo(
        input: BaziInput,
        daYun: HazardGanZhi?,
        liuNian: HazardGanZhi?
    ): List<HazardSignal> {
        val natal = input.pillars.map { it.zhi }
        val pairs = mutableListOf<Triple<DiZhi, DiZhi, Pair<Float, String>>>()
        fun add(from: DiZhi, target: DiZhi) {
            val kind = when {
                clashes(from, target) -> 1f to "冲"
                harms(from, target) -> 0.5f to "害"
                breaks(from, target) -> 0.3f to "破"
                else -> null
            } ?: return
            pairs += Triple(from, target, kind)
        }
        if (liuNian != null) {
            (natal + listOfNotNull(daYun?.zhi)).forEach { add(liuNian.zhi, it) }
        } else if (daYun != null) {
            natal.forEach { add(daYun.zhi, it) }
        } else {
            for (i in natal.indices) {
                for (j in i + 1 until natal.size) add(natal[i], natal[j])
            }
        }
        return pairs.distinctBy { relationNote(it.first, it.second, it.third.second) }.map { item ->
            val kind = item.third
            val impact = when (kind.first) {
                1f -> "变动、意外"
                0.5f -> "暗损、小人"
                else -> "轻微损耗"
            }
            signal(
                HazardType.A6_CHONG_HAI_PO,
                kind.first,
                relationNote(item.first, item.second, kind.second),
                impact,
                null
            )
        }
    }

    private fun relationNote(left: DiZhi, right: DiZhi, kind: String): String {
        val (first, second) = if (left.ordinal <= right.ordinal) left to right else right to left
        return "${convertDizhiToChar(first)}$kind${convertDizhiToChar(second)}"
    }

    private fun addedScores(input: BaziInput, extra: List<TianGan>): YearScores {
        var help = input.help
        var cai = input.caiScore
        var guan = input.guanScore
        var shi = input.shiScore
        var bijie = input.biJieScore
        extra.forEach { gan ->
            when (shiShenUtil.getShiShen(gan, input.dayMaster)) {
                ShiShen.SHISHEN_BI_JIAN, ShiShen.SHISHEN_JIE_CAI -> {
                    bijie += STEM_POINT
                    help += STEM_POINT
                }
                ShiShen.SHISHEN_ZHENG_YIN, ShiShen.SHISHEN_PIAN_YIN -> help += STEM_POINT
                ShiShen.SHISHEN_ZHENG_CAI, ShiShen.SHISHEN_PIAN_CAI -> cai += STEM_POINT
                ShiShen.SHISHEN_ZHENG_GUAN, ShiShen.SHISHEN_QI_SHA -> guan += STEM_POINT
                else -> shi += STEM_POINT
            }
        }
        return YearScores(help, cai, guan, shi, bijie)
    }

    private fun caiIsFloating(input: BaziInput, extra: List<HazardGanZhi>): Boolean {
        val stems = listOf(
            input.pillars[0].gan to input.pillars[0].zhi,
            input.pillars[1].gan to input.pillars[1].zhi,
            input.pillars[3].gan to input.pillars[3].zhi
        ) + extra.map { it.gan to it.zhi }
        val caiStems = stems.filter { isCai(shiShenUtil.getShiShen(it.first, input.dayMaster)) }
        if (caiStems.isEmpty()) return false
        val branches = input.pillars.map { it.zhi } + extra.map { it.zhi }
        return caiStems.none { (gan, seat) -> stemHasRoot(branches, gan, seat) }
    }

    private fun stemHasRoot(branches: List<DiZhi>, gan: TianGan, seat: DiZhi): Boolean {
        val element = getTianGanWuxing(gan)
        if (diZhiUtil.getCanggan(seat).any { getTianGanWuxing(it) == element }) return true
        return branches.any { branch ->
            branch != seat && !isTreasury(branch) && hasMain(branch, element)
        }
    }

    private fun hasMain(branch: DiZhi, element: WuXing): Boolean {
        val cang = diZhiUtil.getCanggan(branch)
        return cang.isNotEmpty() && getTianGanWuxing(cang[0]) == element
    }

    private fun aggregate(signals: List<HazardSignal>): Float {
        if (signals.isEmpty()) return 0f
        val max = signals.maxOf { it.severity }
        return min(1.5f, max * (1f + 0.1f * (signals.size - 1)))
    }

    private fun signal(
        type: HazardType,
        severity: Float,
        reason: String,
        impact: String,
        relief: String?
    ): HazardSignal {
        return HazardSignal(type, type.title, severity.coerceIn(0.01f, 1.5f), reason, impact, relief)
    }

    private fun isCai(god: ShiShen): Boolean {
        return god == ShiShen.SHISHEN_ZHENG_CAI || god == ShiShen.SHISHEN_PIAN_CAI
    }

    private fun isYin(god: ShiShen): Boolean {
        return god == ShiShen.SHISHEN_ZHENG_YIN || god == ShiShen.SHISHEN_PIAN_YIN
    }

    private fun clashes(a: DiZhi, b: DiZhi): Boolean = unordered(a, b) in CHONG
    private fun harms(a: DiZhi, b: DiZhi): Boolean = unordered(a, b) in HAI
    private fun breaks(a: DiZhi, b: DiZhi): Boolean = unordered(a, b) in PO

    private fun unordered(a: DiZhi, b: DiZhi): Pair<DiZhi, DiZhi> {
        return if (a.ordinal <= b.ordinal) a to b else b to a
    }

    private fun isTreasury(branch: DiZhi): Boolean {
        return branch == DiZhi.DIZHI_CHEN || branch == DiZhi.DIZHI_XU ||
            branch == DiZhi.DIZHI_CHOU || branch == DiZhi.DIZHI_WEI
    }

    private fun num(value: Float): String = String.format(Locale.US, "%.2f", value)

    private data class YearScores(
        val help: Float,
        val cai: Float,
        val guan: Float,
        val shi: Float,
        val bijie: Float
    )

}

private val CHONG = branchPairs(
    DiZhi.DIZHI_ZI to DiZhi.DIZHI_WU,
    DiZhi.DIZHI_CHOU to DiZhi.DIZHI_WEI,
    DiZhi.DIZHI_YIN to DiZhi.DIZHI_SHEN,
    DiZhi.DIZHI_MOU to DiZhi.DIZHI_YOU,
    DiZhi.DIZHI_CHEN to DiZhi.DIZHI_XU,
    DiZhi.DIZHI_SI to DiZhi.DIZHI_HAI
)
private val HAI = branchPairs(
    DiZhi.DIZHI_ZI to DiZhi.DIZHI_WEI,
    DiZhi.DIZHI_CHOU to DiZhi.DIZHI_WU,
    DiZhi.DIZHI_YIN to DiZhi.DIZHI_SI,
    DiZhi.DIZHI_MOU to DiZhi.DIZHI_CHEN,
    DiZhi.DIZHI_SHEN to DiZhi.DIZHI_HAI,
    DiZhi.DIZHI_YOU to DiZhi.DIZHI_XU
)
private val PO = branchPairs(
    DiZhi.DIZHI_ZI to DiZhi.DIZHI_YOU,
    DiZhi.DIZHI_YIN to DiZhi.DIZHI_HAI,
    DiZhi.DIZHI_MOU to DiZhi.DIZHI_WU,
    DiZhi.DIZHI_CHEN to DiZhi.DIZHI_CHOU,
    DiZhi.DIZHI_SI to DiZhi.DIZHI_SHEN,
    DiZhi.DIZHI_WEI to DiZhi.DIZHI_XU
)
private val SAN_XING_YIN = setOf(DiZhi.DIZHI_YIN, DiZhi.DIZHI_SI, DiZhi.DIZHI_SHEN)
private val SAN_XING_CHOU = setOf(DiZhi.DIZHI_CHOU, DiZhi.DIZHI_WEI, DiZhi.DIZHI_XU)
private val SELF_XING = setOf(DiZhi.DIZHI_CHEN, DiZhi.DIZHI_WU, DiZhi.DIZHI_YOU, DiZhi.DIZHI_HAI)
private val YANG_REN = mapOf(
    TianGan.TIANGAN_JIA to DiZhi.DIZHI_MOU,
    TianGan.TIANGAN_YI to DiZhi.DIZHI_YIN,
    TianGan.TIANGAN_BING to DiZhi.DIZHI_WU,
    TianGan.TIANGAN_DING to DiZhi.DIZHI_SI,
    TianGan.TIANGAN_WU to DiZhi.DIZHI_WU,
    TianGan.TIANGAN_JI to DiZhi.DIZHI_SI,
    TianGan.TIANGAN_GENG to DiZhi.DIZHI_YOU,
    TianGan.TIANGAN_XIN to DiZhi.DIZHI_SHEN,
    TianGan.TIANGAN_REN to DiZhi.DIZHI_ZI,
    TianGan.TIANGAN_GUI to DiZhi.DIZHI_HAI
)

private fun branchPairs(vararg items: Pair<DiZhi, DiZhi>): Set<Pair<DiZhi, DiZhi>> {
    return items.map { if (it.first.ordinal <= it.second.ordinal) it else it.second to it.first }.toSet()
}

private fun chartInput(data: BaziData): BaziInput {
    val scores = natalScores(data)
    val strength = data.dayMasterStrength
    val provided = data.yongXiJiResult.yongShenName.isNotEmpty()
    val resolved = if (provided) {
        null
    } else {
        YongShenResolver.resolve(
            StrengthInput(
                ratio = strength.ratio,
                level = strength.level,
                deCount = listOf(strength.deLing, strength.deDiScore >= 5f, strength.deShiScore > 0f).count { it },
                caiScore = scores.cai,
                guanScore = scores.guan,
                shiScore = scores.shi,
                biJieScore = scores.bijie,
                yinScore = scores.yin,
                dayMasterWuXing = getTianGanWuxing(data.dayTiangan)
            )
        )
    }
    val yong = if (provided) data.yongXiJiResult.yongShen else resolved!!.yongShen
    val xi = if (provided) data.yongXiJiResult.xiShen ?: yong else resolved!!.xiShen
    val ji = if (provided) data.yongXiJiResult.jiShenList else resolved!!.jiShen
    val pillars = listOf(
        HazardGanZhi(data.yearTiangan, data.yearDizhi),
        HazardGanZhi(data.monthTiangan, data.monthDizhi),
        HazardGanZhi(data.dayTiangan, data.dayDizhi),
        HazardGanZhi(data.hourTiangan, data.hourDizhi)
    )
    return BaziInput(
        pillars = pillars,
        dayMaster = data.dayTiangan,
        help = strength.helpScore,
        drain = strength.drainScore,
        ratio = strength.ratio,
        deCount = listOf(strength.deLing, strength.deDiScore >= 5f, strength.deShiScore > 0f).count { it },
        level = strength.level,
        yongShen = yong,
        xiShen = xi,
        jiShen = ji,
        caiScore = scores.cai,
        guanScore = scores.guan,
        shiScore = scores.shi,
        biJieScore = scores.bijie,
        yinScore = scores.yin,
        zhiCangGan = cangGanMap(),
        chongHeMap = natalRelations(pillars.map { it.zhi }),
        daYunList = chartDaYun(data),
        qiYunAge = data.daYunStartYear
    )
}

private data class NatalScores(
    val cai: Float,
    val guan: Float,
    val shi: Float,
    val bijie: Float,
    val yin: Float
)

private fun natalScores(data: BaziData): NatalScores {
    val config = StrengthConfig()
    val shiShenUtil = ShiShenUtil()
    val diZhiUtil = DiZhiUtil()
    val day = data.dayTiangan
    val branches = listOf(data.yearDizhi, data.monthDizhi, data.dayDizhi, data.hourDizhi)
    val monthMain = shiShenUtil.getShiShen(diZhiUtil.getCanggan(branches[1])[0], day)
    val monthHelps = isHelpGod(monthMain)
    val boost = when {
        isBiJieGod(monthMain) -> config.lingDangLing
        isYinGod(monthMain) -> config.lingSheng
        else -> config.lingShiLing
    }
    var cai = 0f
    var guan = 0f
    var shi = 0f
    var bijie = 0f
    var yin = 0f
    if (isBiJieGod(monthMain)) bijie += config.deLingBiJie
    if (isYinGod(monthMain)) yin += config.deLingYin
    branches.forEachIndexed { index, branch ->
        diZhiUtil.getCanggan(branch).forEachIndexed { qi, gan ->
            if (index == 1 && qi == 0 && monthHelps) return@forEachIndexed
            var raw = config.diZhiBase * cangRatio(branch, qi, config)
            if (index == 1) raw *= boost
            when (shiShenUtil.getShiShen(gan, day)) {
                ShiShen.SHISHEN_BI_JIAN, ShiShen.SHISHEN_JIE_CAI -> bijie += raw
                ShiShen.SHISHEN_ZHENG_YIN, ShiShen.SHISHEN_PIAN_YIN -> yin += raw
                ShiShen.SHISHEN_ZHENG_CAI, ShiShen.SHISHEN_PIAN_CAI -> cai += raw
                ShiShen.SHISHEN_ZHENG_GUAN, ShiShen.SHISHEN_QI_SHA -> guan += raw
                else -> shi += raw
            }
        }
    }
    val calculator = SupportRatioDayMasterCalculator(config)
    listOf(0 to data.yearTiangan, 1 to data.monthTiangan, 3 to data.hourTiangan).forEach { (pillar, gan) ->
        val raw = calculator.stemScore(data, gan, pillar)
        when (shiShenUtil.getShiShen(gan, day)) {
            ShiShen.SHISHEN_BI_JIAN, ShiShen.SHISHEN_JIE_CAI -> bijie += raw
            ShiShen.SHISHEN_ZHENG_YIN, ShiShen.SHISHEN_PIAN_YIN -> yin += raw
            ShiShen.SHISHEN_ZHENG_CAI, ShiShen.SHISHEN_PIAN_CAI -> cai += raw
            ShiShen.SHISHEN_ZHENG_GUAN, ShiShen.SHISHEN_QI_SHA -> guan += raw
            else -> shi += raw
        }
    }
    return NatalScores(cai, guan, shi, bijie, yin)
}

private fun cangRatio(branch: DiZhi, qi: Int, config: StrengthConfig): Float {
    val pure = branch == DiZhi.DIZHI_ZI || branch == DiZhi.DIZHI_MOU || branch == DiZhi.DIZHI_YOU
    if (qi == 0 && pure) return 1f
    return when (qi) {
        0 -> config.cangMain
        1 -> config.cangMiddle
        else -> config.cangRemainder
    }
}

private fun cangGanMap(): Map<DiZhi, List<HazardCangGan>> {
    val diZhiUtil = DiZhiUtil()
    return DiZhi.values().associateWith { branch ->
        diZhiUtil.getCanggan(branch).mapIndexed { qi, gan ->
            val weight = when (qi) {
                0 -> 1f
                1 -> 0.5f
                else -> 0.3f
            }
            HazardCangGan(gan, weight)
        }
    }
}

private fun natalRelations(branches: List<DiZhi>): ChongHeResult {
    val chong = mutableListOf<String>()
    val hai = mutableListOf<String>()
    val po = mutableListOf<String>()
    val diZhiUtil = DiZhiUtil()
    for (i in branches.indices) {
        for (j in i + 1 until branches.size) {
            val a = convertDizhiToChar(branches[i])
            val b = convertDizhiToChar(branches[j])
            if (diZhiUtil.isDiZhiChong(branches[i], branches[j])) chong += "$a${b}冲"
            if (diZhiUtil.isDiZhiHai(branches[i], branches[j])) hai += "$a${b}害"
        }
    }
    return ChongHeResult(chong, hai, po)
}

private fun chartDaYun(data: BaziData): List<HazardDaYun> {
    val util = DaYunUtil()
    val firstYear = when {
        data.daYunFirstYear > 0 -> data.daYunFirstYear
        data.birthDateYear > 0 -> data.birthDateYear
        else -> 1984
    }
    return (0 until 6).map { index ->
        val pillar = util.getDaYun(index + 1, data)
        val startYear = firstYear + index * 10
        val startAge = data.daYunStartYear + index * 10
        HazardDaYun(
            ganZhi = HazardGanZhi(pillar.tg, pillar.dz),
            startAge = startAge,
            endAge = startAge + 9,
            startYear = startYear,
            liuNian = (0 until 10).map { offset -> ganZhiOfYear(startYear + offset) }
        )
    }
}

internal fun ganZhiOfYear(year: Int): HazardGanZhi {
    val stem = Math.floorMod(year - 4, 10)
    val branch = Math.floorMod(year - 4, 12)
    return HazardGanZhi(TianGan.values()[stem], DiZhi.values()[branch])
}

private fun isBiJieGod(god: ShiShen): Boolean {
    return god == ShiShen.SHISHEN_BI_JIAN || god == ShiShen.SHISHEN_JIE_CAI
}

private fun isYinGod(god: ShiShen): Boolean {
    return god == ShiShen.SHISHEN_ZHENG_YIN || god == ShiShen.SHISHEN_PIAN_YIN
}

private fun isHelpGod(god: ShiShen): Boolean = isBiJieGod(god) || isYinGod(god)
