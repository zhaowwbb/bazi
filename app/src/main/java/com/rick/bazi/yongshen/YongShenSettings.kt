package com.rick.bazi.yongshen

import android.content.Context

object YongShenSettings {
    private const val PREF = "bazi_settings"
    private const val KEY = "yong_shen_strategy"

    fun get(context: Context): StrategyId {
        val stored = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, StrategyId.TIAOHOU_FIRST.name)
        return StrategyId.entries.firstOrNull { it.name == stored } ?: StrategyId.TIAOHOU_FIRST
    }

    fun set(context: Context, id: StrategyId) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, id.name)
            .apply()
    }
}
