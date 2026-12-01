/*
 * Zalith Launcher 2
 * Copyright (C) 2025 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.utils.festival

import androidx.annotation.StringRes
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.utils.checkDate
import com.movtery.zalithlauncher.utils.checkDateRange
import com.movtery.zalithlauncher.utils.festival.Festival.entries
import com.xhinliang.lunarcalendar.LunarCalendar
import java.time.LocalDate

enum class Festival(
    val isChinese: Boolean,
    val isInternational: Boolean,
    @field:StringRes
    val textRes: Int
) {
    /**
     * New Year
     */
    NEW_YEAR(
        isChinese = false,
        isInternational = true,
        textRes = R.string.festivals_new_year
    ) {
        override fun isToday(
            date: LocalDate,
            lunarCalendar: LunarCalendar
        ): Boolean {
            return date.checkDate(1, 1)
        }
    },

    /**
     * April Fools' Day
     */
    APRIL_FOOLS(
        isChinese = false,
        isInternational = true,
        textRes = R.string.festivals_april_fools
    ) {
        override fun isToday(
            date: LocalDate,
            lunarCalendar: LunarCalendar
        ): Boolean {
            return date.checkDate(4, 1)
        }
    },

    /**
     * Christmas
     */
    CHRISTMAS(
        isChinese = false,
        isInternational = true,
        textRes = R.string.festivals_christmas
    ) {
        override fun isToday(
            date: LocalDate,
            lunarCalendar: LunarCalendar
        ): Boolean {
            return date.checkDateRange(12, 24..25)
        }
    },

    /**
     * Halloween
     */
    HALLOWEEN(
        isChinese = false,
        isInternational = true,
        textRes = R.string.festivals_halloween
    ) {
        override fun isToday(
            date: LocalDate,
            lunarCalendar: LunarCalendar
        ): Boolean {
            return date.checkDate(10, 31)
        }
    },

    /**
     * Valentine's Day
     */
    VALENTINES(
        isChinese = false,
        isInternational = true,
        textRes = R.string.festivals_valentines
    ) {
        override fun isToday(
            date: LocalDate,
            lunarCalendar: LunarCalendar
        ): Boolean {
            return date.checkDate(2, 14)
        }
    };

    abstract fun isToday(date: LocalDate, lunarCalendar: LunarCalendar): Boolean
}


/**
 * Returns today's international festivals.
 */
fun getTodayFestivals(
    date: LocalDate = LocalDate.now(),
    containsChinese: Boolean = false
): List<Festival> {
    val lunarCalendar = LunarCalendar.obtainCalendar(date.year, date.monthValue, date.dayOfMonth)
    return entries.filter { festival ->
        festival.isInternational && festival.isToday(date, lunarCalendar)
    }
}