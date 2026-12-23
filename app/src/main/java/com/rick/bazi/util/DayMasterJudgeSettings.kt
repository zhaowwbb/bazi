package com.rick.bazi.util

import android.content.Context
import com.rick.bazi.model.DayMasterJudgeMethod

object DayMasterJudgeSettings {
    private const val PREF = "bazi_settings"
    private const val KEY = "day_master_judge_method"

    fun get(context: Context): DayMasterJudgeMethod {
        val name = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, DayMasterJudgeMethod.WEIGHT_PERCENT.name)
        return try {
            DayMasterJudgeMethod.valueOf(name ?: DayMasterJudgeMethod.WEIGHT_PERCENT.name)
        } catch (e: IllegalArgumentException) {
            DayMasterJudgeMethod.WEIGHT_PERCENT
        }
    }

    fun set(context: Context, method: DayMasterJudgeMethod) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, method.name)
            .apply()
    }
}
