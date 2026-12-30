package com.rick.bazi.util

import android.content.Context
import com.rick.bazi.model.DayMasterJudgeMethod

object DayMasterJudgeSettings {
    private const val PREF = "bazi_settings"
    private const val KEY = "day_master_judge_method"

    fun get(context: Context): DayMasterJudgeMethod {
        val stored = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, DayMasterJudgeMethod.SUPPORT_RATIO.name)
        return DayMasterJudgeMethod.entries.firstOrNull { it.name == stored }
            ?: DayMasterJudgeMethod.SUPPORT_RATIO
    }

    fun set(context: Context, method: DayMasterJudgeMethod) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, method.name)
            .apply()
    }
}
