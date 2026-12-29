package com.mcad.mcadauto

import android.content.SharedPreferences
import android.graphics.Color

data class LauncherTheme(
    val id: String,
    val name: String,
    val tagline: String,
    val kicker: String,
    val heading: String,
    val bg: Int,
    val panel: Int,
    val panelAlpha: Int,
    val accent: Int,
    val accentSoft: Int,
    val onAccent: Int,
    val text: Int,
    val muted: Int,
    val cornerDp: Int,
    val strokeDp: Int
)

object LauncherThemes {
    const val PREFS = "mcadauto"
    val DEFAULT_ACCENT: Int = Color.rgb(0, 180, 255)

    fun isLight(color: Int): Boolean =
        (Color.red(color) * 0.299f + Color.green(color) * 0.587f + Color.blue(color) * 0.114f) > 165f

    fun all(customAccent: Int = DEFAULT_ACCENT): List<LauncherTheme> = listOf(
        LauncherTheme(
            id = "android_auto", name = "Android Auto", tagline = "Tarjetas grandes · conducción segura",
            kicker = "ANDROID AUTO", heading = "¿A dónde vamos?",
            bg = Color.rgb(14, 18, 22), panel = Color.rgb(28, 34, 40), panelAlpha = 242,
            accent = Color.rgb(138, 180, 248), accentSoft = Color.rgb(92, 210, 160), onAccent = Color.rgb(10, 24, 40),
            text = Color.rgb(240, 243, 246), muted = Color.rgb(170, 182, 194), cornerDp = 22, strokeDp = 1
        ),
        LauncherTheme(
            id = "tesla", name = "Tesla", tagline = "Minimal premium · control total",
            kicker = "TESLA MODE", heading = "MCadAuto",
            bg = Color.rgb(10, 10, 12), panel = Color.rgb(24, 24, 28), panelAlpha = 238,
            accent = Color.rgb(232, 33, 39), accentSoft = Color.rgb(255, 120, 120), onAccent = Color.WHITE,
            text = Color.rgb(245, 245, 245), muted = Color.rgb(160, 160, 168), cornerDp = 14, strokeDp = 1
        ),
        LauncherTheme(
            id = "custom", name = "Personalizable", tagline = "Tu foto · tus colores",
            kicker = "MY DRIVE", heading = "Tu espacio personal",
            bg = Color.rgb(15, 34, 38), panel = Color.rgb(20, 52, 58), panelAlpha = 230,
            accent = customAccent, accentSoft = Color.rgb(127, 227, 216), onAccent = Color.rgb(5, 32, 30),
            text = Color.WHITE, muted = Color.rgb(169, 214, 210), cornerDp = 18, strokeDp = 1
        ),
        LauncherTheme(
            id = "city", name = "Ciudad", tagline = "Noche urbana · neón",
            kicker = "NIGHT CITY", heading = "Ruta urbana",
            bg = Color.rgb(8, 11, 28), panel = Color.rgb(17, 22, 46), panelAlpha = 232,
            accent = Color.rgb(56, 217, 255), accentSoft = Color.rgb(255, 120, 186), onAccent = Color.rgb(4, 32, 43),
            text = Color.WHITE, muted = Color.rgb(169, 180, 214), cornerDp = 12, strokeDp = 1
        ),
        LauncherTheme(
            id = "mountain", name = "Montaña", tagline = "Amanecer alpino · aire libre",
            kicker = "ALPINE DRIVE", heading = "Buen viaje",
            bg = Color.rgb(9, 25, 40), panel = Color.rgb(13, 38, 56), panelAlpha = 230,
            accent = Color.rgb(95, 208, 192), accentSoft = Color.rgb(159, 231, 220), onAccent = Color.rgb(5, 35, 31),
            text = Color.WHITE, muted = Color.rgb(184, 212, 227), cornerDp = 16, strokeDp = 1
        ),
        LauncherTheme(
            id = "parts", name = "Taller", tagline = "Acero · motor · rendimiento",
            kicker = "ENGINE LAB", heading = "Taller de a bordo",
            bg = Color.rgb(18, 20, 23), panel = Color.rgb(34, 38, 42), panelAlpha = 236,
            accent = Color.rgb(255, 138, 42), accentSoft = Color.rgb(255, 176, 103), onAccent = Color.rgb(42, 20, 2),
            text = Color.rgb(245, 245, 245), muted = Color.rgb(184, 190, 196), cornerDp = 8, strokeDp = 1
        )
    )

    fun colorOptions(): LinkedHashMap<String, Int> = linkedMapOf(
        "Azul Auto" to Color.rgb(138, 180, 248),
        "Turquesa" to Color.rgb(46, 196, 182),
        "Rojo Tesla" to Color.rgb(232, 33, 39),
        "Azul" to Color.rgb(70, 160, 240),
        "Violeta" to Color.rgb(164, 125, 245),
        "Ámbar" to Color.rgb(244, 183, 60),
        "Verde" to Color.rgb(90, 200, 110),
        "Blanco" to Color.rgb(235, 240, 240)
    )

    fun isDayMode(prefs: SharedPreferences): Boolean = when (prefs.getString("day_night_mode", "auto")) {
        "day" -> true
        "night" -> false
        else -> java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) in 7..18
    }

    fun themeFor(prefs: SharedPreferences, index: Int): LauncherTheme {
        val customAccent = prefs.getInt("custom_accent", DEFAULT_ACCENT)
        val list = all(customAccent)
        var base = list[index.coerceIn(0, list.lastIndex)]
        if (base.id == "custom") {
            val onAccent = if (isLight(customAccent)) Color.rgb(8, 30, 30) else Color.WHITE
            base = base.copy(onAccent = onAccent)
        }
        if (isDayMode(prefs)) {
            base = base.copy(
                bg = Color.rgb(224, 232, 240),
                panel = Color.rgb(246, 249, 252),
                panelAlpha = 236,
                text = Color.rgb(18, 26, 36),
                muted = Color.rgb(86, 100, 116),
                accentSoft = if (isLight(base.accent)) Color.rgb(24, 96, 130) else base.accent
            )
        }
        return base
    }
}
