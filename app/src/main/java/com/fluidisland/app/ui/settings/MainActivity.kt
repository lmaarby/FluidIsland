package com.fluidisland.app.ui.settings

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fluidisland.app.FluidIslandApp
import com.fluidisland.app.data.model.IslandConfig
import com.fluidisland.app.data.model.IslandEvent
import com.fluidisland.app.data.model.ProgressSegmentData
import com.fluidisland.app.data.model.SystemToastType
import com.fluidisland.app.data.repository.IslandStateRepository
import com.fluidisland.app.util.CutoutDetector
import com.fluidisland.app.util.PermissionHelper
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Mandatory Android 16 / 17 edge-to-edge compliance
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            val scheme = darkColorScheme(
                primary = Color(0xFF38BDF8),
                secondary = Color(0xFF4ADE80),
                background = Color(0xFF09090B),
                surface = Color(0xFF141419),
                surfaceVariant = Color(0xFF1E1E26)
            )
            MaterialTheme(colorScheme = scheme) {
                FluidIslandSettingsApp()
            }
        }
    }
}

@Composable
private fun FluidIslandSettingsApp() {
    val config by FluidIslandApp.instance.configDataStore.configFlow.collectAsState(
        initial = IslandConfig.GALAXY_A54_PRESET
    )
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }

    // Predictive Back compliance for Android 16 / 17
    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    val updateConfig: ((IslandConfig) -> IslandConfig) -> Unit = { transform ->
        scope.launch { FluidIslandApp.instance.configDataStore.updateConfig(transform) }
    }

    Scaffold(
        containerColor = Color(0xFF09090B),
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF121217)) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Shield, contentDescription = null) },
                    label = { Text("Setup") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                    label = { Text("Calibrate") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                    label = { Text("Behavior") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> SetupScreen(config = config, onUpdateConfig = updateConfig)
                1 -> CalibrationScreen(config = config, onUpdateConfig = updateConfig)
                2 -> BehaviorScreen(config = config, onUpdateConfig = updateConfig)
            }
        }
    }
}

@SuppressLint("BatteryLife")
@Composable
private fun SetupScreen(
    config: IslandConfig,
    onUpdateConfig: ((IslandConfig) -> IslandConfig) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasAccessibility by remember { mutableStateOf(PermissionHelper.isAccessibilityEnabled(context)) }
    var hasNotifications by remember { mutableStateOf(PermissionHelper.isNotificationListenerEnabled(context)) }
    var hasBluetooth by remember { mutableStateOf(PermissionHelper.isBluetoothConnectGranted(context)) }
    var hasPostNotif by remember { mutableStateOf(PermissionHelper.isPostNotificationsGranted(context)) }
    var hasBattery by remember { mutableStateOf(PermissionHelper.isIgnoringBatteryOptimizations(context)) }

    val refreshPermissions = {
        hasAccessibility = PermissionHelper.isAccessibilityEnabled(context)
        hasNotifications = PermissionHelper.isNotificationListenerEnabled(context)
        hasBluetooth = PermissionHelper.isBluetoothConnectGranted(context)
        hasPostNotif = PermissionHelper.isPostNotificationsGranted(context)
        hasBattery = PermissionHelper.isIgnoringBatteryOptimizations(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshPermissions() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FluidIsland",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "One UI 8.5 / 9 Edition • ${PermissionHelper.getDeviceOsSummary()}",
                    color = Color(0xFF38BDF8),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Switch(
                checked = config.enabled,
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(enabled = enabled) } }
            )
        }

        // One UI 8.5 / 9 Sideload Helper Banner
        if (!hasAccessibility || !hasNotifications) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1826)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "One UI 8.5 / 9 Sideload Unlock (Do This First)",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "If Accessibility or Notification access says "Restricted setting", open App Info below -> tap ⋮ (top right) -> Allow restricted settings. Also ensure Android 17 Advanced Protection is off if Accessibility is locked.",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp
                    )
                    FilledTonalButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open App Info -> Allow Restricted Settings", fontSize = 12.sp)
                    }
                }
            }
        }

        SectionTitle("Required Permissions")

        PermissionCard(
            title = "1. Overlay Accessibility Service",
            subtitle = "Settings -> Accessibility -> Installed apps -> FluidIsland Overlay.",
            granted = hasAccessibility,
            onAction = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        )

        PermissionCard(
            title = "2. Notification & Live Updates Access",
            subtitle = "Captures Music, Android 16/17 Live Updates (Zomato/Swiggy/Uber), Calls & Timers.",
            granted = hasNotifications,
            onAction = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PermissionCard(
                title = "3. Bluetooth Audio Device Name",
                subtitle = "Shows your earbuds name when connected.",
                granted = hasBluetooth,
                onAction = { permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) }
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPostNotif) {
            PermissionCard(
                title = "4. Notifications Permission",
                subtitle = "Allows Android 16/17 status diagnostics if needed.",
                granted = hasPostNotif,
                onAction = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            )
        }

        PermissionCard(
            title = "5. Unrestricted Battery (Prevent One UI Sleep)",
            subtitle = "Keep FluidIsland out of Samsung Deep Sleep.",
            granted = hasBattery,
            onAction = {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                context.startActivity(intent)
            }
        )

        SectionTitle("Test Live Island Now")
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141419)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            IslandStateRepository.upsertEvent(
                                IslandEvent.Media(
                                    id = "demo_media",
                                    packageName = context.packageName,
                                    title = "Blinding Lights",
                                    artist = "The Weeknd",
                                    albumArt = null,
                                    isPlaying = true,
                                    durationMs = 200_000L,
                                    positionMs = 64_000L,
                                    positionUpdateTimeMs = android.os.SystemClock.elapsedRealtime(),
                                    playbackSpeed = 1f,
                                    accentColor = Color(0xFFF43F5E)
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Media Pill", fontSize = 12.sp)
                    }

                    FilledTonalButton(
                        onClick = {
                            IslandStateRepository.upsertEvent(
                                IslandEvent.TimerOrProgress(
                                    id = "demo_live_update",
                                    packageName = context.packageName,
                                    appName = "Delivery",
                                    title = "Order arriving soon",
                                    subtitle = "Partner is 400m away",
                                    shortChipText = "4 min",
                                    isPromotedLiveUpdate = true,
                                    isChronometer = false,
                                    baseTimeMs = System.currentTimeMillis(),
                                    isCountDown = false,
                                    progress = 72,
                                    maxProgress = 100,
                                    segments = listOf(
                                        ProgressSegmentData(35, Color(0xFF4ADE80)),
                                        ProgressSegmentData(40, Color(0xFF38BDF8)),
                                        ProgressSegmentData(25, Color(0xFFFB923C))
                                    ),
                                    iconBitmap = null,
                                    accentColor = Color(0xFF38BDF8)
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ Live Update", fontSize = 12.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            IslandStateRepository.upsertEvent(
                                event = IslandEvent.SystemToast(
                                    id = "demo_charge",
                                    type = SystemToastType.CHARGING,
                                    title = "Super Fast Charging",
                                    subtitle = "84% Battery",
                                    percent = 84,
                                    accentColor = Color(0xFF4ADE80)
                                ),
                                autoExpandMs = 2500L,
                                autoRemoveMs = 3100L
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Charge Toast", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = { IslandStateRepository.clearAllDemoEvents() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Clear Demo", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibrationScreen(
    config: IslandConfig,
    onUpdateConfig: ((IslandConfig) -> IslandConfig) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Galaxy A54 Cutout Alignment",
            color = Color.White,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Auto-detect reads your exact DisplayCutout metrics (adapts to One UI Screen Zoom) or fine-tune manually below.",
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 12.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    val detected = CutoutDetector.detect(context)
                    onUpdateConfig {
                        it.copy(
                            offsetX = detected.offsetX,
                            offsetY = detected.offsetY,
                            compactHeightDp = detected.compactHeightDp,
                            cameraGapDp = detected.cameraGapDp
                        )
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Auto-Detect Cutout", fontSize = 12.sp)
            }

            OutlinedButton(
                onClick = {
                    val p = IslandConfig.GALAXY_A54_PRESET
                    onUpdateConfig {
                        it.copy(
                            offsetX = p.offsetX,
                            offsetY = p.offsetY,
                            compactWidthDp = p.compactWidthDp,
                            compactHeightDp = p.compactHeightDp,
                            cameraGapDp = p.cameraGapDp
                        )
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("A54 Preset", fontSize = 12.sp)
            }
        }

        ToggleRow(
            title = "Keep Pill Visible While Idle",
            subtitle = "Turn on while aligning around your punch-hole lens.",
            checked = config.showIdleCutout,
            onCheckedChange = { v -> onUpdateConfig { it.copy(showIdleCutout = v) } }
        )

        SliderCard(
            label = "Vertical Position (Y Offset)",
            valueText = "${config.offsetY} dp",
            value = config.offsetY.toFloat(),
            range = -10f..48f,
            onChange = { v -> onUpdateConfig { it.copy(offsetY = v.toInt()) } }
        )

        SliderCard(
            label = "Horizontal Position (X Offset)",
            valueText = "${config.offsetX} dp",
            value = config.offsetX.toFloat(),
            range = -120f..120f,
            onChange = { v -> onUpdateConfig { it.copy(offsetX = v.toInt()) } }
        )

        SliderCard(
            label = "Compact Pill Width",
            valueText = "${config.compactWidthDp} dp",
            value = config.compactWidthDp.toFloat(),
            range = 130f..260f,
            onChange = { v -> onUpdateConfig { it.copy(compactWidthDp = v.toInt()) } }
        )

        SliderCard(
            label = "Compact Pill Height",
            valueText = "${config.compactHeightDp} dp",
            value = config.compactHeightDp.toFloat(),
            range = 26f..46f,
            onChange = { v -> onUpdateConfig { it.copy(compactHeightDp = v.toInt()) } }
        )

        SliderCard(
            label = "Camera Lens Dead-Zone Gap",
            valueText = "${config.cameraGapDp} dp",
            value = config.cameraGapDp.toFloat(),
            range = 14f..60f,
            onChange = { v -> onUpdateConfig { it.copy(cameraGapDp = v.toInt()) } }
        )

        ToggleRow(
            title = "One UI Frosted Hairline Outline",
            subtitle = "Crisp 1dp dark-glass rim for light apps and wallpapers.",
            checked = config.showBorder,
            onCheckedChange = { v -> onUpdateConfig { it.copy(showBorder = v) } }
        )
    }
}

@Composable
private fun BehaviorScreen(
    config: IslandConfig,
    onUpdateConfig: ((IslandConfig) -> IslandConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Behavior & One UI Integration",
            color = Color.White,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        SectionTitle("One UI 8.5 / 9 Coexistence")
        ToggleRow(
            title = "Hide on Lock Screen",
            subtitle = "Lets One UI's Stretch Clock and Now Bar handle the lock screen cleanly.",
            checked = config.hideOnLockScreen,
            onCheckedChange = { v -> onUpdateConfig { it.copy(hideOnLockScreen = v) } }
        )
        ToggleRow(
            title = "Capture Android 16/17 Live Updates",
            subtitle = "Surfaces ProgressStyle & MetricStyle live cards (Zomato, Swiggy, Uber, Maps) in the Island.",
            checked = config.captureLiveUpdates,
            onCheckedChange = { v -> onUpdateConfig { it.copy(captureLiveUpdates = v) } }
        )
        ToggleRow(
            title = "Auto-Hide in Landscape",
            subtitle = "Keeps full-screen videos and games completely unobstructed.",
            checked = config.hideInLandscape,
            onCheckedChange = { v -> onUpdateConfig { it.copy(hideInLandscape = v) } }
        )

        SectionTitle("Gestures")
        ToggleRow(
            title = "Single Tap Expands Card",
            subtitle = "Off = Tap opens app, Long-press expands (classic iOS).",
            checked = config.tapExpands,
            onCheckedChange = { v -> onUpdateConfig { it.copy(tapExpands = v) } }
        )

        SectionTitle("Live Alerts & Fluid Cloud Toasts")
        ToggleRow(
            title = "Live Media Player",
            subtitle = "Album art, dynamic waveform visualizer, and live seekbar.",
            checked = config.enableMedia,
            onCheckedChange = { v -> onUpdateConfig { it.copy(enableMedia = v) } }
        )
        ToggleRow(
            title = "Heads-Up Notifications",
            subtitle = "Auto-expands incoming messages with quick actions.",
            checked = config.enableNotifications,
            onCheckedChange = { v -> onUpdateConfig { it.copy(enableNotifications = v) } }
        )
        ToggleRow(
            title = "Charging Fluid Toast",
            subtitle = "Super Fast Charging badge and animated battery ring.",
            checked = config.enableChargingToast,
            onCheckedChange = { v -> onUpdateConfig { it.copy(enableChargingToast = v) } }
        )
        ToggleRow(
            title = "Bluetooth Audio Toast",
            subtitle = "Shows connected earbuds/headphone banner.",
            checked = config.enableBluetoothToast,
            onCheckedChange = { v -> onUpdateConfig { it.copy(enableBluetoothToast = v) } }
        )
        ToggleRow(
            title = "Sound Mode Indicator",
            subtitle = "iOS-style Sound / Vibrate / Silent pill alert.",
            checked = config.enableRingerToast,
            onCheckedChange = { v -> onUpdateConfig { it.copy(enableRingerToast = v) } }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        color = Color(0xFF38BDF8),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun PermissionCard(
    title: String,
    subtitle: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141419)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (granted) Color(0xFF22C55E).copy(alpha = 0.35f) else Color(0xFF27272F),
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (granted) Color(0xFF4ADE80) else Color(0xFFF59E0B),
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
            if (!granted) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Grant", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun SliderCard(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141419)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(valueText, color = Color(0xFF38BDF8), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = value.coerceIn(range.start, range.endInclusive),
                onValueChange = onChange,
                valueRange = range
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141419)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
