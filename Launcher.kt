package com.futura.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer

enum class Screen { Home, Drawer, Control, Settings }

@Composable
fun LauncherApp(prefs: Prefs) {
    val ctx = LocalContext.current
    var screen by remember { mutableStateOf(Screen.Home) }
    var focusSearch by remember { mutableStateOf(false) }
    var apps by remember { mutableStateOf(emptyList<AppItem>()) }
    var reload by remember { mutableIntStateOf(0) }
    var touch by remember { mutableStateOf<Offset?>(null) }
    val theme = Themes[prefs.theme.coerceIn(0, Themes.lastIndex)]

    LaunchedEffect(reload) { apps = loadApps(ctx) }
    LaunchedEffect(apps) {
        if (apps.isNotEmpty() && prefs.dock.isEmpty()) prefs.setDock(defaultDock(ctx, apps))
    }
    DisposableEffect(Unit) {
        val r = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { reload++ } }
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED); addDataScheme("package")
        }
        ContextCompat.registerReceiver(ctx, r, f, ContextCompat.RECEIVER_EXPORTED)
        onDispose { ctx.unregisterReceiver(r) }
    }
    DisposableEffect(Unit) {
        val act = ctx as ComponentActivity
        val l = Consumer<Intent> { screen = Screen.Home }
        act.addOnNewIntentListener(l)
        onDispose { act.removeOnNewIntentListener(l) }
    }
    BackHandler(screen != Screen.Home) { screen = Screen.Home }

    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            awaitEachGesture {
                val d = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                touch = d.position
                do {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    touch = e.changes.firstOrNull { it.pressed }?.position
                } while (e.changes.any { it.pressed })
                touch = null
            }
        }
    ) {
        LiveBackground(theme, prefs.animations) { touch }
        HomeScreen(prefs, theme, apps,
            onDrawer = { f -> focusSearch = f; screen = Screen.Drawer },
            onControl = { screen = Screen.Control },
            onSettings = { screen = Screen.Settings })

        val slideUp = slideInVertically(tween(280)) { it } + fadeIn(tween(280))
        val slideUpOut = slideOutVertically(tween(220)) { it } + fadeOut(tween(220))
        val slideDown = slideInVertically(tween(280)) { -it } + fadeIn(tween(280))
        val slideDownOut = slideOutVertically(tween(220)) { -it } + fadeOut(tween(220))

        AnimatedVisibility(screen == Screen.Drawer, enter = slideUp, exit = slideUpOut) {
            DrawerScreen(prefs, theme, apps, focusSearch) { screen = Screen.Home }
        }
        AnimatedVisibility(screen == Screen.Control, enter = slideDown, exit = slideDownOut) {
            ControlCenter(theme, onClose = { screen = Screen.Home }, onSettings = { screen = Screen.Settings })
        }
        AnimatedVisibility(screen == Screen.Settings, enter = slideUp, exit = slideUpOut) {
            SettingsScreen(prefs, theme, apps) { screen = Screen.Home }
        }
    }
}

@Composable
fun LiveBackground(t: LTheme, animate: Boolean, touch: () -> Offset?) {
    val inf = rememberInfiniteTransition(label = "bg")
    val p by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse), label = "p")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.linearGradient(listOf(t.c1, t.c2), Offset.Zero, Offset(size.width, size.height)))
        val a = if (animate) p else 0.5f
        val c = Offset(size.width * (0.15f + 0.7f * a), size.height * (0.2f + 0.15f * a))
        val r = size.width * 0.9f
        drawCircle(Brush.radialGradient(listOf(t.accent.copy(0.30f), Color.Transparent), c, r), r, c)
        val c2 = Offset(size.width * (0.85f - 0.6f * a), size.height * (0.8f - 0.1f * a))
        drawCircle(Brush.radialGradient(listOf(t.accent.copy(0.15f), Color.Transparent), c2, r), r, c2)
        touch()?.let { o ->
            val rr = size.width * 0.5f
            drawCircle(Brush.radialGradient(listOf(t.accent.copy(0.35f), Color.Transparent), o, rr), rr, o)
        }
    }
}
