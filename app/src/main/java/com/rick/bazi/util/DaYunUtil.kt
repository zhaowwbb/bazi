package com.rick.bazi.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rick.bazi.R
import com.rick.bazi.data.BaziData
import com.rick.bazi.data.MALE
import com.rick.bazi.data.TianGanDiZhi
import com.tyme.solar.SolarTime
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

class DaYunUtil {

    fun isDaYunForward(data: BaziData): Boolean {
        if (data.gender == MALE) {
            if (TianGanUtil().isTianGanYang(data.yearTiangan)) {
                return true
            } else {
                return false
            }
        } else {
            if (TianGanUtil().isTianGanYang(data.yearTiangan)) {
                return false
            } else {
                return true
            }
        }
    }

    //index start from 1
    fun getDaYun(index: Int, data: BaziData): TianGanDiZhi {
        var tg = data.monthTiangan
        var dz = data.monthDizhi
        if (isDaYunForward(data)) {
            for (i in 0 until index) {
                tg = TianGanUtil().getNextTianGan(tg)
                dz = DiZhiUtil().getNextDiZhi(dz)
            }
        } else {
            for (i in 0 until index) {
                tg = TianGanUtil().getPrevTianGan(tg)
                dz = DiZhiUtil().getPrevDiZhi(dz)
            }
        }

        return TianGanDiZhi(tg, dz)
    }



    @Composable
    fun getDaYunStartTimeString(data: BaziData): String {
        val sb = StringBuilder()
        sb.append(stringResource(R.string.app_after_birth))
        sb.append(data.daYunStartYear).append(stringResource(R.string.app_label_year))
        sb.append(data.daYunStartMonth).append(stringResource(R.string.app_label_month))
        sb.append("(")
        sb.append(data.daYunFirstYear).append(stringResource(R.string.app_label_year))
        sb.append(data.daYunFirstMonth).append(stringResource(R.string.app_label_month))
        sb.append(")")
        sb.append(stringResource(R.string.app_start_dayun))
        return sb.toString()
    }

    fun getDaYunFirstYear(data: BaziData): TianGanDiZhi {
        val tmpData = BaziData(
            data.daYunFirstYear,
            data.daYunStartMonth,
            data.birthDateDay,
            data.birthHour,
            data.gender
        )
        //calculate year and month
        BaziPaiPanUtil().calculateBazi(
            data.daYunFirstYear, data.daYunStartMonth, data.birthDateDay, data.birthHour, tmpData
        )
        return TianGanDiZhi(tmpData.yearTiangan, tmpData.yearDizhi)
    }

    /**
     * 根据当前时间，计算所在大运的天干地支与年龄区间
     * 返回示例：庚辰大运（28–37岁）
     */
    @Composable
    fun currentDaYunWithAge(data: BaziData): String {
        val today = LocalDate.now()
//        println("[Rick]data=$data")
//        println("data.daYunStartYear=$data.daYunStartYear")
//        println("data.daYunStartMonth=$data.daYunStartMonth")
//        println("data.daYunStartDay=$data.daYunStartDay")
        val daYunStart = LocalDate.of(
            data.daYunFirstYear, data.daYunFirstMonth, 1
        )
        println("[Rick]daYunStart=$daYunStart")
        println("[Rick]today=$today")

        val birthDate = LocalDate.of(
            data.birthDateYear, data.birthDateMonth, data.birthDateDay
        )

        // 如果还没到大运开始时间
        if (today.isBefore(daYunStart)) {
            return "尚未起运"
        }

        // 计算当前处于第几个大运（index 从 1 开始）
        val yearsSinceStart = today.year - daYunStart.year
        val daYunIndex = (yearsSinceStart / 10) + 1  // 每运10年

        // 取该大运天干地支
        val daYunGz = getDaYun(daYunIndex, data)
        val ganZhiStr =
            "${TianGanUtil().getTianGanText(daYunGz.tg)}${DiZhiUtil().getDiZhiText(daYunGz.dz)}"

        // 大运起始年龄（按出生年算虚龄差，业内常用）
        val startAge = daYunStart.year - data.birthDateYear
        val endAge = startAge + 9  // 每运10年，显示闭区间

        return "${ganZhiStr}大运（${startAge}–${endAge}岁）"
    }

    fun calculateDaYunStartSeconds(
        startJieQi: SolarTime, endJieQi: SolarTime, ownerTime: SolarTime, data: BaziData
    ) {
        var seconds: Int = 0
        if (isDaYunForward(data)) {
            seconds = endJieQi.subtract(ownerTime)
        } else {
            seconds = ownerTime.subtract(startJieQi)
        }
        data.daYunStartSeconds = seconds
        calcDaYunStartFromSeconds(data, seconds)

//        println("[Rick]calculateDaYunStartSeconds() updateData=$updateData")
    }

    /**
     * 根据 daYunStartSeconds（出生到最近节气的秒数，已含顺逆），
     * 计算并更新 BaziData 中的大运起始信息
     */
    fun calcDaYunStartFromSeconds(
        data: BaziData,
        daYunStartSeconds: Int
    ): BaziData {

        // 1. 秒 → 天（带小数）
        val totalDays = daYunStartSeconds / 86400.0      // 86400 = 24 * 60 * 60
        val totalHours = daYunStartSeconds / 3600.0

        // 2. 起运年数：3 天 = 1 岁（年）
        val startYears = (totalDays / 3).toInt()

        // 3. 剩余天数用于折算月数
        val remainDays = totalDays % 3

        // 1 天 = 4 个月 → 剩余月数（可能带小数）
        val remainMonthsExact = remainDays * 4

        // 取整月数
        val startMonths = remainMonthsExact.toInt()

        println("[Dayun] daYunStartSeconds=$daYunStartSeconds, totalDays=$totalDays, totalHours=$totalHours, startYears=$startYears, startMonths=$startMonths")

        // 若还有不足 1 天的秒数，可继续折算（保守做法：忽略 <1 天的小数，或向下取整）
        // 这里按行业常用：只取到整月，不再往下拆日（排盘够用）

        // 4. 出生时间
        val birthDateTime = LocalDateTime.of(
            data.birthDateYear,
            data.birthDateMonth,
            data.birthDateDay,
            data.birthHour,
            data.birthMinute,
            0
        )

        // 5. 起运的公历时间 = 出生时间 + startYears 年 + startMonths 月
        var firstYearMonth = YearMonth.of(birthDateTime.year, birthDateTime.month)
            .plusYears(startYears.toLong())
            .plusMonths(startMonths.toLong())

        val daYunFirstYear = firstYearMonth.year
        val daYunFirstMonth = firstYearMonth.monthValue

        // 6. 回写 BaziData（注意：data 属性目前是 var，可直接赋值）
        data.daYunStartSeconds = daYunStartSeconds.toInt()
        data.daYunStartYear = startYears
        data.daYunStartMonth = startMonths
        data.daYunFirstYear = daYunFirstYear
        data.daYunFirstMonth = daYunFirstMonth

        return data
    }

}
