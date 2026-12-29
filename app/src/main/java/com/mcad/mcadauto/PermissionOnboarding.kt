package com.mcad.mcadauto

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/** Primer arranque: solicita con explicación los permisos que el launcher necesita en la radio. */
object PermissionOnboarding {
    private const val PREF_DONE = "onboarding_done_v1"
    private const val REQ_PERMISSIONS = 720

    private fun runtimePermissions(): Array<String> = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= 31) add(Manifest.permission.BLUETOOTH_CONNECT)
        add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
    }.toTypedArray()

    fun hasMediaAccess(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        return flat.split(':').any { it.equals("${context.packageName}/${CarMediaNotificationListener::class.java.name}", true) }
    }

    fun missing(context: Context): List<String> {
        val missing = runtimePermissions().filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }.toMutableList()
        if (!hasMediaAccess(context)) missing.add("notification_listener")
        return missing
    }

    fun maybeShow(activity: Activity) {
        val prefs = activity.getSharedPreferences(LauncherThemes.PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(PREF_DONE, false)) return
        prefs.edit().putBoolean(PREF_DONE, true).apply()
        val list = missing(activity)
        if (list.isEmpty()) return
        AlertDialog.Builder(activity)
            .setTitle("Bienvenido a MCadAuto")
            .setMessage(
                "Para que el launcher funcione al completo en esta radio necesita permisos de " +
                    "ubicación (GPS/velocidad), Bluetooth (ZLink automático), micrófono (voz), " +
                    "notificaciones y acceso a sesiones multimedia (Spotify/reproductores).\n\n" +
                    "Faltan: ${list.joinToString(", ") { label(it) }}. " +
                    "Puedes concederlos ahora o más tarde desde Ajustes → Permisos."
            )
            .setPositiveButton("Conceder ahora") { _, _ ->
                val runtime = list.filter { it != "notification_listener" }
                if (runtime.isNotEmpty()) {
                    ActivityCompat.requestPermissions(activity, runtime.toTypedArray(), REQ_PERMISSIONS)
                }
                if (list.contains("notification_listener")) {
                    runCatching {
                        activity.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                    }
                }
            }
            .setNegativeButton("Más tarde", null)
            .show()
    }

    fun label(key: String): String = when (key) {
        Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION -> "Ubicación"
        Manifest.permission.BLUETOOTH_CONNECT -> "Bluetooth cercano"
        Manifest.permission.RECORD_AUDIO -> "Micrófono"
        Manifest.permission.POST_NOTIFICATIONS -> "Notificaciones"
        "notification_listener" -> "Acceso multimedia"
        else -> key.substringAfterLast(".")
    }
}
