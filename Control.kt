package com.futura.launcher

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun Tile(emoji: String, label: String, active: Boolean, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.height(86.dp).glass(RoundedCornerShape(22.dp))
            .background(if (active) accent.copy(0.35f) else Color.Transparent)
            .pressable(onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Text(emoji, fontSize = 24.sp)
        Text(label, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
fun ControlCenter(theme: LTheme, onClose: () -> Unit, onSettings: () -> Unit) {
    val ctx = LocalContext.current
    val cm = remember { ctx.getSystemService(CameraManager::class.java) }
    val torchId = remember { runCatching { cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } }.getOrNull() }
    var torch by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val cb = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(id: String, enabled: Boolean) { if (id == torchId) torch = enabled }
        }
        cm.registerTorchCallback(cb, null)
        onDispose { cm.unregisterTorchCallback(cb) }
    }
    val wifiOn = remember {
        val c = ctx.getSystemService(ConnectivityManager::class.java)
        c.getNetworkCapabilities(c.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }
    val audio = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat()
    var vol by remember { mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    val canWrite = Settings.System.canWrite(ctx)
    var br by remember {
        mutableFloatStateOf(runCatching { Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f }.getOrDefault(0.5f))
    }
    var drag by remember { mutableFloatStateOf(0f) }
    val sliderColors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = theme.accent, inactiveTrackColor = Color.White.copy(0.2f))

    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() }
            .pointerInput(Unit) {
                detectVerticalDragGestures(onDragStart = { drag = 0f }, onDragEnd = { if (drag < -120f) onClose() },
                    onDragCancel = { drag = 0f }, onVerticalDrag = { _, d -> drag += d })
            }
    ) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(20.dp).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("CONTROL", color = theme.accent, fontSize = 12.sp, letterSpacing = 4.sp)
                Text("Launcher settings", color = Color.White, fontSize = 13.sp, modifier = Modifier.glass(RoundedCornerShape(16.dp)).pressable(onSettings).padding(horizontal = 14.dp, vertical = 8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile("📶", "Wi-Fi", wifiOn, theme.accent, Modifier.weight(1f)) { openSettings(ctx, Settings.Panel.ACTION_INTERNET_CONNECTIVITY) }
                Tile("🔵", "Bluetooth", false, theme.accent, Modifier.weight(1f)) { openSettings(ctx, Settings.ACTION_BLUETOOTH_SETTINGS) }
                Tile("🔦", "Torch", torch, theme.accent, Modifier.weight(1f)) {
                    if (torchId != null) runCatching { cm.setTorchMode(torchId, !torch) }
                }
                Tile("✈️", "Airplane", false, theme.accent, Modifier.weight(1f)) { openSettings(ctx, Settings.ACTION_AIRPLANE_MODE_SETTINGS) }
            }
            Column(Modifier.fillMaxWidth().glass().padding(horizontal = 18.dp, vertical = 12.dp)) {
                Text("BRIGHTNESS", color = Color.White.copy(0.7f), fontSize = 11.sp, letterSpacing = 2.sp)
                if (canWrite) {
                    Slider(br, {
                        br = it
                        Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                        Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (it * 255).toInt().coerceIn(1, 255))
                    }, colors = sliderColors)
                } else {
                    Text("Tap to allow brightness control", color = theme.accent, fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 14.dp).pressable { openSettings(ctx, Settings.ACTION_MANAGE_WRITE_SETTINGS, ctx.packageName) })
                }
            }
            Column(Modifier.fillMaxWidth().glass().padding(horizontal = 18.dp, vertical = 12.dp)) {
                Text("VOLUME", color = Color.White.copy(0.7f), fontSize = 11.sp, letterSpacing = 2.sp)
                Slider(vol, { vol = it; audio.setStreamVolume(AudioManager.STREAM_MUSIC, it.toInt(), 0) },
                    valueRange = 0f..maxVol, colors = sliderColors)
            }
        }
    }
}
