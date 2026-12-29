package com.mcad.mcadauto

import android.bluetooth.BluetoothDevice
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import android.widget.Toast

object ZLinkHelper {
    const val PREF_ENABLED = "zlink_auto_enabled"
    const val PREF_TARGET_PKG = "zlink_target_pkg"
    const val PREF_TRIGGER_ADDR = "zlink_trigger_addr" // empty = any device
    const val PREF_TRIGGER_NAME = "zlink_trigger_name"

    data class Target(val pkg: String, val label: String)

    val knownTargets = listOf(
        Target("com.zjinnova.zlink", "ZLink"),
        Target("com.zjinnova.zlink5", "ZLink5"),
        Target("com.zjinnova.zlink.carplay", "ZLink CarPlay"),
        Target("com.google.android.projection.gearhead", "Android Auto"),
        Target("com.android.car.mapsplaceholder", "Maps (coche)")
    )

    fun prefs(context: Context) = context.getSharedPreferences(LauncherThemes.PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(PREF_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(PREF_ENABLED, enabled).apply()
    }

    fun targetPackage(context: Context): String =
        prefs(context).getString(PREF_TARGET_PKG, "")?.trim().orEmpty()

    fun setTargetPackage(context: Context, pkg: String) {
        prefs(context).edit().putString(PREF_TARGET_PKG, pkg).apply()
    }

    fun triggerAddress(context: Context): String =
        prefs(context).getString(PREF_TRIGGER_ADDR, "")?.trim().orEmpty()

    fun triggerName(context: Context): String =
        prefs(context).getString(PREF_TRIGGER_NAME, "")?.trim().orEmpty()

    fun setTrigger(context: Context, address: String, name: String) {
        prefs(context).edit().putString(PREF_TRIGGER_ADDR, address).putString(PREF_TRIGGER_NAME, name).apply()
    }

    fun installedTargets(context: Context): List<Target> {
        val pm = context.packageManager
        return knownTargets.filter {
            runCatching { pm.getPackageInfo(it.pkg, 0); true }.getOrDefault(false)
        }
    }

    fun resolveTargetPackage(context: Context): String? {
        val configured = targetPackage(context)
        if (configured.isNotBlank() && isInstalled(context, configured)) return configured
        return installedTargets(context).firstOrNull()?.pkg
    }

    fun isInstalled(context: Context, pkg: String): Boolean =
        runCatching { context.packageManager.getPackageInfo(pkg, 0); true }.getOrDefault(false)

    fun launch(context: Context, explicitPkg: String? = null): Boolean {
        val pkg = explicitPkg?.takeIf { it.isNotBlank() } ?: resolveTargetPackage(context)
        if (pkg.isNullOrBlank()) {
            Toast.makeText(context, "ZLink/Android Auto no está instalado. Instálalo o elige la app en Ajustes.", Toast.LENGTH_LONG).show()
            return false
        }
        val pm = context.packageManager
        val intent = pm.getLaunchIntentForPackage(pkg)
            ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            Toast.makeText(context, "No se pudo abrir $pkg: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
            false
        }
    }

    fun shouldTriggerFor(context: Context, device: BluetoothDevice?): Boolean {
        if (!isEnabled(context)) return false
        val addr = triggerAddress(context)
        if (addr.isBlank()) return true // any device
        val deviceAddr = runCatching { device?.address.orEmpty() }.getOrDefault("")
        return deviceAddr.isNotBlank() && deviceAddr.equals(addr, ignoreCase = true)
    }

    fun targetLabel(pkg: String): String = knownTargets.firstOrNull { it.pkg == pkg }?.label ?: pkg

    const val PREF_LAST_RESULT = "zlink_last_result"

    /** Estado legible del auto-lanzado: permite ver por qué no se dispara en una radio concreta. */
    fun diagnose(context: Context): String {
        val enabled = isEnabled(context)
        val pkg = resolveTargetPackage(context)
        val installed = installedTargets(context)
        val trigger = triggerAddress(context)
        val btPermission = if (Build.VERSION.SDK_INT >= 31)
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        else ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED
        val lastResult = prefs(context).getString(PREF_LAST_RESULT, "Sin intentos registrados")
        return buildString {
            append("Auto-lanzado: ${if (enabled) "ACTIVO" else "DESACTIVADO"}\n")
            append("App destino: ${pkg?.let { targetLabel(it) } ?: "no detectada"}\n")
            append("Apps instaladas: ${installed.joinToString { it.label }.ifBlank { "ninguna" }}\n")
            append("Permiso Bluetooth: ${if (btPermission) "concedido" else "FALTA (concede Bluetooth cercano)"}\n")
            append("Disparador: ${if (trigger.isBlank()) "cualquier dispositivo" else triggerName(context).ifBlank { trigger }}\n")
            append("Último intento: $lastResult")
        }
    }

    fun recordResult(context: Context, message: String) {
        prefs(context).edit().putString(PREF_LAST_RESULT, message).apply()
    }
}
