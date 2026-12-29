package com.mcad.mcadauto

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import kotlin.math.hypot

/** Guías, rejilla, tiradores de esquina y aviso de colisión del editor de widgets. */
class WidgetEditorOverlay(context: Context, private val host: MainActivity) : View(context) {
    var layouts: List<WidgetLayout> = emptyList()
    var activeId: String? = null
    var collision: Boolean = false
        set(value) { field = value; invalidate() }

    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val handleRadius get() = host.dpF(11f)
    private val gridStep = 0.05f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val accent = host.theme.accent

        // Rejilla fina de referencia (5% del escritorio).
        line.strokeWidth = 1f
        line.color = Color.argb(34, Color.red(accent), Color.green(accent), Color.blue(accent))
        var g = gridStep
        while (g < 1f) {
            val x = g * w
            val y = g * h
            canvas.drawLine(x, 0f, x, h, line)
            canvas.drawLine(0f, y, w, y, line)
            g += gridStep
        }

        layouts.forEach { l ->
            val left = l.x * w
            val top = l.y * h
            val right = (l.x + l.w) * w
            val bottom = (l.y + l.h) * h
            val isActive = l.id == activeId
            line.color = when {
                isActive && collision -> Color.rgb(255, 88, 88)
                isActive -> Color.rgb(96, 226, 180)
                else -> Color.argb(90, 255, 255, 255)
            }
            line.strokeWidth = if (isActive) host.dpF(2.5f) else host.dpF(1f)
            canvas.drawRoundRect(left, top, right, bottom, host.dpF(12f), host.dpF(12f), line)

            if (isActive) {
                // Guías de alineación con el resto de tarjetas.
                line.strokeWidth = 1f
                line.color = Color.argb(120, 96, 226, 180)
                layouts.filter { it.id != l.id }.forEach { other ->
                    if (kotlin.math.abs(other.x - l.x) < 0.012f || kotlin.math.abs(other.x + other.w - l.x) < 0.012f)
                        canvas.drawLine(left, 0f, left, h, line)
                    if (kotlin.math.abs(other.y - l.y) < 0.012f || kotlin.math.abs(other.y + other.h - l.y) < 0.012f)
                        canvas.drawLine(0f, top, w, top, line)
                }
                val r = handleRadius
                listOf(left to top, right to top, left to bottom, right to bottom).forEach { (hx, hy) ->
                    fill.color = if (collision) Color.rgb(255, 88, 88) else Color.WHITE
                    canvas.drawRoundRect(hx - r, hy - r, hx + r, hy + r, host.dpF(4f), host.dpF(4f), fill)
                    line.color = if (collision) Color.rgb(180, 40, 40) else Color.rgb(32, 140, 110)
                    line.strokeWidth = host.dpF(1.5f)
                    canvas.drawRoundRect(hx - r, hy - r, hx + r, hy + r, host.dpF(4f), host.dpF(4f), line)
                }
            }
        }
    }

    /** Índice del tirador tocado: 0=sup-izq, 1=sup-der, 2=inf-izq, 3=inf-der. */
    fun cornerAt(x: Float, y: Float): Int? {
        val active = layouts.firstOrNull { it.id == activeId } ?: return null
        val w = width.toFloat()
        val h = height.toFloat()
        val corners = listOf(
            active.x * w to active.y * h,
            (active.x + active.w) * w to active.y * h,
            active.x * w to (active.y + active.h) * h,
            (active.x + active.w) * w to (active.y + active.h) * h
        )
        val hit = handleRadius + host.dpF(12f)
        return corners.indexOfFirst { (cx, cy) -> hypot((x - cx).toDouble(), (y - cy).toDouble()) <= hit }
            .takeIf { it >= 0 }
    }
}
