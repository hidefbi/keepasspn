/*
 * Copyright 2026 hidefbi
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.keepasspn.settings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceFragmentCompat
import androidx.recyclerview.widget.RecyclerView
import com.keepasspn.R

abstract class SettingsPreferenceFragment : PreferenceFragmentCompat() {

    override fun onCreateRecyclerView(
        inflater: LayoutInflater,
        parent: ViewGroup,
        savedInstanceState: android.os.Bundle?
    ): RecyclerView {
        val rv = super.onCreateRecyclerView(inflater, parent, savedInstanceState)
        val pad = resources.getDimensionPixelSize(R.dimen.settings_card_margin)
        rv.clipToPadding = false
        rv.setPadding(pad, rv.paddingTop, pad, rv.paddingBottom)
        rv.addItemDecoration(CardDecoration(requireContext()))
        return rv
    }
}

private class CardDecoration(context: Context) : RecyclerView.ItemDecoration() {

    private val card = ContextCompat.getDrawable(context, R.drawable.bg_settings_card)!!
    private val density = context.resources.displayMetrics.density
    private val inset = 20 * density
    private val lineHeight = 1 * density
    private val linePaint = Paint().apply {
        color = TypedValue().also {
            context.theme.resolveAttribute(R.attr.settingsDivider, it, true)
        }.data
    }

    override fun onDraw(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val runs = mutableListOf<MutableList<View>>()
        var run: MutableList<View>? = null
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            if (child.tag == "category") {
                run = null
                continue
            }
            val cur = run ?: mutableListOf<View>().also { run = it; runs.add(it) }
            cur.add(child)
        }
        for (views in runs) {
            val first = views.first()
            val last = views.last()
            card.setBounds(first.left, first.top, first.right, last.bottom)
            card.draw(c)
            for (v in views.dropLast(1)) {
                c.drawRect(v.left + inset, v.bottom - lineHeight, v.right - inset, v.bottom.toFloat(), linePaint)
            }
        }
    }
}
