package com.mcad.mcadauto

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.max

/** Overlay de voz: estado visible, nivel de micrófono, cuenta atrás y cancelación. */
class VoiceOverlayView(context: Context, private val host: MainActivity) : FrameLayout(context) {
    enum class State { LISTENING, PROCESSING, DONE, ERROR }

    private val title: TextView
    private val detail: TextView
    private val countdown: TextView
    private val cancel: TextView
    private val levelView: LevelBarsView
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var hideRunnable: Runnable? = null

    var state: State = State.LISTENING
        private set

    init {
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(host.dp(14), host.dp(8), host.dp(8), host.dp(8))
            background = host.cardBackground(host.theme, 96, false)
            elevation = host.dpF(10f)
        }
        levelView = LevelBarsView(context, host)
        box.addView(levelView, LinearLayout.LayoutParams(host.dp(52), host.dp(28)).apply { marginEnd = host.dp(10) })

        val texts = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        title = TextView(context).apply {
            text = "ESCUCHANDO…"
            setTextColor(host.theme.accent)
            setTextSizePx(host.dpF(11f))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
        }
        detail = TextView(context).apply {
            text = "Di un comando"
            setTextColor(host.theme.text)
            setTextSizePx(host.dpF(11f))
            maxLines = 1
        }
        texts.addView(title)
        texts.addView(detail)
        box.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        countdown = TextView(context).apply {
            setTextColor(host.theme.muted)
            setTextSizePx(host.dpF(10f))
            setPadding(host.dp(6), 0, host.dp(6), 0)
        }
        box.addView(countdown)
        cancel = TextView(context).apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextColor(host.theme.text)
            setTextSizePx(host.dpF(15f))
            background = roundedDrawable(Color.argb(50, 255, 255, 255), host.dpF(16f))
            setPadding(host.dp(8), host.dp(4), host.dp(8), host.dp(4))
            setOnClickListener { host.cancelVoice() }
        }
        box.addView(cancel, LinearLayout.LayoutParams(host.dp(34), host.dp(34)))
        addView(box, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            topMargin = host.dp(6)
        })
        visibility = View.GONE
    }

    fun show(initial: String, newState: State = State.LISTENING) {
        hideRunnable?.let { removeCallbacks(it) }
        state = newState
        title.text = when (newState) {
            State.LISTENING -> "ESCUCHANDO…"
            State.PROCESSING -> "PROCESANDO…"
            State.DONE -> "COMANDO EJECUTADO"
            State.ERROR -> "NO SE ENTENDIÓ"
        }
        detail.text = initial
        countdown.text = ""
        cancel.visibility = if (newState == State.LISTENING || newState == State.PROCESSING) View.VISIBLE else View.GONE
        visibility = View.VISIBLE
        alpha = 1f
        animate().cancel()
        if (newState == State.DONE || newState == State.ERROR) {
            hideRunnable = Runnable { hide() }
            postDelayed(hideRunnable, 2600L)
        }
    }

    fun setLevel(rms: Float) {
        if (state == State.LISTENING) levelView.level = rms.coerceIn(0f, 1f)
    }

    fun setRemaining(ms: Long) {
        countdown.text = if (ms > 0) "${max(0, (ms + 999) / 1000)}s" else ""
    }

    fun hide() {
        hideRunnable?.let { removeCallbacks(it) }
        hideRunnable = null
        animate().alpha(0f).setDuration(180L).withEndAction { visibility = View.GONE }.start()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val a = host.theme.accent
        paint.color = Color.argb(60, Color.red(a), Color.green(a), Color.blue(a))
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        val child = getChildAt(0) ?: return
        canvas.drawRoundRect(child.left.toFloat(), child.top.toFloat(), child.right.toFloat(), child.bottom.toFloat(),
            host.dpF(16f), host.dpF(16f), paint)
    }

    private class LevelBarsView(context: Context, private val host: MainActivity) : View(context) {
        var level: Float = 0f
            set(value) { field = value; invalidate() }
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val count = 8
            val gap = host.dpF(2f)
            val barW = (width - gap * (count - 1)) / count
            val accent = host.theme.accent
            for (i in 0 until count) {
                val threshold = (i + 1).toFloat() / count
                val active = level >= threshold * 0.65f
                val h = if (active) height * (0.35f + 0.65f * level) else height * 0.18f
                paint.color = if (active) accent else Color.argb(70, 255, 255, 255)
                val left = i * (barW + gap)
                canvas.drawRoundRect(left, (height - h) / 2f, left + barW, (height + h) / 2f, barW / 2f, barW / 2f, paint)
            }
        }
    }
}
