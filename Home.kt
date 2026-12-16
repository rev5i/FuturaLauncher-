package com.futura.launcher

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Environment
import android.os.StatFs
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.pressable(onClick: () -> Unit, onLong: (() -> Unit)? = null): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.90f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "press")
    return this.graphicsLayer { scaleX = s; scaleY = s }
        .combinedClickable(interactionSource = src, indication = null, onClick = onClick, onLongClick = onLong)
}

@Composable
fun AppIcon(app: AppItem, prefs: Prefs, showLabel: Boolean = true, inDock: Boolean = false) {
    val ctx = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    Box {
        Column(Modifier.pressable({ launchApp(ctx, app.pkg) }, { menu = true }).padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Image(app.icon, app.label, Modifier.size(54.dp))
            if (showLabel) Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp).widthIn(max = 72.dp))
        }
        DropdownMenu(menu, { menu = false }) {
            appMenu(ctx, prefs, app, inDock).forEach { (t, a) ->
                DropdownMenuItem(text = { Text(t) }, onClick = { menu = false; a() })
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    prefs: Prefs, theme: LTheme, apps: List<AppItem>,
    onDrawer: (Boolean) -> Unit, onControl: () -> Unit, onSettings: () -> Unit,
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); delay(15_000) } }
    val pager = rememberPagerState { 2 }
    var drag by remember { mutableFloatStateOf(0f) }
    val dockApps = prefs.dock.mapNotNull { p -> apps.firstOrNull { it.pkg == p } }

    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = { if (drag < -150f) onDrawer(false) else if (drag > 150f) onControl() },
                    onDragCancel = { drag = 0f },
                    onVerticalDrag = { _, d -> drag += d })
            }
            .statusBarsPadding().navigationBarsPadding()
    ) {
        HorizontalPager(pager, Modifier.fillMaxSize().padding(bottom = 150.dp)) { page ->
            if (page == 0) ClockPage(prefs, theme, now, onSettings, onDrawer) else WidgetsPage(prefs, theme)
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                repeat(2) { i ->
                    Box(Modifier.size(if (pager.currentPage == i) 18.dp else 6.dp, 6.dp).clip(CircleShape)
                        .background(if (pager.currentPage == i) theme.accent else Color.White.copy(0.35f)))
                }
            }
            Row(Modifier.glass(RoundedCornerShape(32.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                dockApps.forEach { AppIcon(it, prefs, showLabel = false, inDock = true) }
                if (dockApps.isEmpty()) Text("Long-press an app → Add to dock", color = Color.White.copy(0.7f),
                    fontSize = 12.sp, modifier = Modifier.padding(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockPage(prefs: Prefs, theme: LTheme, now: LocalDateTime, onSettings: () -> Unit, onDrawer: (Boolean) -> Unit) {
    val hh = now.format(DateTimeFormatter.ofPattern(if (prefs.is24h) "HH" else "hh"))
    val mm = now.format(DateTimeFormatter.ofPattern("mm"))
    val date = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))
    val style = prefs.clockStyle
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp).padding(top = 56.dp)) {
        Column(
            Modifier.fillMaxWidth().combinedClickable(onClick = {}, onLongClick = onSettings),
            horizontalAlignment = if (style == 2) Alignment.Start else Alignment.CenterHorizontally
        ) {
            when (style) {
                0 -> Text("$hh:$mm", fontSize = 88.sp, fontWeight = FontWeight.Thin, color = Color.White)
                1 -> {
                    Text(hh, fontSize = 120.sp, lineHeight = 104.sp, fontWeight = FontWeight.Thin, color = Color.White)
                    Text(mm, fontSize = 120.sp, lineHeight = 104.sp, fontWeight = FontWeight.Thin, color = theme.accent)
                }
                else -> Text("$hh:$mm", fontSize = 44.sp, fontWeight = FontWeight.Light, color = Color.White)
            }
            Text(date.uppercase(), fontSize = 13.sp, letterSpacing = 3.sp, color = Color.White.copy(0.75f),
                modifier = Modifier.padding(top = 6.dp))
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.fillMaxWidth().height(54.dp).glass(RoundedCornerShape(27.dp)).pressable({ onDrawer(true) }).padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(theme.accent))
            Text("Search apps or the web", color = Color.White.copy(0.7f), fontSize = 15.sp, modifier = Modifier.padding(start = 14.dp))
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun batteryPercent(): Int {
    val ctx = LocalContext.current
    var p by remember { mutableIntStateOf(-1) }
    DisposableEffect(Unit) {
        val r = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val l = i.getIntExtra("level", 0); val s = i.getIntExtra("scale", 100)
                p = l * 100 / s.coerceAtLeast(1)
            }
        }
        val sticky = ContextCompat.registerReceiver(ctx, r, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_EXPORTED)
        if (sticky != null) r.onReceive(ctx, sticky)
        onDispose { ctx.unregisterReceiver(r) }
    }
    return p
}

@Composable
private fun StatCard(title: String, value: String, fraction: Float, accent: Color) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "bar")
    Column(Modifier.fillMaxWidth().glass().padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = Color.White.copy(0.75f), fontSize = 13.sp, letterSpacing = 1.5.sp)
            Text(value, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
        Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(0.15f))) {
            Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(CircleShape).background(accent))
        }
    }
}

@Composable
fun WidgetsPage(prefs: Prefs, theme: LTheme) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(top = 56.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("WIDGETS", color = Color.White.copy(0.6f), fontSize = 12.sp, letterSpacing = 4.sp)
        if ("battery" in prefs.widgets) {
            val b = batteryPercent()
            StatCard("BATTERY", if (b >= 0) "$b%" else "—", b / 100f, theme.accent)
        }
        if ("storage" in prefs.widgets) {
            val st = StatFs(Environment.getDataDirectory().path)
            val total = st.blockCountLong * st.blockSizeLong
            val free = st.availableBlocksLong * st.blockSizeLong
            StatCard("STORAGE", "%.1f / %.1f GB free".format(free / 1e9, total / 1e9), 1f - free.toFloat() / total, theme.accent)
        }
        if ("memory" in prefs.widgets) {
            var used by remember { mutableFloatStateOf(0f) }
            var label by remember { mutableStateOf("") }
            LaunchedEffect(Unit) {
                val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                while (true) {
                    val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
                    used = 1f - mi.availMem.toFloat() / mi.totalMem
                    label = "%.1f GB free".format(mi.availMem / 1e9)
                    delay(5000)
                }
            }
            StatCard("RAM", label, used, theme.accent)
        }
        if ("notes" in prefs.widgets) {
            Column(Modifier.fillMaxWidth().glass().padding(18.dp)) {
                Text("QUICK NOTE", color = Color.White.copy(0.75f), fontSize = 13.sp, letterSpacing = 1.5.sp)
                BasicTextField(prefs.note, prefs::saveNote,
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                    cursorBrush = SolidColor(theme.accent),
                    modifier = Modifier.padding(top = 10.dp).fillMaxWidth().heightIn(min = 70.dp),
                    decorationBox = { inner ->
                        if (prefs.note.isEmpty()) Text("Write something…", color = Color.White.copy(0.4f), fontSize = 15.sp)
                        inner()
                    })
            }
        }
    }
}
