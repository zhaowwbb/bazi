package com.rick.bazi.util

import com.rick.bazi.data.WuXing
import com.rick.bazi.model.StrengthLevel

data class StrengthInput(
    val ratio: Float,
    val level: StrengthLevel,
    val deCount: Int,
    val caiScore: Float,
    val guanScore: Float,
    val shiScore: Float,
    val biJieScore: Float,
    val yinScore: Float,
    val dayMasterWuXing: WuXing
)

data class YongShenResult(
    val yongShen: WuXing,
    val xiShen: WuXing,
    val jiShen: List<WuXing>,
    val neutral: List<WuXing>,
    val reason: String
)

interface YongShenStrategy {
    val name: String
    fun resolve(input: StrengthInput): YongShenResult
}

class PlanAStandardStrategy : YongShenStrategy {
    override val name = "方案A-标准"

    override fun resolve(input: StrengthInput): YongShenResult {
        return when (input.level) {
            StrengthLevel.ZHUAN_WANG -> prosperous(input)
            StrengthLevel.STRONG, StrengthLevel.SLIGHTLY_STRONG, StrengthLevel.FOLLOW -> strong(input)
            StrengthLevel.BALANCED -> balanced(input)
            StrengthLevel.SLIGHTLY_WEAK, StrengthLevel.WEAK -> weak(input)
        }
    }

    private fun strong(input: StrengthInput): YongShenResult {
        val day = input.dayMasterWuXing
        val ranked = listOf(
            woKe(day) to input.caiScore,
            keWo(day) to input.guanScore,
            woSheng(day) to input.shiScore
        ).sortedByDescending { it.second }
        val yong = ranked[0].first
        val xi = ranked[1].first
        val ji = listOf(day, shengWo(day))
        return YongShenResult(
            yong, xi, ji, listOf(ranked[2].first),
            "身强，用克泄耗最强之${WuXingExt.getWuXingText(yong)}"
        )
    }

    private fun weak(input: StrengthInput): YongShenResult {
        val day = input.dayMasterWuXing
        val yin = shengWo(day)
        return YongShenResult(
            yin, day,
            listOf(keWo(day), woKe(day), woSheng(day)),
            emptyList(),
            "身弱，用印${WuXingExt.getWuXingText(yin)}"
        )
    }

    private fun balanced(input: StrengthInput): YongShenResult {
        val scores = elementScores(input)
        val ranked = scores.entries.sortedWith(compareBy({ it.value }, { cycle.indexOf(it.key) }))
        val yong = ranked.first().key
        val xi = ranked.drop(1).first().key
        val mean = scores.values.average().toFloat()
        val ji = scores.filter { it.key != yong && it.key != xi && it.value > mean }.keys.toList()
        val neutral = scores.keys.filter { it != yong && it != xi && it !in ji }
        return YongShenResult(
            yong, xi, ji, neutral,
            "中和，用全局最缺之${WuXingExt.getWuXingText(yong)}"
        )
    }

    private fun prosperous(input: StrengthInput): YongShenResult {
        val day = input.dayMasterWuXing
        val yin = shengWo(day)
        return YongShenResult(
            day, yin,
            listOf(woKe(day), keWo(day), woSheng(day)),
            emptyList(),
            "专旺，用同气${WuXingExt.getWuXingText(day)}"
        )
    }

    private fun elementScores(input: StrengthInput): Map<WuXing, Float> {
        val day = input.dayMasterWuXing
        return mapOf(
            day to input.biJieScore,
            shengWo(day) to input.yinScore,
            woSheng(day) to input.shiScore,
            woKe(day) to input.caiScore,
            keWo(day) to input.guanScore
        )
    }

    companion object {
        private val cycle = listOf(
            WuXing.WUXING_MU,
            WuXing.WUXING_HUO,
            WuXing.WUXING_TU,
            WuXing.WUXING_JIN,
            WuXing.WUXING_SHUI
        )
    }
}

object YongShenResolver {
    private val strategies = mutableMapOf<String, YongShenStrategy>()
    private var current: YongShenStrategy = PlanAStandardStrategy()

    init {
        register(current)
    }

    fun register(strategy: YongShenStrategy) {
        strategies[strategy.name] = strategy
    }

    fun use(name: String) {
        strategies[name]?.let { current = it }
    }

    fun current(): YongShenStrategy = current

    fun resolve(input: StrengthInput): YongShenResult = current.resolve(input)
}

internal fun shengWo(wx: WuXing): WuXing = when (wx) {
    WuXing.WUXING_MU -> WuXing.WUXING_SHUI
    WuXing.WUXING_HUO -> WuXing.WUXING_MU
    WuXing.WUXING_TU -> WuXing.WUXING_HUO
    WuXing.WUXING_JIN -> WuXing.WUXING_TU
    WuXing.WUXING_SHUI -> WuXing.WUXING_JIN
}

internal fun woSheng(wx: WuXing): WuXing = when (wx) {
    WuXing.WUXING_MU -> WuXing.WUXING_HUO
    WuXing.WUXING_HUO -> WuXing.WUXING_TU
    WuXing.WUXING_TU -> WuXing.WUXING_JIN
    WuXing.WUXING_JIN -> WuXing.WUXING_SHUI
    WuXing.WUXING_SHUI -> WuXing.WUXING_MU
}

internal fun keWo(wx: WuXing): WuXing = when (wx) {
    WuXing.WUXING_MU -> WuXing.WUXING_JIN
    WuXing.WUXING_HUO -> WuXing.WUXING_SHUI
    WuXing.WUXING_TU -> WuXing.WUXING_MU
    WuXing.WUXING_JIN -> WuXing.WUXING_HUO
    WuXing.WUXING_SHUI -> WuXing.WUXING_TU
}

internal fun woKe(wx: WuXing): WuXing = when (wx) {
    WuXing.WUXING_MU -> WuXing.WUXING_TU
    WuXing.WUXING_HUO -> WuXing.WUXING_JIN
    WuXing.WUXING_TU -> WuXing.WUXING_SHUI
    WuXing.WUXING_JIN -> WuXing.WUXING_MU
    WuXing.WUXING_SHUI -> WuXing.WUXING_HUO
}
