package com.futura.launcher

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun Section(t: String, accent: Color) =
    Text(t.uppercase(), color = accent, fontSize = 11.sp, letterSpacing = 3.sp, modifier = Modifier.padding(top = 22.dp, bottom = 8.dp))

@Composable
private fun Chip(text: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Text(text, color = if (selected) Color.Black else Color.White, fontSize = 13.sp,
        modifier = Modifier.clip(RoundedCornerShape(16.dp))
            .background(if (selected) accent else Color.White.copy(0.14f))
            .pressable(onClick).padding(horizontal = 14.dp, vertical = 8.dp))
}

@Composable
private fun ToggleRow(label: String, on: Boolean, accent: Color, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(on, onChange, colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = Color.White))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(prefs: Prefs, theme: LTheme, apps: List<AppItem>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val a = theme.accent
    Column(Modifier.fillMaxSize().background(Color.Black.copy(0.72f)).statusBarsPadding().navigationBarsPadding()
        .clickable(interactionSource = MutableInteractionSource(), indication = null) {}
        .verticalScroll(rememberScrollState()).padding(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Settings", color = Color.White, fontSize = 26.sp, modifier = Modifier.weight(1f))
            Text("Done", color = a, fontSize = 15.sp, modifier = Modifier.pressable(onClose).padding(8.dp))
        }
        Section("Theme", a)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Themes.forEachIndexed { i, t -> Chip(t.name, prefs.theme == i, a) { prefs.setTheme(i) } }
        }
        Section("Clock style", a)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Classic", "Stacked", "Minimal").forEachIndexed { i, n -> Chip(n, prefs.clockStyle == i, a) { prefs.setClock(i) } }
        }
        ToggleRow("24-hour clock", prefs.is24h, a, prefs::set24h)
        ToggleRow("Animated background", prefs.animations, a, prefs::setAnim)
        Section("Widgets", a)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("battery" to "Battery", "storage" to "Storage", "memory" to "RAM", "notes" to "Notes").forEach { (k, n) ->
                Chip(n, k in prefs.widgets, a) { prefs.toggleWidget(k) }
            }
        }
        Section("Hidden apps (tap to unhide)", a)
        val hidden = apps.filter { it.pkg in prefs.hidden }
        if (hidden.isEmpty()) Text("None", color = Color.White.copy(0.5f), fontSize = 14.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            hidden.forEach { Chip(it.label, false, a) { prefs.toggleHidden(it.pkg) } }
        }
        Section("System", a)
        Text("Set as default launcher", color = Color.Black, fontSize = 14.sp,
            modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(a)
                .pressable { openSettings(ctx, Settings.ACTION_HOME_SETTINGS) }.padding(horizontal = 16.dp, vertical = 10.dp))
        Section("Android limitations", a)
        Text("A launcher cannot replace the system lock screen, read other apps' notifications without a separate notification-access service, or change the system status bar/quick settings. Those are not implemented here.",
            color = Color.White.copy(0.6f), fontSize = 12.sp, lineHeight = 18.sp)
    }
}
