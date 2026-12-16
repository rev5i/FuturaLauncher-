package com.futura.launcher

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppItem(val label: String, val pkg: String, val category: String, val icon: ImageBitmap)

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("launcher", Context.MODE_PRIVATE)
    var theme by mutableIntStateOf(sp.getInt("theme", 0))
        private set
    var clockStyle by mutableIntStateOf(sp.getInt("clock", 0))
        private set
    var is24h by mutableStateOf(sp.getBoolean("h24", true))
        private set
    var animations by mutableStateOf(sp.getBoolean("anim", true))
        private set
    var hidden by mutableStateOf(sp.getStringSet("hidden", emptySet())!!.toSet())
        private set
    var dock by mutableStateOf(sp.getString("dock", "")!!.split(",").filter { it.isNotEmpty() })
        private set
    var widgets by mutableStateOf(sp.getStringSet("widgets", setOf("battery", "storage", "notes"))!!.toSet())
        private set
    var note by mutableStateOf(sp.getString("note", "")!!)
        private set

    fun setTheme(v: Int) { theme = v; sp.edit().putInt("theme", v).apply() }
    fun setClock(v: Int) { clockStyle = v; sp.edit().putInt("clock", v).apply() }
    fun set24h(v: Boolean) { is24h = v; sp.edit().putBoolean("h24", v).apply() }
    fun setAnim(v: Boolean) { animations = v; sp.edit().putBoolean("anim", v).apply() }
    fun toggleHidden(p: String) {
        hidden = if (p in hidden) hidden - p else hidden + p
        sp.edit().putStringSet("hidden", hidden).apply()
    }
    fun setDock(l: List<String>) { dock = l; sp.edit().putString("dock", l.joinToString(",")).apply() }
    fun toggleWidget(w: String) {
        widgets = if (w in widgets) widgets - w else widgets + w
        sp.edit().putStringSet("widgets", widgets).apply()
    }
    fun saveNote(s: String) { note = s; sp.edit().putString("note", s).apply() }
}

private fun categoryOf(c: Int) = when (c) {
    ApplicationInfo.CATEGORY_GAME -> "Games"
    ApplicationInfo.CATEGORY_SOCIAL -> "Social"
    ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE -> "Media"
    ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productivity"
    ApplicationInfo.CATEGORY_NEWS -> "News"
    ApplicationInfo.CATEGORY_MAPS -> "Maps"
    else -> "Other"
}

suspend fun loadApps(ctx: Context): List<AppItem> = withContext(Dispatchers.Default) {
    val pm = ctx.packageManager
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    pm.queryIntentActivities(i, 0)
        .filter { it.activityInfo.packageName != ctx.packageName }
        .map { r ->
            AppItem(
                r.loadLabel(pm).toString(), r.activityInfo.packageName,
                categoryOf(r.activityInfo.applicationInfo.category),
                r.loadIcon(pm).toBitmap(96, 96).asImageBitmap()
            )
        }
        .distinctBy { it.pkg }
        .sortedBy { it.label.lowercase() }
}

fun defaultDock(ctx: Context, apps: List<AppItem>): List<String> {
    val pm = ctx.packageManager
    val intents = listOf(
        Intent(Intent.ACTION_DIAL),
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
        Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
        Intent(MediaStore.ACTION_IMAGE_CAPTURE),
    )
    val known = apps.map { it.pkg }.toSet()
    return intents.mapNotNull { pm.resolveActivity(it, 0)?.activityInfo?.packageName }
        .filter { it in known }.distinct()
}

fun launchApp(ctx: Context, pkg: String) {
    val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val o = ActivityOptions.makeCustomAnimation(ctx, android.R.anim.fade_in, android.R.anim.fade_out)
    try { ctx.startActivity(i, o.toBundle()) } catch (_: Exception) {}
}

fun openSettings(ctx: Context, action: String, pkg: String? = null) {
    val i = Intent(action)
    if (pkg != null) i.data = Uri.parse("package:$pkg")
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { ctx.startActivity(i) } catch (_: Exception) {}
}

fun webSearch(ctx: Context, q: String) {
    val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q)))
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { ctx.startActivity(i) } catch (_: Exception) {}
}

fun uninstall(ctx: Context, pkg: String) {
    val i = Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { ctx.startActivity(i) } catch (_: Exception) {}
}

fun appMenu(ctx: Context, prefs: Prefs, app: AppItem, inDock: Boolean): List<Pair<String, () -> Unit>> = listOf(
    (if (inDock) "Remove from dock" else "Add to dock") to {
        val cur = prefs.dock
        prefs.setDock(if (inDock) cur - app.pkg else (cur + app.pkg).takeLast(5))
    },
    (if (app.pkg in prefs.hidden) "Unhide" else "Hide") to { prefs.toggleHidden(app.pkg) },
    "App info" to { openSettings(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app.pkg) },
    "Uninstall" to { uninstall(ctx, app.pkg) },
)
