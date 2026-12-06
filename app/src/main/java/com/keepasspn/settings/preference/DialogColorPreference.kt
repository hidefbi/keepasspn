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
package com.keepasspn.settings.preference

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import androidx.annotation.ColorInt
import androidx.preference.DialogPreference
import androidx.preference.PreferenceViewHolder

import com.keepasspn.R

class DialogColorPreference @JvmOverloads constructor(context: Context,
                                                      attrs: AttributeSet? = null,
                                                      defStyleAttr: Int = R.attr.dialogPreferenceStyle,
                                                      defStyleRes: Int = defStyleAttr)
    : DialogPreference(context, attrs, defStyleAttr, defStyleRes) {

    @ColorInt
    var color: Int = Color.WHITE
        set(value) {
            field = value
            notifyChanged()
        }

    init {
        setWidgetLayoutResource(R.layout.preference_color)
    }

    override fun setSummary(summary: CharSequence?) {
        if (color == DISABLE_COLOR)
            super.setSummary("")
        else
            super.setSummary(summary)
    }

    override fun getDialogLayoutResource(): Int {
        return R.layout.fragment_color_picker
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val fillColor = color
        val density = context.resources.displayMetrics.density
        holder.findViewById(R.id.color_preview)?.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(fillColor)
            setStroke(density.toInt().coerceAtLeast(1), Color.GRAY)
        }
    }

    companion object {
        @ColorInt
        const val DISABLE_COLOR: Int = Color.TRANSPARENT
    }
}

fun Int.toColorHexString(): String = String.format("#%06X", 0xFFFFFF and this)
