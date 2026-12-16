package com.futura.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DrawerScreen(prefs: Prefs, theme: LTheme, apps: List<AppItem>, focusSearch: Boolean, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (focusSearch) fr.requestFocus() }
    val visible = remember(apps, prefs.hidden) { apps.filter { it.pkg !in prefs.hidden } }
    val filtered = remember(visible, q) { if (q.isBlank()) visible else visible.filter { it.label.contains(q.trim(), true) } }
    val groups = remember(filtered, q) {
        if (q.isBlank()) filtered.groupBy { it.category }.entries.sortedBy { if (it.key == "Other") "~" else it.key } else emptyList()
    }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(0.6f))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().padding(horizontal = 16.dp)) {
            Row(Modifier.padding(top = 12.dp, bottom = 12.dp).fillMaxWidth().height(52.dp).glass(RoundedCornerShape(26.dp)).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(q, { q = it }, singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                    cursorBrush = SolidColor(theme.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        val first = filtered.firstOrNull()
                        if (first != null) launchApp(ctx, first.pkg) else if (q.isNotBlank()) webSearch(ctx, q)
                    }),
                    modifier = Modifier.fillMaxWidth().focusRequester(fr),
                    decorationBox = { inner ->
                        if (q.isEmpty()) Text("Search ${visible.size} apps…", color = Color.White.copy(0.5f), fontSize = 16.sp)
                        inner()
                    })
            }
            LazyVerticalGrid(GridCells.Fixed(4), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (q.isBlank()) {
                    groups.forEach { (cat, list) ->
                        item(key = "h_$cat", span = { GridItemSpan(maxLineSpan) }) {
                            Text(cat.uppercase(), color = theme.accent, fontSize = 11.sp, letterSpacing = 3.sp,
                                modifier = Modifier.padding(top = 14.dp, bottom = 4.dp, start = 6.dp))
                        }
                        items(list, key = { it.pkg }) { AppIcon(it, prefs) }
                    }
                } else {
                    items(filtered, key = { it.pkg }) { AppIcon(it, prefs) }
                    if (filtered.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("No apps. Press search to look up “$q” on the web.", color = Color.White.copy(0.6f), modifier = Modifier.padding(20.dp))
                    }
                }
            }
        }
    }
}
