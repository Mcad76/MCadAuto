package com.mcad.mcadauto

import java.text.Normalizer

/** Gramática cerrada para Vosk offline y normalización compartida de comandos de voz. */
object VoiceCommands {
    val PHRASES: List<String> = listOf(
        "abre navegación", "abre mapas", "abre waze", "mapa offline", "navegación", "satélites",
        "abre música", "pausa", "reanuda", "siguiente", "anterior", "sube el volumen", "baja el volumen",
        "diagnóstico", "mantenimiento", "configurar canbus", "clima", "velocímetro", "batería", "hora",
        "abre zlink", "conectar coche", "android auto", "carplay", "proyección",
        "tema android auto", "tema tesla", "tema personalizable", "tema ciudad", "tema montaña",
        "tema taller", "cambia tema", "cambiar fondo",
        "escritorio uno", "escritorio dos", "escritorio tres", "siguiente escritorio", "editar escritorio",
        "personalizar widgets", "mover widgets", "escucha continua", "ayuda",
        "abre aplicaciones", "abrir", "llama a"
    )

    /** JSON de gramática soportado por org.vosk.Recognizer(model, sampleRate, grammar). */
    fun voskGrammar(): String = PHRASES.joinToString(",", "[", "]") {
        "\"" + it.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    }

    fun normalize(text: String): String {
        val plain = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
        return plain.replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()
    }

    /** Detecta si un texto reconocido corresponde a un comando de la gramática conocida. */
    fun isKnownCommand(text: String): Boolean {
        val n = normalize(text)
        if (n.isBlank()) return false
        return PHRASES.any { raw -> val p = normalize(raw); n == p || n.startsWith("$p ") || n.contains(p) }
    }
}
