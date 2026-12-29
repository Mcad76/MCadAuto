package com.mcad.mcadauto

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.annotation.SuppressLint
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/**
 * Detecta conexión/desconexión Bluetooth y lanza ZLink (o la app configurada)
 * cuando se conecta el dispositivo del coche.
 */
class BluetoothAutoConnectReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
        val canReadBt = if (Build.VERSION.SDK_INT >= 31)
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        else ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED
        val name = if (canReadBt) runCatching { device?.name ?: "" }.getOrDefault("") else ""
        val addr = if (canReadBt) runCatching { device?.address ?: "" }.getOrDefault("") else ""
        val prefs = context.getSharedPreferences(LauncherThemes.PREFS, Context.MODE_PRIVATE)

        when (action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                Log.i("MCadAuto", "BT conectado: $name $addr")
                prefs.edit().putString("last_bt_name", name).putString("last_bt_addr", addr)
                    .putLong("last_bt_connected_at", System.currentTimeMillis()).apply()
                if (!ZLinkHelper.shouldTriggerFor(context, device)) return
                val pkg = ZLinkHelper.resolveTargetPackage(context) ?: return
                // Avoid relaunch loop if already foreground-ish; just attempt launch.
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch == null) {
                    ZLinkHelper.recordResult(context, "Sin actividad de lanzamiento para $pkg")
                    return
                }
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(launch) }
                    .onSuccess {
                        Log.i("MCadAuto", "ZLink auto-lanzado: $pkg")
                        ZLinkHelper.recordResult(context, "OK · ${ZLinkHelper.targetLabel(pkg)} · $name")
                    }
                    .onFailure {
                        Log.w("MCadAuto", "No se pudo lanzar $pkg", it)
                        ZLinkHelper.recordResult(context, "Bloqueado: ${it.localizedMessage ?: "error del sistema"}")
                    }
            }
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                Log.i("MCadAuto", "BT desconectado: $name $addr")
                prefs.edit().putLong("last_bt_disconnected_at", System.currentTimeMillis()).apply()
            }
        }
    }
}
