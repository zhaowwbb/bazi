package com.rick.bazi.util

import android.content.Context
import com.rick.bazi.model.DayMasterJudgeMethod

object DayMasterJudgeSettings {
    private const val PREF = "bazi_settings"
    private const val KEY = "day_master_judge_method"

    fun get(context: Context): DayMasterJudgeMethod {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        if (prefs.getString(KEY, null) != DayMasterJudgeMethod.SUPPORT_RATIO.name) {
            set(context, DayMasterJudgeMethod.SUPPORT_RATIO)
        }
        return DayMasterJudgeMethod.SUPPORT_RATIO
    }

    fun set(context: Context, method: DayMasterJudgeMethod) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, method.name)
            .apply()
    }
}
