package com.alamin7ah.glowlauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val Ink = Color(0xFF173A48)
private val Glass = Color(0x553B6870)
private val Accent = Color(0xFF087FCE)

data class LaunchApp(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        setContent { GlowHome() }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlowHome() {
    val context = LocalContext.current
    val pm = context.packageManager
    val apps = remember {
        pm.getInstalledApplications(0)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != context.packageName }
            .map { LaunchApp(pm.getApplicationLabel(it).toString(), it.packageName, pm.getApplicationIcon(it)) }
            .sortedBy { it.label.lowercase() }
    }
    var page by remember { mutableIntStateOf(0) }
    var library by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val bg = Brush.linearGradient(listOf(Color(0xFF438FC2), Color(0xFF65A99B), Color(0xFF3C9BB1)))
    val filtered = remember(apps, query) { apps.filter { it.label.contains(query, true) } }

    Box(Modifier.fillMaxSize().background(bg)) {
        // Soft translucent wallpaper orbs
        Box(Modifier.offset(x = (-95).dp, y = 150.dp).size(340.dp).clip(CircleShape).background(Color.White.copy(alpha = .10f)))
        Box(Modifier.align(Alignment.BottomEnd).offset(x = 105.dp, y = (-190).dp).size(360.dp).clip(CircleShape).background(Color.White.copy(alpha = .09f)))

        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("12:49", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("◉  ▮▮▮  Wi-Fi  65%", color = Color.White, fontSize = 12.sp)
            }

            if (library) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).clip(RoundedCornerShape(28.dp)).background(Glass).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, null, tint = Color.White)
                    Spacer(Modifier.width(10.dp))
                    androidx.compose.foundation.text.BasicTextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.weight(1f), singleLine = true,
                        decorationBox = { inner -> if (query.isEmpty()) Text("App Library", color = Color.White.copy(.7f)); inner() },
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 17.sp)
                    )
                    Text("⋮", color = Color.White, fontSize = 24.sp)
                }
                LazyVerticalGrid(columns = GridCells.Fixed(4), contentPadding = PaddingValues(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(filtered, key = { it.packageName }) { app -> AppTile(app) { launch(context, it.packageName) } }
                }
            } else {
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth().weight(1f).pointerInput(page) {
                    detectHorizontalDragGestures(onDragEnd = { }, onHorizontalDrag = { change, drag ->
                        change.consume()
                        if (kotlin.math.abs(drag) > 14f) scope.launch { page = (page + if (drag < 0) 1 else -1).coerceIn(0, 2) }
                    })
                }.padding(horizontal = 22.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
                    val start = page * 12
                    val visible = apps.drop(start).take(12)
                    LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.fillMaxSize(), userScrollEnabled = false, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                        items(visible, key = { it.packageName }) { app -> AppTile(app) { launch(context, it.packageName) } }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) { index ->
                        Box(Modifier.padding(horizontal = 5.dp).size(if (page == index) 9.dp else 7.dp).clip(CircleShape).background(if (page == index) Color.White else Color.White.copy(.35f)))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp).clip(RoundedCornerShape(34.dp)).background(Glass).padding(vertical = 13.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    val dock = apps.take(4)
                    dock.forEach { app -> AppIcon(app, 54) { launch(context, app.packageName) } }
                    Box(Modifier.size(54.dp).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(.22f)).clickable { library = true }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Apps, "App Library", tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                }
            }
        }
        if (!library) {
            Text("Swipe up for App Library", color = Color.White.copy(.7f), fontSize = 11.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 100.dp))
            Box(Modifier.fillMaxSize().pointerInput(Unit) {
                var total = 0f
                detectHorizontalDragGestures(onDragEnd = { total = 0f }, onHorizontalDrag = { c, d -> total += d; c.consume(); if (kotlin.math.abs(total) > 90f) { page = (page + if (total < 0) 1 else -1).coerceIn(0,2); total = 0f } })
            })
        }
        if (!library) {
            Box(Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 142.dp).size(46.dp).clip(CircleShape).background(Glass).clickable { library = true }, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Apps, "Open app library", tint = Color.White)
            }
        } else {
            Box(Modifier.align(Alignment.BottomStart).padding(16.dp).clip(RoundedCornerShape(20.dp)).background(Glass).clickable { library = false }.padding(12.dp)) {
                Text("← Home", color = Color.White)
            }
        }
    }
}

@Composable
private fun AppTile(app: LaunchApp, onClick: (LaunchApp) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().clickable { onClick(app) }) {
        AppIcon(app, 58)
        Spacer(Modifier.height(6.dp))
        Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun AppIcon(app: LaunchApp, size: Int) {
    val context = LocalContext.current
    val bitmap = remember(app.packageName) {
        val drawable = app.icon
        val bmp = android.graphics.Bitmap.createBitmap(size * 3, size * 3, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        drawable.setBounds(0, 0, bmp.width, bmp.height)
        drawable.draw(canvas)
        androidx.compose.ui.graphics.asImageBitmap(bmp)
    }
    androidx.compose.foundation.Image(bitmap, contentDescription = app.label, modifier = Modifier.size(size.dp).clip(RoundedCornerShape(18.dp)))
}

private fun launch(context: android.content.Context, packageName: String) {
    context.packageManager.getLaunchIntentForPackage(packageName)?.let { context.startActivity(it) }
}
