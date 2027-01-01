package com.alamin7ah.glowlauncher

import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val White = Color.White
private val Glass = Color(0x55314F59)
private val GlassStrong = Color(0x88314F59)
private val Ink = Color(0xFF183D4B)

data class LauncherApp(
    val title: String,
    val packageName: String,
    val icon: android.graphics.drawable.Drawable,
    val category: Int
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        setContent { MaterialTheme { LauncherRoot() } }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LauncherRoot() {
    val context = LocalContext.current
    val pm = context.packageManager
    var refresh by remember { mutableIntStateOf(0) }
    val installed = remember(refresh) {
        pm.getInstalledApplications(0)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != context.packageName }
            .map {
                LauncherApp(
                    pm.getApplicationLabel(it).toString(),
                    it.packageName,
                    pm.getApplicationIcon(it),
                    if (it.category == ApplicationInfo.CATEGORY_GAME) ApplicationInfo.CATEGORY_GAME else it.category
                )
            }.sortedBy { it.title.lowercase(Locale.getDefault()) }
    }
    var page by remember { mutableIntStateOf(0) }
    var screen by remember { mutableStateOf("home") }
    var search by remember { mutableStateOf("") }
    var iconScale by remember { mutableFloatStateOf(1f) }
    var columns by remember { mutableIntStateOf(4) }
    var showLabels by remember { mutableStateOf(true) }
    val pages = maxOf(1, (installed.size + 11) / 12)
    val background = Brush.linearGradient(
        listOf(Color(0xFF438CC0), Color(0xFF68AA9A), Color(0xFF3998B2))
    )
    val filtered = remember(installed, search) {
        installed.filter { it.title.contains(search, ignoreCase = true) }
    }
    BackHandler(enabled = screen != "home") {
        screen = if (screen == "settings") "library" else "home"
        search = ""
    }

    Box(Modifier.fillMaxSize().background(background)) {
        Box(Modifier.offset(x = (-110).dp, y = 145.dp).size(355.dp).clip(CircleShape).background(White.copy(.10f)))
        Box(Modifier.align(Alignment.BottomEnd).offset(x = 110.dp, y = (-170).dp).size(370.dp).clip(CircleShape).background(White.copy(.09f)))

        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                (fadeIn(tween(180)) + slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 12 })
                    .togetherWith(fadeOut(tween(150)) + slideOutHorizontally(tween(190)) { -it / 12 })
            },
            label = "launcher-screen"
        ) { target ->
            when (target) {
                "library" -> LibraryScreen(
                    apps = filtered, search = search, onSearch = { search = it },
                    columns = columns, iconScale = iconScale, showLabels = showLabels,
                    onLaunch = { launchApp(context, it.packageName) },
                    onBack = { screen = "home" }, onSettings = { screen = "settings" }
                )
                "settings" -> SettingsScreen(
                    iconScale = iconScale, onIconScale = { iconScale = it },
                    columns = columns, onColumns = { columns = it },
                    showLabels = showLabels, onShowLabels = { showLabels = it },
                    onBack = { screen = "library" }
                )
                else -> HomeScreen(
                    apps = installed, page = page, pages = pages, iconScale = iconScale,
                    showLabels = showLabels, onPage = { page = it.coerceIn(0, pages - 1) },
                    onLaunch = { launchApp(context, it.packageName) },
                    onOpenLibrary = { search = ""; screen = "library" }
                )
            }
        }
    }
}

@Composable
private fun StatusLine() {
    val time by produceState(initialValue = currentTime(), key1 = Unit) {
        while (true) { value = currentTime(); kotlinx.coroutines.delay(15_000) }
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(time, color = White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text("▮▮▮   Wi-Fi   65%", color = White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

private fun currentTime(): String = SimpleDateFormat("h:mm", Locale.getDefault()).format(Date())

@Composable
private fun HomeScreen(
    apps: List<LauncherApp>, page: Int, pages: Int, iconScale: Float, showLabels: Boolean,
    onPage: (Int) -> Unit, onLaunch: (LauncherApp) -> Unit, onOpenLibrary: () -> Unit
) {
    val pageApps = apps.drop(page * 12).take(12)
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        if (page == 0) ClockWidget()
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.weight(1f).fillMaxWidth()
                .pointerInput(page, pages) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (abs(dragX) > 48f) onPage(page + if (dragX < 0) 1 else -1)
                            dragX = 0f
                        },
                        onHorizontalDrag = { change, amount -> dragX += amount; change.consume() }
                    )
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { if (dragY < -65f) onOpenLibrary(); dragY = 0f },
                        onVerticalDrag = { change, amount -> dragY += amount; change.consume() }
                    )
                }
                .padding(horizontal = 18.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = false,
                contentPadding = PaddingValues(top = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(23.dp)
            ) {
                items(pageApps, key = { it.packageName }) { app ->
                    AppTile(app, iconScale, showLabels, onLaunch)
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pages) { index ->
                Box(
                    Modifier.padding(horizontal = 5.dp).size(if (index == page) 9.dp else 7.dp)
                        .clip(CircleShape).background(if (index == page) White else White.copy(.38f))
                        .clickable { onPage(index) }
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 23.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(34.dp)).background(Glass)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            apps.take(4).forEach { app -> AppIcon(app, (51 * iconScale).toInt().coerceIn(38, 70)) { onLaunch(app) } }
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(17.dp))
                    .background(White.copy(.19f)).clickable { onOpenLibrary() },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.Apps, "All apps", tint = White, modifier = Modifier.size(27.dp)) }
        }
        Text(
            "Swipe up for App Library", color = White.copy(.72f), fontSize = 11.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp, bottom = 5.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)

@Composable
private fun ClockWidget() {
    val time by produceState(initialValue = currentTime(), key1 = Unit) {
        while (true) { value = currentTime(); kotlinx.coroutines.delay(1_000) }
    }
    val date = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date()) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 7.dp)
            .clip(RoundedCornerShape(27.dp)).background(Glass)
            .padding(horizontal = 20.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(date, color = White.copy(.82f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(time, color = White, fontSize = 43.sp, fontWeight = FontWeight.Light, letterSpacing = (-1).sp)
            Text("Make today beautiful", color = White.copy(.72f), fontSize = 11.sp)
        }
        Box(
            Modifier.size(66.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFFB8E8F5), Color(0xFF6C9DF0)))),
            contentAlignment = Alignment.Center
        ) { Text("✦", color = White, fontSize = 34.sp) }
    }
}

@Composable
private fun LibraryScreen(
    apps: List<LauncherApp>, search: String, onSearch: (String) -> Unit,
    columns: Int, iconScale: Float, showLabels: Boolean,
    onLaunch: (LauncherApp) -> Unit, onBack: () -> Unit, onSettings: () -> Unit
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(28.dp)).background(GlassStrong)
                .padding(horizontal = 15.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, null, tint = White)
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = search, onValueChange = onSearch, singleLine = true,
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (search.isEmpty()) Text("App Library · Search apps", color = White.copy(.72f), fontSize = 15.sp)
                    inner()
                },
                textStyle = androidx.compose.ui.text.TextStyle(color = White, fontSize = 15.sp)
            )
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Launcher settings", tint = White) }
        }
        if (search.isNotBlank()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns), contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)
            ) { items(apps, key = { it.packageName }) { AppTile(it, iconScale, showLabels, onLaunch) } }
        } else {
            val groups = listOf(
                "Suggestions" to apps.take(8),
                "Social" to apps.filter { it.category == ApplicationInfo.CATEGORY_SOCIAL },
                "Creativity" to apps.filter { it.category in setOf(ApplicationInfo.CATEGORY_IMAGE, ApplicationInfo.CATEGORY_AUDIO) },
                "Productivity & Finance" to apps.filter { it.category == ApplicationInfo.CATEGORY_PRODUCTIVITY },
                "Games" to apps.filter { it.category == ApplicationInfo.CATEGORY_GAME },
                "Utilities" to apps.filter { it.category == ApplicationInfo.CATEGORY_UNDEFINED || it.category == ApplicationInfo.CATEGORY_MAPS }
            ).filter { it.second.isNotEmpty() }
            LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                groups.forEach { (title, groupApps) ->
                    item(key = title) {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp))
                                .background(Glass).padding(12.dp)
                        ) {
                            Text(title, color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
                            androidx.compose.foundation.layout.FlowRow(
                                maxItemsInEachRow = 4,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                groupApps.take(8).forEach { app ->
                                    Box(Modifier.weight(1f)) { AppTile(app, iconScale * .88f, showLabels, onLaunch) }
                                }
                            }
                        }
                    }
                }
                item {
                    Text("All applications · ${apps.size}", color = White.copy(.8f), fontSize = 12.sp, modifier = Modifier.padding(5.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns), modifier = Modifier.heightIn(max = 1800.dp),
                        userScrollEnabled = false, contentPadding = PaddingValues(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) { items(apps, key = { it.packageName }) { AppTile(it, iconScale, showLabels, onLaunch) } }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = White); Spacer(Modifier.width(5.dp)); Text("Home", color = White) }
            Text("GLOW LAUNCHER", color = White.copy(.65f), fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterVertically))
        }
    }
}

@Composable
private fun SettingsScreen(
    iconScale: Float, onIconScale: (Float) -> Unit, columns: Int, onColumns: (Int) -> Unit,
    showLabels: Boolean, onShowLabels: (Boolean) -> Unit, onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = White) }
            Text("Launcher Settings", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(22.dp))
        SettingCard("Icon size", "${(iconScale * 100).toInt()}%") {
            Slider(value = iconScale, onValueChange = onIconScale, valueRange = .75f..1.25f)
        }
        SettingCard("Home screen columns", "$columns columns") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(3, 4, 5).forEach { n ->
                    FilterChip(selected = columns == n, onClick = { onColumns(n) }, label = { Text("$n") })
                }
            }
        }
        SettingCard("App names", if (showLabels) "Visible" else "Hidden") {
            Switch(checked = showLabels, onCheckedChange = onShowLabels)
        }
        SettingCard("Wallpaper", "Use your Android wallpaper") {
            Text("The launcher keeps the system wallpaper available.", color = White.copy(.8f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun SettingCard(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(bottom = 13.dp).clip(RoundedCornerShape(20.dp))
            .background(Glass).padding(16.dp)
    ) {
        Text(title, color = White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Text(subtitle, color = White.copy(.72f), fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun AppTile(app: LauncherApp, scale: Float, labels: Boolean, onLaunch: (LauncherApp) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().clickable { onLaunch(app) }
    ) {
        AppIcon(app, (58 * scale).toInt().coerceIn(38, 76))
        if (labels) {
            Spacer(Modifier.height(5.dp))
            Text(app.title, color = White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun AppIcon(app: LauncherApp, size: Int, onClick: (() -> Unit)? = null) {
    val bitmap = remember(app.packageName, size) {
        val drawable = app.icon
        val bmp = Bitmap.createBitmap(size * 3, size * 3, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, bmp.width, bmp.height)
        drawable.draw(canvas)
        bmp.asImageBitmap()
    }
    Image(
        bitmap = bitmap, contentDescription = app.title,
        modifier = Modifier.size(size.dp).clip(RoundedCornerShape(17.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    )
}

private fun launchApp(context: Context, packageName: String) {
    context.packageManager.getLaunchIntentForPackage(packageName)?.let { context.startActivity(it) }
}
