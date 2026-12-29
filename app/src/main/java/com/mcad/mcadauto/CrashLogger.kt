package com.mcad.mcadauto

import android.content.Context
import android.content.Intent
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Registra excepciones no capturadas en almacenamiento privado y permite exportar un informe. */
object CrashLogger {
    private const val FILE_NAME = "mcadauto_crash.log"
    private const val MAX_BYTES = 256L * 1024L

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { append(context, thread.name, error) }
            previous?.uncaughtException(thread, error)
        }
    }

    fun append(context: Context, source: String, error: Throwable) {
        val file = File(context.filesDir, FILE_NAME)
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val text = buildString {
            append("\n===== $stamp · $source =====\n")
            append(error.stackTraceToString())
        }
        file.appendText(text)
        if (file.length() > MAX_BYTES) {
            val lines = file.readLines().takeLast(400)
            file.writeText(lines.joinToString("\n"))
        }
    }

    fun report(context: Context): String {
        val file = File(context.filesDir, FILE_NAME)
        return if (file.exists() && file.length() > 0) file.readText().takeLast(12_000)
        else "Sin incidentes registrados en este dispositivo."
    }

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
    }

    fun shareIntent(context: Context): Intent? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists() || file.length() == 0L) return null
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "MCadAuto · informe de incidencias")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }.let { Intent.createChooser(it, "Compartir informe MCadAuto") }
    }
}
