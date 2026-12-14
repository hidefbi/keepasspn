/*
 * Copyright 2026 hidefbi.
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
package com.keepasspn.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withClip
import com.google.android.material.color.MaterialColors
import com.google.android.material.R as MaterialR
import com.keepasspn.R
import com.keepasspn.activities.stylish.Stylish

private class Slab(
    private val dens: Float,
    private val fill: Int,
    private val radius: Float,
    private val lt: Int = 0,
    private val dk: Int = 0,
    private val bar: Int = 0
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val clip = Path()
    private val box = RectF()
    private val hole = RectF()
    private var on = false

    override fun draw(canvas: Canvas) {
        box.set(bounds)
        val r = radius * dens
        paint.style = Paint.Style.FILL
        paint.maskFilter = null
        paint.color = fill
        canvas.drawRoundRect(box, r, r, paint)
        if (lt != 0) {
            clip.reset()
            clip.addRoundRect(box, r, r, Path.Direction.CW)
            canvas.withClip(clip) {
                edge(canvas, 1.5f * dens, lt, r)
                edge(canvas, -2f * dens, dk, r)
            }
        }
        if (on && bar != 0) {
            hole.set(box.left, box.top + 18 * dens, box.left + 3 * dens, box.bottom - 18 * dens)
            paint.color = bar
            canvas.drawRoundRect(hole, 1.5f * dens, 1.5f * dens, paint)
        }
    }

    private fun edge(canvas: Canvas, dy: Float, color: Int, r: Float) {
        val pad = 40 * dens
        hole.set(box)
        hole.offset(0f, dy)
        path.reset()
        path.fillType = Path.FillType.EVEN_ODD
        path.addRect(box.left - pad, box.top - pad, box.right + pad, box.bottom + pad, Path.Direction.CW)
        path.addRoundRect(hole, r, r, Path.Direction.CW)
        paint.color = color
        canvas.drawPath(path, paint)
    }

    override fun isStateful() = true

    override fun onStateChange(state: IntArray): Boolean {
        val now = state.contains(android.R.attr.state_activated)
        if (now == on) return false
        on = now
        invalidateSelf()
        return true
    }

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(filter: ColorFilter?) {}

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

object UnlockSkin {

    private val white = Color.WHITE
    private val black = Color.BLACK

    fun dark(ctx: Context) = ColorUtils.calculateLuminance(
        MaterialColors.getColor(ctx, MaterialR.attr.colorSurface, Color.WHITE)
    ) < 0.5

    private fun token(ctx: Context, attr: Int) = MaterialColors.getColor(ctx, attr, Color.TRANSPARENT)

    private fun dp(ctx: Context) = ctx.resources.displayMetrics.density

    private fun divine(ctx: Context) = Stylish.getThemeId(ctx) == R.style.KeePassPNStyle_Black

    fun card(ctx: Context, slot: Int): Drawable {
        val night = dark(ctx)
        val hue = token(ctx, MaterialR.attr.colorPrimary)
        val alpha = intArrayOf(153, 107, 66)[slot]
        return Slab(
            dp(ctx), ColorUtils.setAlphaComponent(hue, alpha), 20f,
            ColorUtils.setAlphaComponent(white, if (night) 60 else 190),
            ColorUtils.setAlphaComponent(black, if (night) 200 else 70),
            hue
        )
    }

    fun field(ctx: Context): Drawable {
        val fill = if (divine(ctx)) 0xFF241B17.toInt() else token(ctx, MaterialR.attr.colorSurfaceContainerLowest)
        return Slab(dp(ctx), fill, 16f)
    }
}
