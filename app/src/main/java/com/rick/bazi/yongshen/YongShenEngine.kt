package com.rick.bazi.yongshen

import com.rick.bazi.data.BaziData
import com.rick.bazi.data.BaziGeJu
import com.rick.bazi.data.DiZhi
import com.rick.bazi.data.TianGan
import com.rick.bazi.data.WuXing
import com.rick.bazi.model.DayMasterStrength
import com.rick.bazi.model.StrengthLevel
import com.rick.bazi.util.BaziFormatter.convertDizhiToChar
import com.rick.bazi.util.BaziFormatter.convertTianganToChar
import com.rick.bazi.util.BaziFormatter.getTianGanWuxing
import com.rick.bazi.util.DiZhiUtil
import com.rick.bazi.util.PlanAStandardStrategy
import com.rick.bazi.util.StrengthInput
import com.rick.bazi.util.WuXingExt
import com.rick.bazi.util.keWo
import com.rick.bazi.util.shengWo
import com.rick.bazi.util.woKe
import com.rick.bazi.util.woSheng
import kotlin.math.abs

enum class ShenFen { YONG_SHEN, XI_SHEN, XIAN_SHEN, JI_SHEN }

enum class StrategyId { LEGACY, TONG_GUAN, FU_YI, TIAOHOU_FIRST }

data class WuXingPower(
    val mu: Float,
    val huo: Float,
    val tu: Float,
    val jin: Float,
    val shui: Float
) {
    fun get(wx: WuXing): Float = when (wx) {
        WuXing.WUXING_MU -> mu
        WuXing.WUXING_HUO -> huo
        WuXing.WUXING_TU -> tu
        WuXing.WUXING_JIN -> jin
        WuXing.WUXING_SHUI -> shui
    }

    fun total(): Float = mu + huo + tu + jin + shui
}

data class ShenIdentity(
    val wx: WuXing,
    val fen: ShenFen,
    val tags: Set<String> = emptySet()
)

data class YongShenResult(
    val strategy: StrategyId,
    val yong: WuXing?,
    val xi: List<WuXing>,
    val xian: List<WuXing>,
    val ji: List<WuXing>,
    val identities: Map<WuXing, ShenIdentity>,
    val source: WuXing?,
    val blocked: List<String>,
    val trace: List<String>,
    val strength: DayMasterStrength? = null,
    val geJu: BaziGeJu? = null,
    val character: String = "",
    val careers: List<String> = emptyList(),
    val sixRelations: List<Pair<String, String>> = emptyList()
)

interface YongShenStrategy {
    val id: StrategyId
    fun select(bazi: BaziData): YongShenResult
}

object StrategyFactory {
    fun get(id: StrategyId): YongShenStrategy = when (id) {
        StrategyId.LEGACY -> LegacyStrategy()
        StrategyId.TONG_GUAN -> TongGuanStrategy()
        StrategyId.FU_YI -> FuYiStrategy()
        StrategyId.TIAOHOU_FIRST -> TiaohouFirstStrategy()
    }
}

fun calcWuXingPower(bazi: BaziData): WuXingPower {
    val scores = mutableMapOf<WuXing, Float>()
    WuXing.values().forEach { scores[it] = 0f }
    val branches = listOf(bazi.yearDizhi, bazi.monthDizhi, bazi.dayDizhi, bazi.hourDizhi)
    val stems = listOf(bazi.yearTiangan, bazi.monthTiangan, bazi.hourTiangan)
    val diZhiUtil = DiZhiUtil()
    stems.forEach { gan ->
        val wx = getTianGanWuxing(gan)
        val rooted = branches.any { branch ->
            diZhiUtil.getCanggan(branch).any { getTianGanWuxing(it) == wx }
        }
        val weight = if (rooted) 1.5f * 1.2f else 1.5f
        scores[wx] = scores.getValue(wx) + weight
    }
    branches.forEachIndexed { index, branch ->
        val monthFactor = if (index == 1) 1.3f else 1f
        diZhiUtil.getCanggan(branch).forEachIndexed { qi, gan ->
            val layer = when (qi) {
                0 -> 1.0f
                1 -> 0.5f
                else -> 0.3f
            }
            val wx = getTianGanWuxing(gan)
            scores[wx] = scores.getValue(wx) + layer * monthFactor
        }
    }
    val power = WuXingPower(
        mu = scores.getValue(WuXing.WUXING_MU),
        huo = scores.getValue(WuXing.WUXING_HUO),
        tu = scores.getValue(WuXing.WUXING_TU),
        jin = scores.getValue(WuXing.WUXING_JIN),
        shui = scores.getValue(WuXing.WUXING_SHUI)
    )
    bazi.wuXingPower = power
    return power
}

class TiaohouFirstStrategy : YongShenStrategy {
    override val id = StrategyId.TIAOHOU_FIRST
    private val trace = mutableListOf<String>()

    override fun select(bazi: BaziData): YongShenResult {
        trace.clear()
        calcWuXingPower(bazi)
        val tiaohou = tryTiaohou(bazi)
        if (tiaohou != null) {
            log("[调候] 命中调候用神=${wxName(tiaohou.yong)}，生源=${tiaohou.source?.let { wxName(it) } ?: "无"}")
            return write(bazi, tiaohou, setOf("调候用神"))
        }
        log("[调候] 无法确定用神(无匹配/从格未成), 进入通关")
        val tongGuan = tryTongGuan(bazi)
        if (tongGuan != null) {
            log("[通关] 命中通关神=${wxName(tongGuan.yong)}")
            return write(bazi, tongGuan, setOf("通关神"))
        }
        log("[通关] 无对峙可通, 进入衰旺")
        val fuYi = tryFuYi(bazi)
        log("[衰旺] 身${fuYi.strength} → 用神=${wxName(fuYi.yong)}")
        return write(bazi, fuYi, setOf("衰旺喜"))
    }

    private fun tryTiaohou(bazi: BaziData): LevelPick? {
        if (bazi.monthDizhi in mildMonths) return null
        if (bazi.dayTiangan == TianGan.TIANGAN_YI && bazi.monthDizhi in winterMonths) {
            return winterYiWood(bazi)
        }
        val rule = pickTiaohouCandidate(bazi.dayTiangan, bazi.monthDizhi) ?: return null
        tryCongGe(bazi, rule.zhu)?.let { return it }
        return applyTiaohouRule(bazi, rule)
    }

    private fun winterYiWood(bazi: BaziData): LevelPick {
        val stems = listOf(bazi.yearTiangan, bazi.monthTiangan, bazi.hourTiangan)
        val bingTou = stems.any { it == TianGan.TIANGAN_BING }
        val fireRoot = hasGenAny(bazi, WuXing.WUXING_HUO)
        if (bingTou && fireRoot) {
            val fireHot = power(bazi, WuXing.WUXING_HUO) > power(bazi, WuXing.WUXING_TU) * 2f &&
                power(bazi, WuXing.WUXING_HUO) > bazi.wuXingPower!!.total() * 0.35f
            val yong = WuXing.WUXING_TU
            val blocked = blockedOf(bazi, yong)
            return if (fireHot) {
                LevelPick(yong, emptyList(), listOf(WuXing.WUXING_HUO), shengWo(yong), blocked, "强")
            } else {
                LevelPick(
                    yong,
                    listOf(WuXing.WUXING_HUO),
                    listOf(WuXing.WUXING_SHUI),
                    shengWo(yong),
                    blocked,
                    "强"
                )
            }
        }
        val waterFrame = hasSanHui(bazi, WuXing.WUXING_SHUI)
        val woodRoot = hasBenQiRoot(bazi, WuXing.WUXING_MU)
        val fireCanHelp = stems.any { getTianGanWuxing(it) == WuXing.WUXING_HUO } &&
            hasBenQiRoot(bazi, WuXing.WUXING_HUO)
        if (waterFrame && !woodRoot && !fireCanHelp) {
            val yong = WuXing.WUXING_SHUI
            return LevelPick(yong, emptyList(), listOf(WuXing.WUXING_HUO), shengWo(yong), blockedOf(bazi, yong), "从")
        }
        val yong = WuXing.WUXING_HUO
        return LevelPick(yong, emptyList(), listOf(WuXing.WUXING_SHUI), shengWo(yong), blockedOf(bazi, yong), "弱")
    }

    private fun applyTiaohouRule(bazi: BaziData, rule: TiaohouRule): LevelPick {
        val source = shengWo(rule.zhu)
        val satisfied = isTouGan(bazi, rule.zhu) && hasGenAny(bazi, rule.zhu)
        val yong = if (satisfied && rule.fu != null && rule.fu != source) rule.fu else rule.zhu
        val xi = linkedSetOf<WuXing>()
        if (yong != rule.zhu) xi += rule.zhu
        val yongSource = shengWo(yong)
        val blocked = blockedOf(bazi, yong)
        val needSource = !isTouGan(bazi, yong) || !hasGenAny(bazi, yong) || blocked.isNotEmpty() || rule.fu == source
        if (needSource && yongSource != yong) xi += yongSource
        val ji = finishJi(bazi, yong, xi, climateJi(bazi.monthDizhi))
        return LevelPick(yong, xi.toList(), ji, yongSource, blocked, null)
    }

    private fun tryCongGe(bazi: BaziData, tiaohou: WuXing): LevelPick? {
        val day = getTianGanWuxing(bazi.dayTiangan)
        if (hasBenQiRoot(bazi, day)) return null
        val frame = sanHuiOf(bazi) ?: return null
        if (frame == day) return null
        val counter = keWo(frame)
        val framePower = power(bazi, frame)
        if (framePower <= 0f || power(bazi, counter) > framePower * 0.25f) return null
        if (power(bazi, tiaohou) > framePower * 0.2f) return null
        return LevelPick(frame, emptyList(), listOf(tiaohou), shengWo(frame), blockedOf(bazi, frame), "从")
    }

    private fun write(bazi: BaziData, pick: LevelPick, yongTags: Set<String>): YongShenResult {
        val result = YongShenPortrait.attach(
            bazi,
            buildResult(id, pick, yongTags, trace.toList()),
            pick.strength
        )
        bazi.yongShenResult = result
        bazi.yongShenPickMode = id.name
        return result
    }

    private fun log(line: String) {
        trace += line
        println(line)
    }
}

class TongGuanStrategy : YongShenStrategy {
    override val id = StrategyId.TONG_GUAN

    override fun select(bazi: BaziData): YongShenResult {
        calcWuXingPower(bazi)
        val tongGuan = tryTongGuan(bazi)
        val trace = mutableListOf<String>()
        val pick = if (tongGuan != null) {
            trace += "[通关] 命中通关神=${wxName(tongGuan.yong)}"
            tongGuan
        } else {
            trace += "[通关] 无对峙可通, 进入衰旺"
            val fuYi = tryFuYi(bazi)
            trace += "[衰旺] 身${fuYi.strength} → 用神=${wxName(fuYi.yong)}"
            fuYi
        }
        trace.forEach { println(it) }
        val tags = if (tongGuan != null) setOf("通关神") else setOf("衰旺喜")
        val result = buildResult(id, pick, tags, trace)
        bazi.yongShenResult = result
        bazi.yongShenPickMode = id.name
        return result
    }
}

class FuYiStrategy : YongShenStrategy {
    override val id = StrategyId.FU_YI

    override fun select(bazi: BaziData): YongShenResult {
        calcWuXingPower(bazi)
        val pick = tryFuYi(bazi)
        val line = "[衰旺] 身${pick.strength} → 用神=${wxName(pick.yong)}"
        println(line)
        val result = buildResult(id, pick, setOf("衰旺喜"), listOf(line))
        bazi.yongShenResult = result
        bazi.yongShenPickMode = id.name
        return result
    }
}

class LegacyStrategy : YongShenStrategy {
    override val id = StrategyId.LEGACY

    override fun select(bazi: BaziData): YongShenResult {
        calcWuXingPower(bazi)
        val day = getTianGanWuxing(bazi.dayTiangan)
        val help = power(bazi, day) + power(bazi, shengWo(day))
        val drain = power(bazi, woSheng(day)) + power(bazi, woKe(day)) + power(bazi, keWo(day))
        val ratio = if (help + drain == 0f) 0f else help / (help + drain)
        val level = when {
            ratio >= 0.65f -> StrengthLevel.STRONG
            ratio >= 0.55f -> StrengthLevel.SLIGHTLY_STRONG
            ratio >= 0.45f -> StrengthLevel.BALANCED
            ratio >= 0.35f -> StrengthLevel.SLIGHTLY_WEAK
            else -> StrengthLevel.WEAK
        }
        val legacy = PlanAStandardStrategy().resolve(
            StrengthInput(
                ratio = ratio,
                level = level,
                deCount = 0,
                caiScore = power(bazi, woKe(day)),
                guanScore = power(bazi, keWo(day)),
                shiScore = power(bazi, woSheng(day)),
                biJieScore = power(bazi, day),
                yinScore = power(bazi, shengWo(day)),
                dayMasterWuXing = day
            )
        )
        val pick = LevelPick(
            yong = legacy.yongShen,
            xi = listOf(legacy.xiShen),
            ji = legacy.jiShen,
            source = null,
            blocked = emptyList(),
            strength = level.name
        )
        val line = "[旧逻辑] ${legacy.reason}"
        println(line)
        val result = buildResult(id, pick, setOf("衰旺喜"), listOf(line))
        bazi.yongShenResult = result
        bazi.yongShenPickMode = id.name
        return result
    }
}

private data class TiaohouRule(val zhu: WuXing, val fu: WuXing?, val desc: String)

private data class LevelPick(
    val yong: WuXing,
    val xi: List<WuXing>,
    val ji: List<WuXing>,
    val source: WuXing?,
    val blocked: List<String>,
    val strength: String?
)

private val mildMonths = setOf(
    DiZhi.DIZHI_YIN, DiZhi.DIZHI_MOU, DiZhi.DIZHI_CHEN,
    DiZhi.DIZHI_SHEN, DiZhi.DIZHI_YOU, DiZhi.DIZHI_XU
)

private val winterMonths = setOf(DiZhi.DIZHI_HAI, DiZhi.DIZHI_ZI, DiZhi.DIZHI_CHOU)

private val clashPairs = listOf(
    WuXing.WUXING_JIN to WuXing.WUXING_MU,
    WuXing.WUXING_SHUI to WuXing.WUXING_HUO,
    WuXing.WUXING_MU to WuXing.WUXING_TU,
    WuXing.WUXING_HUO to WuXing.WUXING_JIN,
    WuXing.WUXING_TU to WuXing.WUXING_SHUI
)

private val sanHui = listOf(
    setOf(DiZhi.DIZHI_YIN, DiZhi.DIZHI_MOU, DiZhi.DIZHI_CHEN) to WuXing.WUXING_MU,
    setOf(DiZhi.DIZHI_SI, DiZhi.DIZHI_WU, DiZhi.DIZHI_WEI) to WuXing.WUXING_HUO,
    setOf(DiZhi.DIZHI_SHEN, DiZhi.DIZHI_YOU, DiZhi.DIZHI_XU) to WuXing.WUXING_JIN,
    setOf(DiZhi.DIZHI_HAI, DiZhi.DIZHI_ZI, DiZhi.DIZHI_CHOU) to WuXing.WUXING_SHUI
)

private val liuHe = listOf(
    DiZhi.DIZHI_ZI to DiZhi.DIZHI_CHOU,
    DiZhi.DIZHI_YIN to DiZhi.DIZHI_HAI,
    DiZhi.DIZHI_MOU to DiZhi.DIZHI_XU,
    DiZhi.DIZHI_CHEN to DiZhi.DIZHI_YOU,
    DiZhi.DIZHI_SI to DiZhi.DIZHI_SHEN,
    DiZhi.DIZHI_WU to DiZhi.DIZHI_WEI
)

private val stemHe = listOf(
    TianGan.TIANGAN_JIA to TianGan.TIANGAN_JI,
    TianGan.TIANGAN_YI to TianGan.TIANGAN_GENG,
    TianGan.TIANGAN_BING to TianGan.TIANGAN_XIN,
    TianGan.TIANGAN_DING to TianGan.TIANGAN_REN,
    TianGan.TIANGAN_WU to TianGan.TIANGAN_GUI
)

private val qiongTong = tiaohouTable(
    "火水金火金水水火水火水金火金火火金水金火火金火金",
    "火水火水水火水金水火水火火水水火水金火土火土火土",
    "水金水土水木水金水金水金水土水水木水木土水土水木",
    "木金金木木金木水水金木水木金木金木金木金木金木金",
    "火木火木木水木火水木水火火水火水木火木火火木火木",
    "火木木水火水水火水火水火火水火水木火火木火木火木",
    "土火火木木火水土水水火木火木火木木水火火火木火火",
    "土金水木水木水木水土水金水木水木水木水火火水火水",
    "金火土金木金金水水金金木土火木金木火土火土火火木",
    "金火金金火金金水金金金金火火火金金木金金火金火火"
)

private val zaoHua = qiongTong.toMutableMap().apply {
    this[TianGan.TIANGAN_JIA to DiZhi.DIZHI_YIN] = WuXing.WUXING_HUO to WuXing.WUXING_JIN
}

private val qiongTongAlt = qiongTong.toMutableMap().apply {
    this[TianGan.TIANGAN_BING to DiZhi.DIZHI_ZI] = WuXing.WUXING_SHUI to WuXing.WUXING_MU
}

private val tiaohouTables = listOf(qiongTong, zaoHua, qiongTongAlt)

private fun pickTiaohouCandidate(dayGan: TianGan, monthZhi: DiZhi): TiaohouRule? {
    val votes = mutableMapOf<WuXing, Float>()
    tiaohouTables.forEach { table ->
        val cell = table[dayGan to monthZhi] ?: return@forEach
        votes[cell.first] = (votes[cell.first] ?: 0f) + 1f
        cell.second?.let { fu -> votes[fu] = (votes[fu] ?: 0f) + 0.4f }
    }
    if (votes.isEmpty()) return null
    val ranked = votes.entries.sortedByDescending { it.value }
    val zhu = ranked.first().key
    val fu = ranked.drop(1).firstOrNull { it.key != zhu }?.key
    return TiaohouRule(zhu, fu, "三表加权")
}

private fun tryTongGuan(bazi: BaziData): LevelPick? {
    val power = bazi.wuXingPower ?: return null
    val hit = clashPairs
        .filter { (a, b) -> canClash(bazi, a) && canClash(bazi, b) && isDuiZhi(power, a, b) }
        .minByOrNull { (a, b) -> abs(power.get(a) - power.get(b)) }
        ?: return null
    val bridge = tongGuanShen(hit.first, hit.second)
    val ji = finishJi(bazi, bridge, emptyList(), emptyList(), hit)
    return LevelPick(bridge, emptyList(), ji, shengWo(bridge), blockedOf(bazi, bridge), null)
}

private fun tryFuYi(bazi: BaziData): LevelPick {
    val day = getTianGanWuxing(bazi.dayTiangan)
    val help = power(bazi, day) + power(bazi, shengWo(day))
    val drain = power(bazi, woSheng(day)) + power(bazi, woKe(day)) + power(bazi, keWo(day))
    val ratio = if (help + drain == 0f) 0f else help / (help + drain)
    val drainGods = listOf(keWo(day), woSheng(day), woKe(day))
    val helpGods = listOf(shengWo(day), day)
    return when {
        ratio >= 0.55f -> {
            val ranked = drainGods.sortedByDescending { power(bazi, it) }
            LevelPick(ranked[0], ranked.drop(1), helpGods, null, emptyList(), "强")
        }
        ratio <= 0.45f -> {
            val yong = if (power(bazi, shengWo(day)) >= power(bazi, day)) shengWo(day) else day
            val xi = helpGods.filter { it != yong }
            LevelPick(yong, xi, drainGods, null, emptyList(), "弱")
        }
        else -> {
            val ranked = WuXing.values().sortedBy { power(bazi, it) }
            val yong = ranked.first()
            val mean = bazi.wuXingPower!!.total() / 5f
            val rawJi = WuXing.values().filter { it != yong && power(bazi, it) > mean * 1.4f }
            val ji = finishJi(bazi, yong, emptyList(), rawJi)
            LevelPick(yong, emptyList(), ji, null, emptyList(), "中和")
        }
    }
}

private fun finishJi(
    bazi: BaziData,
    yong: WuXing,
    xi: Collection<WuXing>,
    ji: List<WuXing>,
    clash: Pair<WuXing, WuXing>? = null
): List<WuXing> {
    val blocked = setOf(yong) + xi
    val kept = ji.filter { it !in blocked }.distinct()
    if (kept.isNotEmpty()) return kept
    clash?.let { (left, right) ->
        listOf(left, right).firstOrNull { it == keWo(yong) && it !in blocked }?.let { return listOf(it) }
        listOf(left, right)
            .filter { it !in blocked }
            .maxByOrNull { power(bazi, it) }
            ?.let { return listOf(it) }
    }
    val attack = keWo(yong)
    if (attack !in blocked) return listOf(attack)
    return WuXing.values()
        .filter { it !in blocked }
        .maxByOrNull { power(bazi, it) }
        ?.let { listOf(it) }
        ?: emptyList()
}

private fun isDuiZhi(power: WuXingPower, a: WuXing, b: WuXing): Boolean {
    val left = power.get(a)
    val right = power.get(b)
    val total = power.total()
    if (total <= 0f) return false
    if (left < total * 0.18f || right < total * 0.18f) return false
    return abs(left - right) <= maxOf(left, right) * 0.35f
}

private fun tongGuanShen(a: WuXing, b: WuXing): WuXing {
    return when {
        setOf(a, b) == setOf(WuXing.WUXING_JIN, WuXing.WUXING_MU) -> WuXing.WUXING_SHUI
        setOf(a, b) == setOf(WuXing.WUXING_SHUI, WuXing.WUXING_HUO) -> WuXing.WUXING_MU
        setOf(a, b) == setOf(WuXing.WUXING_MU, WuXing.WUXING_TU) -> WuXing.WUXING_HUO
        setOf(a, b) == setOf(WuXing.WUXING_HUO, WuXing.WUXING_JIN) -> WuXing.WUXING_TU
        else -> WuXing.WUXING_JIN
    }
}

private fun buildResult(
    strategy: StrategyId,
    pick: LevelPick,
    yongTags: Set<String>,
    trace: List<String>
): YongShenResult {
    val xi = pick.xi.filter { it != pick.yong }.distinct()
    val ji = pick.ji.filter { it != pick.yong && it !in xi }.distinct()
    val tags = yongTags.toMutableSet()
    pick.blocked.forEach { item ->
        when {
            item.startsWith("合绊") -> tags += "合绊"
            item.startsWith("根被冲") -> tags += "根被冲"
            item.startsWith("根被合化") -> tags += "根被合化"
        }
    }
    val identities = mutableMapOf<WuXing, ShenIdentity>()
    identities[pick.yong] = ShenIdentity(pick.yong, ShenFen.YONG_SHEN, tags)
    xi.forEach { wx ->
        val xiTags = if (wx == pick.source) setOf("调候生源") else emptySet()
        identities[wx] = ShenIdentity(wx, ShenFen.XI_SHEN, xiTags)
    }
    ji.forEach { identities[it] = ShenIdentity(it, ShenFen.JI_SHEN) }
    val xian = WuXing.values().filter { it !in identities }
    xian.forEach { identities[it] = ShenIdentity(it, ShenFen.XIAN_SHEN) }
    return YongShenResult(
        strategy = strategy,
        yong = pick.yong,
        xi = xi,
        xian = xian,
        ji = ji,
        identities = identities,
        source = pick.source,
        blocked = pick.blocked,
        trace = trace
    )
}

private fun climateJi(month: DiZhi): List<WuXing> {
    return when (month) {
        DiZhi.DIZHI_HAI, DiZhi.DIZHI_ZI, DiZhi.DIZHI_CHOU -> listOf(WuXing.WUXING_SHUI)
        DiZhi.DIZHI_SI, DiZhi.DIZHI_WU, DiZhi.DIZHI_WEI -> listOf(WuXing.WUXING_HUO, WuXing.WUXING_TU)
        else -> emptyList()
    }
}

private fun isTouGan(bazi: BaziData, wx: WuXing): Boolean {
    return stems(bazi).any { getTianGanWuxing(it) == wx }
}

private fun hasGenAny(bazi: BaziData, wx: WuXing): Boolean {
    return branches(bazi).any { branch ->
        DiZhiUtil().getCanggan(branch).any { getTianGanWuxing(it) == wx }
    }
}

private fun hasBenQiRoot(bazi: BaziData, wx: WuXing): Boolean {
    return benQiCount(bazi, wx) > 0
}

private fun canClash(bazi: BaziData, wx: WuXing): Boolean {
    val roots = benQiCount(bazi, wx)
    if (roots == 0) return false
    val exposed = listOf(bazi.yearTiangan, bazi.monthTiangan, bazi.hourTiangan)
        .any { getTianGanWuxing(it) == wx }
    return exposed || roots >= 2
}

private fun benQiCount(bazi: BaziData, wx: WuXing): Int {
    return branches(bazi).count { branch ->
        val cang = DiZhiUtil().getCanggan(branch)
        cang.isNotEmpty() && getTianGanWuxing(cang[0]) == wx
    }
}

private fun hasSanHui(bazi: BaziData, wx: WuXing): Boolean {
    return sanHuiOf(bazi) == wx
}

private fun sanHuiOf(bazi: BaziData): WuXing? {
    val present = branches(bazi).toSet()
    return sanHui.firstOrNull { (need, _) -> need.all { it in present } }?.second
}

private fun blockedOf(bazi: BaziData, yong: WuXing): List<String> {
    val found = mutableListOf<String>()
    val stemList = listOf(bazi.yearTiangan, bazi.monthTiangan, bazi.hourTiangan)
    stemHe.forEach { (left, right) ->
        if (left in stemList && right in stemList) {
            if (getTianGanWuxing(left) == yong || getTianGanWuxing(right) == yong) {
                found += "合绊:${convertTianganToChar(left)}${convertTianganToChar(right)}"
            }
        }
    }
    val branchList = branches(bazi)
    branchList.forEach { root ->
        if (!branchHas(root, yong)) return@forEach
        branchList.forEach { other ->
            if (root != other && DiZhiUtil().isDiZhiChong(root, other)) {
                found += "根被冲:${convertDizhiToChar(root)}${convertDizhiToChar(other)}"
            }
        }
    }
    liuHe.forEach { (left, right) ->
        if (left in branchList && right in branchList) {
            val heElement = DiZhiUtil().get6HeWuXingByDiZhi(left)
            val rootSide = when {
                branchHas(left, yong) -> left
                branchHas(right, yong) -> right
                else -> null
            }
            if (rootSide != null && heElement != yong) {
                found += "根被合化:${convertDizhiToChar(left)}${convertDizhiToChar(right)}"
            }
        }
    }
    return found.distinct()
}

private fun branchHas(branch: DiZhi, wx: WuXing): Boolean {
    return DiZhiUtil().getCanggan(branch).any { getTianGanWuxing(it) == wx }
}

private fun stems(bazi: BaziData): List<TianGan> {
    return listOf(bazi.yearTiangan, bazi.monthTiangan, bazi.dayTiangan, bazi.hourTiangan)
}

private fun branches(bazi: BaziData): List<DiZhi> {
    return listOf(bazi.yearDizhi, bazi.monthDizhi, bazi.dayDizhi, bazi.hourDizhi)
}

private fun power(bazi: BaziData, wx: WuXing): Float {
    return bazi.wuXingPower?.get(wx) ?: 0f
}

private fun wxName(wx: WuXing): String = WuXingExt.getWuXingText(wx)

private fun tiaohouTable(vararg rows: String): Map<Pair<TianGan, DiZhi>, Pair<WuXing, WuXing?>> {
    val stems = listOf(
        TianGan.TIANGAN_JIA, TianGan.TIANGAN_YI, TianGan.TIANGAN_BING, TianGan.TIANGAN_DING,
        TianGan.TIANGAN_WU, TianGan.TIANGAN_JI, TianGan.TIANGAN_GENG, TianGan.TIANGAN_XIN,
        TianGan.TIANGAN_REN, TianGan.TIANGAN_GUI
    )
    val months = listOf(
        DiZhi.DIZHI_YIN, DiZhi.DIZHI_MOU, DiZhi.DIZHI_CHEN, DiZhi.DIZHI_SI,
        DiZhi.DIZHI_WU, DiZhi.DIZHI_WEI, DiZhi.DIZHI_SHEN, DiZhi.DIZHI_YOU,
        DiZhi.DIZHI_XU, DiZhi.DIZHI_HAI, DiZhi.DIZHI_ZI, DiZhi.DIZHI_CHOU
    )
    require(rows.size == stems.size)
    val table = mutableMapOf<Pair<TianGan, DiZhi>, Pair<WuXing, WuXing?>>()
    rows.forEachIndexed { stemIndex, text ->
        require(text.length == months.size * 2) { "调候行长度应为24: $text" }
        months.forEachIndexed { monthIndex, month ->
            val zhu = wxOf(text[monthIndex * 2])
            val fu = wxOf(text[monthIndex * 2 + 1])
            table[stems[stemIndex] to month] = zhu to fu
        }
    }
    return table
}

private fun wxOf(char: Char): WuXing {
    return when (char) {
        '木' -> WuXing.WUXING_MU
        '火' -> WuXing.WUXING_HUO
        '土' -> WuXing.WUXING_TU
        '金' -> WuXing.WUXING_JIN
        '水' -> WuXing.WUXING_SHUI
        else -> error("未知五行 $char")
    }
}
