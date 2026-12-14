/*
 * Copyright 2019 Jeremy Jamet / Kunzisoft.
 * Modified by hidefbi, 2026.
 *
 * This file is part of KeePassPN.
 *
 *  KeePassPN is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  KeePassPN is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with KeePassPN.  If not, see <http://www.gnu.org/licenses/>.
 *
 */
package com.keepasspn.activities.stylish

import android.content.Context
import android.content.res.Configuration
import android.util.TypedValue
import android.view.ContextThemeWrapper
import androidx.annotation.StyleRes
import com.keepasspn.R
import com.keepasspn.settings.PreferencesUtil
import com.keepasspn.utils.NoOpLog

object Stylish {

    private var themeString: String? = null

    fun load(context: Context) {
        try {
            themeString = PreferencesUtil.getStyle(context)
        } catch (e: Exception) {
            NoOpLog.e("Stylish", "Unable to get preference style", e)
        }
    }

    fun retrieveEquivalentSystemStyle(context: Context, styleString: String?): String {
        val systemNightMode = when (PreferencesUtil.getStyleBrightness(context)) {
            context.getString(R.string.list_style_brightness_light) -> false
            context.getString(R.string.list_style_brightness_night) -> true
            else -> {
                when (context.resources.configuration.uiMode.and(Configuration.UI_MODE_NIGHT_MASK)) {
                    Configuration.UI_MODE_NIGHT_YES -> true
                    else -> false
                }
            }
        }
        return if (systemNightMode) {
            retrieveEquivalentNightStyle(
                context,
                styleString ?: context.getString(R.string.list_style_name_night)
            )
        } else {
            retrieveEquivalentLightStyle(
                context,
                styleString ?: context.getString(R.string.list_style_name_light)
            )
        }
    }

    fun retrieveEquivalentLightStyle(context: Context, styleString: String): String {
        return when (styleString) {
            context.getString(R.string.list_style_name_white),
            context.getString(R.string.list_style_name_black) -> context.getString(R.string.list_style_name_white)
            else -> context.getString(R.string.list_style_name_light)
        }
    }

    private fun retrieveEquivalentNightStyle(context: Context, styleString: String): String {
        return when (styleString) {
            context.getString(R.string.list_style_name_white),
            context.getString(R.string.list_style_name_black) -> context.getString(R.string.list_style_name_black)
            else -> context.getString(R.string.list_style_name_night)
        }
    }

    fun colorOf(context: Context, attr: Int): Int {
        val themed = ContextThemeWrapper(context, getThemeId(context))
        val tv = TypedValue()
        themed.theme.resolveAttribute(attr, tv, true)
        return tv.data
    }

    fun defaultStyle(context: Context): String {
        return context.getString(R.string.list_style_name_light)
    }

    fun assignStyle(context: Context, styleString: String) {
        PreferencesUtil.setStyle(context, styleString)
    }

    @StyleRes
    fun getThemeId(context: Context): Int {
        return when (retrieveEquivalentSystemStyle(context, themeString)) {
            context.getString(R.string.list_style_name_night) -> R.style.KeePassPNStyle_Night
            context.getString(R.string.list_style_name_white) -> R.style.KeePassPNStyle_White
            context.getString(R.string.list_style_name_black) -> R.style.KeePassPNStyle_Black
            else -> R.style.KeePassPNStyle_Light
        }
    }
}
