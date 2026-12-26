package com.rick.bazi.model

import com.rick.bazi.data.ShiShen
import com.rick.bazi.data.TianGan
import com.rick.bazi.data.WuXing

data class StrengthConfig(
    val tianGanBase: Float = 10f,
    val diZhiBase: Float = 10f,

    val deLingBiJie: Float = 40f,
    val deLingYin: Float = 32f,
    val deLingSheng: Float = 16f,

    val cangMain: Float = 0.6f,
    val cangMiddle: Float = 0.25f,
    val cangRemainder: Float = 0.15f,

    val lingDangLing: Float = 1.5f,
    val lingSheng: Float = 1.2f,
    val lingShiLing: Float = 0.8f,

    val rootMainCoef: Float = 1.0f,
    val rootMiddleCoef: Float = 0.75f,
    val rootKuCoef: Float = 0.6f,
    val rootNoneCoef: Float = 0.3f,
    val secondRootBonus: Float = 0.15f,
    val rootCoefCap: Float = 1.0f,

    val chongFactor: Float = 0.5f,
    val haiFactor: Float = 0.6f,
    val xingFactor: Float = 0.7f,
    val heHuaFactor: Float = 0.2f,
    val liuHeBoost: Float = 1.1f,
    val tgHeZouFactor: Float = 0.5f,

    val rZhuanWang: Float = 0.85f,
    val rStrong: Float = 0.65f,
    val rSlightlyStrong: Float = 0.55f,
    val rBalanced: Float = 0.45f,
    val rSlightlyWeak: Float = 0.35f,
    val drainFollowMax: Float = 12f,

    val zhuanWangSupportShare: Float = 0.80f,
    val zhuanWangCaiMax: Float = 0.05f,
    val zhuanWangGuanMax: Float = 0.05f
)

enum class RootType { MAIN_QI, MIDDLE_QI, REMAINDER_QI, NO_ROOT }

data class RootInfo(
    val gan: TianGan,
    val type: RootType,
    val branchIndex: Int,
    val rawScore: Float,
    val modifiedScore: Float
)

enum class RelationType { CHONG, HAI, XING, LIU_HE, HE_HUA }

data class BranchRelation(
    val type: RelationType,
    val selfIndex: Int,
    val otherIndex: Int,
    val huaWuXing: WuXing? = null
)

data class TianGanResult(
    val gan: TianGan,
    val shiShen: ShiShen,
    val bestRoot: RootInfo?,
    val secondRoot: RootInfo?,
    val isHeZou: Boolean,
    val finalScore: Float
)
