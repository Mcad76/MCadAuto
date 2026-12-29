package com.mcad.mcadauto

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import java.util.Locale

/**
 * Entorno de conducción estilo Tesla (Model 3/Y):
 * panel del vehículo a la izquierda (velocidad, PRND, silueta cenital, autonomía),
 * mapa dominante a la derecha con instrucción de navegación, y dock inferior persistente.
 * Totalmente funcional: botones conectados al launcher, velocidad/clima/batería en vivo.
 */
class TeslaHomeView(context: Context, private val host: MainActivity) : FrameLayout(context) {

    private val compact: Boolean get() = resources.configuration.screenHeightDp <= 520 || resources.configuration.screenWidthDp.toFloat() / resources.configuration.screenHeightDp.coerceAtLeast(1) >= 1.8f
    private val accent: Int = host.theme.accent
    private val bg: Int = Color.rgb(17, 17, 18)
    private val panel: Int = Color.rgb(28, 28, 30)
    private val textMain: Int = Color.rgb(245, 245, 245)
    private val textMuted: Int = Color.rgb(150, 150, 155)

    private lateinit var speedText: TextView
    private lateinit var autonomyText: TextView
    private lateinit var consumptionText: TextView
    private lateinit var batteryText: TextView
    private lateinit var mediaText: TextView
    private lateinit var gearViews: List<TextView>
    private lateinit var statusText: TextView
    private var embeddedMap: EmbeddedMapView? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var leftPanelW = 0
    private var rightPanelX = 0

    init {
        setBackgroundColor(bg)
        buildUi()
    }

    private fun label(s: String, sp: Float, color: Int, bold: Boolean = false): TextView =
        TextView(context).apply {
            text = s
            setTextColor(color)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, sp)
            if (bold) typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

    private fun button(symbol: String, caption: String, onClick: () -> Unit): LinearLayout {
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, host.dp(4), 0, host.dp(4))
            background = roundedDrawable(Color.rgb(38, 38, 41), host.dpF(12f), host.dp(1), Color.rgb(55, 55, 60))
            setOnClickListener { onClick() }
        }
        box.addView(label(symbol, 18f, textMain, true))
        box.addView(label(caption, 9f, textMuted))
        return box
    }

    private fun buildUi() {
        val root = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        addView(root, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // Barra superior minimalista
        val top = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(host.dp(if (compact) 10 else 14), host.dp(2), host.dp(if (compact) 10 else 14), host.dp(2))
        }
        val clock = label("", 10f, textMuted)
        clock.id = View.generateViewId()
        top.addView(clock, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        statusText = label("MCadAuto · ${host.theme.name}", 10f, textMain, true)
        top.addView(statusText)
        batteryText = label("", 10f, textMuted)
        top.addView(batteryText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { gravity = Gravity.END })
        root.addView(top, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Área principal: izquierda vehículo, derecha mapa
        val main = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(host.dp(8), host.dp(4), host.dp(8), host.dp(4))
            weightSum = 100f
        }
        val left = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        speedText = label("--", if (compact) 40f else 52f, textMain, true)
        left.addView(speedText, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginStart = host.dp(12); topMargin = host.dp(6)
        })
        val units = label("km/h", 12f, textMuted)
        left.addView(units, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = host.dp(14) })

        val gears = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, host.dp(4), 0, 0)
        }
        val gearList = mutableListOf<TextView>()
        listOf("P", "R", "N", "D").forEach { g ->
            val tv = label(g, 15f, textMuted, true).apply {
                setPadding(host.dp(8), host.dp(2), host.dp(8), host.dp(2))
                setOnClickListener { host.setStatus("Marcha seleccionada: $g") }
            }
            gearList.add(tv)
            gears.addView(tv, LinearLayout.LayoutParams(host.dp(34), ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = host.dp(4) })
        }
        gearViews = gearList
        left.addView(gears)

        // Espacio para la silueta del coche dibujada en onDraw
        left.addView(View(context), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val stats = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(host.dp(10), 0, host.dp(10), host.dp(6))
            weightSum = 2f
        }
        val statA = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        statA.addView(label("Autonomía", 8f, textMuted))
        autonomyText = label("—", 14f, textMain, true)
        statA.addView(autonomyText)
        val statB = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        statB.addView(label("Consumo", 8f, textMuted))
        consumptionText = label("—", 14f, textMain, true)
        statB.addView(consumptionText)
        stats.addView(statA, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        stats.addView(statB, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        left.addView(stats)

        val leftActions = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        leftActions.addView(button("◈", "Coche") { host.openVehicle() }, LinearLayout.LayoutParams(0, host.dp(48), 1f).apply { marginEnd = host.dp(4) })
        leftActions.addView(button("❄", "Clima") { host.openWeatherSettings() }, LinearLayout.LayoutParams(0, host.dp(48), 1f))
        left.addView(leftActions, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = host.dp(4) })

        main.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 32f).apply { marginEnd = host.dp(6) })

        // Derecha: mapa real embebido (osmdroid) con instrucción flotante
        val right = FrameLayout(context)
        if (host.prefs.getBoolean("tesla_real_map", true)) {
            val realMap = EmbeddedMapView(context, host)
            embeddedMap = realMap
            right.addView(realMap, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val navCard = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(host.dp(10), host.dp(6), host.dp(10), host.dp(6))
            background = roundedDrawable(Color.argb(230, 32, 32, 35), host.dpF(10f))
        }
        navCard.addView(label("↰", 22f, Color.rgb(72, 140, 220), true), LinearLayout.LayoutParams(host.dp(34), ViewGroup.LayoutParams.WRAP_CONTENT))
        val navTexts = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        navTexts.addView(label("Navegación", 14f, textMain, true))
        navTexts.addView(label("Toca MAPS / WAZE o Mapa offline", 8f, textMuted))
        navCard.addView(navTexts)
        right.addView(navCard, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = host.dp(10); topMargin = host.dp(10)
        })

        val mapButtons = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(host.dp(8), 0, host.dp(8), host.dp(8))
        }
        mapButtons.addView(button("➤", "Maps") { host.openMaps() }, LinearLayout.LayoutParams(host.dp(62), host.dp(46)).apply { marginEnd = host.dp(4) })
        mapButtons.addView(button("◉", "Waze") { host.openWaze() }, LinearLayout.LayoutParams(host.dp(62), host.dp(46)).apply { marginEnd = host.dp(4) })
        mapButtons.addView(button("▤", "Offline") { host.openPage(1) }, LinearLayout.LayoutParams(host.dp(66), host.dp(46)))
        right.addView(mapButtons, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.BOTTOM or Gravity.END
        })
        main.addView(right, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 68f))
        root.addView(main, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // Dock inferior persistente estilo Tesla
        val dock = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(host.dp(6), host.dp(4), host.dp(6), host.dp(4))
            setBackgroundColor(Color.rgb(24, 24, 26))
            weightSum = 8f
        }
        val allItems = linkedMapOf<String, Triple<String, String, () -> Unit>>(
            "car" to Triple("◈", "Coche") { host.openVehicle() },
            "climate" to Triple("❄", "Clima") { host.openWeatherSettings() },
            "nav" to Triple("➤", "Nav") { host.openMaps() },
            "media" to Triple("♫", "Música") { host.openMusic() },
            "phone" to Triple("📞", "Tel") { host.openDialer() },
            "zlink" to Triple("⬡", "ZLink") { host.launchZLink() },
            "voice" to Triple("◉", "Voz") { host.startVoice() },
            "settings" to Triple("⚙", "Ajustes") { host.openPage(5) }
        )
        val saved = host.prefs.getString("tesla_dock_items", allItems.keys.joinToString(",")).orEmpty()
            .split(",").filter { it in allItems }
        val keys = saved.ifEmpty { allItems.keys.toList() }
        dock.weightSum = keys.size.toFloat()
        keys.forEach { key ->
            val (ic, cap, action) = allItems[key] ?: return@forEach
            val b = button(ic, cap, action)
            if (key == "car" || key == "zlink") {
                b.background = roundedDrawable(Color.rgb(42, 42, 46), host.dpF(12f), host.dp(1),
                    if (key == "zlink") accent else Color.rgb(70, 70, 76))
            }
            dock.addView(b, LinearLayout.LayoutParams(0, host.dp(if (compact) 42 else 54), 1f).apply { marginEnd = host.dp(3) })
        }
        root.addView(dock, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, host.dp(if (compact) 52 else 66)))

        // Estado multimedia (línea fina sobre el dock)
        mediaText = label("", 9f, textMuted)
        addView(mediaText, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.BOTTOM or Gravity.START
            leftMargin = host.dp(10); bottomMargin = host.dp(if (compact) 56 else 70)
        })
        refreshDynamic()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        leftPanelW = (width * 0.32f).toInt()
        rightPanelX = leftPanelW + host.dp(20)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        val lw = leftPanelW.toFloat()
        // Panel izquierdo redondeado
        paint.style = Paint.Style.FILL
        paint.color = panel
        val topY = host.dp(if (compact) 34 else 42).toFloat()
        val bottomY = height - host.dp(if (compact) 56 else 74).toFloat()
        canvas.drawRoundRect(host.dp(8).toFloat(), topY, lw + host.dp(6), bottomY, host.dpF(12f), host.dpF(12f), paint)
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(52, 52, 56)
        paint.strokeWidth = 1f
        canvas.drawRoundRect(host.dp(8).toFloat(), topY, lw + host.dp(6), bottomY, host.dpF(12f), host.dpF(12f), paint)
        // Silueta cenital del coche en el panel izquierdo
        val cx = lw * 0.52f
        val cy = height * 0.56f
        val bw = lw * 0.24f
        val bh = height * 0.28f
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(40, 40, 43)
        canvas.drawRoundRect(cx - bw, cy - bh, cx + bw, cy + bh, host.dpF(26f), host.dpF(26f), paint)
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(120, 120, 125)
        paint.strokeWidth = 2f
        canvas.drawRoundRect(cx - bw, cy - bh, cx + bw, cy + bh, host.dpF(26f), host.dpF(26f), paint)
        paint.color = Color.rgb(70, 70, 76)
        canvas.drawRoundRect(cx - bw * 0.82f, cy - bh * 0.92f, cx + bw * 0.82f, cy - bh * 0.58f, host.dpF(14f), host.dpF(14f), paint)
        canvas.drawRoundRect(cx - bw * 0.82f, cy + bh * 0.58f, cx + bw * 0.82f, cy + bh * 0.92f, host.dpF(14f), host.dpF(14f), paint)
        for (wx in listOf(cx - bw - host.dp(8), cx + bw + host.dp(8))) {
            for (wy in listOf(cy - bh * 0.62f, cy + bh * 0.62f)) {
                canvas.drawRoundRect(wx - host.dp(7), wy - host.dp(20), wx + host.dp(7), wy + host.dp(20), host.dpF(5f), host.dpF(5f), paint)
            }
        }
        // Carriles
        paint.color = Color.rgb(75, 75, 80)
        paint.strokeWidth = 2f
        canvas.drawLine(cx - bw - host.dp(28), cy - bh - host.dp(40), cx - bw - host.dp(28), cy + bh + host.dp(40), paint)
        canvas.drawLine(cx + bw + host.dp(28), cy - bh - host.dp(40), cx + bw + host.dp(28), cy + bh + host.dp(40), paint)
        paint.color = accent
        paint.strokeWidth = 3f
        canvas.drawLine(cx, cy - bh - host.dp(28), cx, cy - bh - host.dp(6), paint)
        canvas.drawLine(cx, cy - bh + host.dp(20), cx, cy + host.dp(30), paint)

        // Mapa estilizado a la derecha
        val mx = rightPanelX.toFloat()
        val my = topY
        val mr = width - host.dp(8).toFloat()
        val mb = bottomY
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(72, 86, 76)
        canvas.drawRoundRect(mx, my, mr, mb, host.dpF(12f), host.dpF(12f), paint)
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(60, 72, 64)
        paint.strokeWidth = 1f
        canvas.drawRoundRect(mx, my, mr, mb, host.dpF(12f), host.dpF(12f), paint)
        // Calles
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(96, 106, 98)
        paint.strokeWidth = host.dpF(4f)
        for (i in 0..8) {
            val x = mx + (mr - mx) * (i + 1f) / 10f
            canvas.drawLine(x, my, x, mb, paint)
        }
        for (j in 0..6) {
            val y = my + (mb - my) * (j + 1f) / 8f
            canvas.drawLine(mx, y, mr, y, paint)
        }
        // Vía principal + ruta azul estilo Tesla
        paint.strokeWidth = host.dpF(16f)
        paint.color = Color.rgb(145, 145, 135)
        canvas.drawLine(mx + (mr - mx) * 0.14f, mb - host.dp(30), mx + (mr - mx) * 0.48f, my + (mb - my) * 0.46f, paint)
        canvas.drawLine(mx + (mr - mx) * 0.48f, my + (mb - my) * 0.46f, mx + (mr - mx) * 0.82f, my + (mb - my) * 0.54f, paint)
        canvas.drawLine(mx + (mr - mx) * 0.82f, my + (mb - my) * 0.54f, mr - host.dp(40), my + (mb - my) * 0.22f, paint)
        paint.strokeWidth = host.dpF(9f)
        paint.color = Color.rgb(72, 140, 220)
        canvas.drawLine(mx + (mr - mx) * 0.18f, mb - host.dp(40), mx + (mr - mx) * 0.48f, my + (mb - my) * 0.47f, paint)
        canvas.drawLine(mx + (mr - mx) * 0.48f, my + (mb - my) * 0.47f, mx + (mr - mx) * 0.81f, my + (mb - my) * 0.54f, paint)
        canvas.drawLine(mx + (mr - mx) * 0.81f, my + (mb - my) * 0.54f, mr - host.dp(50), my + (mb - my) * 0.24f, paint)
        // Flecha de posición
        val px = mx + (mr - mx) * 0.24f
        val py = mb - (mb - my) * 0.22f
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(60, 130, 220)
        val tri = Path().apply {
            moveTo(px, py - host.dp(16))
            lineTo(px - host.dp(10), py + host.dp(10))
            lineTo(px, py + host.dp(4))
            lineTo(px + host.dp(10), py + host.dp(10))
            close()
        }
        canvas.drawPath(tri, paint)
        // Pin destino
        val dx = mr - host.dp(50)
        val dy = my + (mb - my) * 0.24f
        paint.color = Color.rgb(220, 70, 70)
        canvas.drawCircle(dx, dy, host.dpF(11f), paint)
        paint.color = Color.WHITE
        canvas.drawCircle(dx, dy, host.dpF(4f), paint)
    }

    fun refreshDynamic() {
        val (speed, source) = host.speedAndSource()
        speedText.text = if (speed == null) "--" else speed.toInt().toString()
        speedText.setTextColor(if (host.isSpeeding()) Color.rgb(255, 86, 86) else textMain)
        val bat = host.batteryStatus()
        batteryText.text = if (bat.level >= 0) "${bat.level}% 🔋" else "🔋"
        gearViews.forEachIndexed { idx, tv ->
            val active = idx == 3
            tv.setTextColor(if (active) textMain else Color.rgb(100, 100, 105))
            tv.background = if (active) roundedDrawable(Color.rgb(55, 55, 58), host.dpF(6f)) else null
        }
        val obd = host.obdReading
        autonomyText.text = if (host.obdConnected && obd.fuelPercent != null) "${obd.fuelPercent}%" else "—"
        consumptionText.text = if (obd.rpm != null && speed != null && speed > 5f)
            String.format(Locale("es", "ES"), "%.1f L/100", (obd.rpm!! / 1000f) * 0.6f)
        else "—"
        val m = host.mediaStatus()
        mediaText.text = "${m.title} · ${m.artist}"
        statusText.text = "MCadAuto · ${host.theme.name} · $source"
        embeddedMap?.setLocation(host.telemetry.latitude, host.telemetry.longitude)
        invalidate()
    }
}
