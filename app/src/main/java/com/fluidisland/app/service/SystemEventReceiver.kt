package com.fluidisland.app.service

import android.Manifest
import android.app.KeyguardManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.fluidisland.app.data.model.IslandConfig
import com.fluidisland.app.data.model.IslandEvent
import com.fluidisland.app.data.model.SystemToastType
import com.fluidisland.app.data.repository.IslandStateRepository

class SystemEventReceiver(
    private val configProvider: () -> IslandConfig
) : BroadcastReceiver() {

    private var lastRingerMode: Int = -1

    fun register(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        lastRingerMode = am?.ringerMode ?: -1

        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        IslandStateRepository.setDeviceLocked(km?.isKeyguardLocked == true)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            context,
            this,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    fun unregister(context: Context) {
        try {
            context.unregisterReceiver(this)
        } catch (_: Exception) {
        }
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return

        when (action) {
            Intent.ACTION_SCREEN_OFF -> {
                IslandStateRepository.setDeviceLocked(true)
                return
            }
            Intent.ACTION_SCREEN_ON -> {
                val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                IslandStateRepository.setDeviceLocked(km?.isKeyguardLocked == true)
                return
            }
            Intent.ACTION_USER_PRESENT -> {
                IslandStateRepository.setDeviceLocked(false)
                return
            }
        }

        val config = configProvider()
        if (!config.enabled) return

        when (action) {
            Intent.ACTION_POWER_CONNECTED -> {
                if (!config.enableChargingToast) return
                val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                val level = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 0
                val statusIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val plugged = statusIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
                val label = when (plugged) {
                    BatteryManager.BATTERY_PLUGGED_AC -> "Super Fast Charging"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless Charging"
                    else -> "Charging"
                }
                val accent = if (level >= 80) Color(0xFF4ADE80) else Color(0xFF22C55E)
                IslandStateRepository.upsertEvent(
                    event = IslandEvent.SystemToast(
                        id = "toast_charging",
                        type = SystemToastType.CHARGING,
                        title = label,
                        subtitle = "$level% Battery",
                        percent = level.coerceIn(0, 100),
                        accentColor = accent
                    ),
                    autoExpandMs = 2600L,
                    autoRemoveMs = 3100L
                )
            }

            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                if (!config.enableBluetoothToast) return
                val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                }

                val hasPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.BLUETOOTH_CONNECT
                    ) == PackageManager.PERMISSION_GRANTED

                val deviceName = if (hasPerm) {
                    try {
                        device?.name ?: "Bluetooth Audio"
                    } catch (_: SecurityException) {
                        "Bluetooth Audio"
                    }
                } else {
                    "Bluetooth Connected"
                }

                IslandStateRepository.upsertEvent(
                    event = IslandEvent.SystemToast(
                        id = "toast_bluetooth",
                        type = SystemToastType.BLUETOOTH,
                        title = deviceName,
                        subtitle = "Connected",
                        accentColor = Color(0xFF38BDF8)
                    ),
                    autoExpandMs = 3000L,
                    autoRemoveMs = 3500L
                )
            }

            AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                if (!config.enableRingerToast) return
                val mode = intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1)
                if (mode == -1 || mode == lastRingerMode) return
                lastRingerMode = mode

                val (type, title, color) = when (mode) {
                    AudioManager.RINGER_MODE_SILENT -> Triple(
                        SystemToastType.RINGER_SILENT,
                        "Silent",
                        Color(0xFFEF4444)
                    )
                    AudioManager.RINGER_MODE_VIBRATE -> Triple(
                        SystemToastType.RINGER_VIBRATE,
                        "Vibrate",
                        Color(0xFFF59E0B)
                    )
                    else -> Triple(
                        SystemToastType.RINGER_NORMAL,
                        "Sound",
                        Color(0xFF4ADE80)
                    )
                }
                IslandStateRepository.upsertEvent(
                    event = IslandEvent.SystemToast(
                        id = "toast_ringer",
                        type = type,
                        title = title,
                        subtitle = "Sound Mode",
                        accentColor = color
                    ),
                    autoExpandMs = 1900L,
                    autoRemoveMs = 2300L
                )
            }
        }
    }
}
