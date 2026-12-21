package com.lilstiffy.mockgps.map.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.content.ContextCompat

private const val RING_DP = 1.5f
private const val GLYPH_SHARE = 0.6f
private const val DOT_SHARE = 0.18f

/** Draws the icon at [PoiIcon.diameterDp] and tags it with the display density so MapLibre sizes it in dp. */
internal fun PoiIcon.toBitmap(context: Context): Bitmap {
    val metrics = context.resources.displayMetrics
    val size = (diameterDp * metrics.density).toInt()
    val ring = RING_DP * metrics.density
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    bitmap.density = metrics.densityDpi
    val canvas = Canvas(bitmap)
    val center = size / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    paint.color = color
    canvas.drawCircle(center, center, center, paint)
    paint.color = Color.WHITE
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = ring
    canvas.drawCircle(center, center, center - ring / 2f, paint)

    val drawable = glyph?.let { ContextCompat.getDrawable(context, it)?.mutate() }
    if (drawable != null) {
        val half = (size * GLYPH_SHARE / 2f).toInt()
        drawable.setTint(Color.WHITE)
        drawable.setBounds(center.toInt() - half, center.toInt() - half, center.toInt() + half, center.toInt() + half)
        drawable.draw(canvas)
    } else {
        paint.style = Paint.Style.FILL
        canvas.drawCircle(center, center, size * DOT_SHARE, paint)
    }
    return bitmap
}
