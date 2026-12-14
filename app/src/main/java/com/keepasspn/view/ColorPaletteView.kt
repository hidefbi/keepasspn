/*
 * Copyright 2026 hidefbi
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.keepasspn.view

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.View
import android.widget.GridLayout
import androidx.core.graphics.toColorInt
import com.google.android.material.color.MaterialColors

class ColorPaletteView @JvmOverloads constructor(context: Context,
                                                 attrs: AttributeSet? = null,
                                                 defStyle: Int = 0)
    : GridLayout(context, attrs, defStyle) {

    private val swatches = mutableListOf<Pair<View, Int>>()
    private val density = resources.displayMetrics.density
    private val strokeColor = MaterialColors.getColor(context,
        com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
    private var colorChangedListener: ((Int) -> Unit)? = null

    var currentColor: Int = Color.WHITE
        set(value) {
            field = value
            updateSelection()
        }

    init {
        columnCount = COLUMNS
        COLORS.forEach { color ->
            val swatch = View(context)
            swatch.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
            }
            swatch.contentDescription = String.format("#%06X", 0xFFFFFF and color)
            swatch.setOnClickListener {
                currentColor = color
                colorChangedListener?.invoke(color)
            }
            val size = (SWATCH_DP * density).toInt()
            val margin = (MARGIN_DP * density).toInt()
            addView(swatch, GridLayout.LayoutParams().apply {
                width = size
                height = size
                setMargins(margin, margin, margin, margin)
            })
            swatches.add(swatch to color)
        }
    }

    fun setOnColorChangedListener(listener: (Int) -> Unit) {
        colorChangedListener = listener
    }

    private fun updateSelection() {
        val strokeWidth = (STROKE_DP * density).toInt()
        swatches.forEach { (view, color) ->
            (view.background as GradientDrawable).setStroke(
                if (color == currentColor) strokeWidth else 0,
                strokeColor
            )
        }
    }

    companion object {
        private const val COLUMNS = 4
        private const val SWATCH_DP = 40
        private const val MARGIN_DP = 6
        private const val STROKE_DP = 3
        private val COLORS = listOf(
            "#F44336", "#FF9800", "#FFC107", "#FFEB3B",
            "#CDDC39", "#8BC34A", "#4CAF50", "#009688",
            "#00BCD4", "#03A9F4", "#2196F3", "#3F51B5",
            "#673AB7", "#9C27B0", "#E91E63", "#795548",
            "#9E9E9E", "#607D8B", "#000000", "#FFFFFF"
        ).map { it.toColorInt() }
    }
}
