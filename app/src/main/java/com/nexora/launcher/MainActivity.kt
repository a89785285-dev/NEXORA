package com.nexora.launcher

import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Background = Color(0xFF070B12)
private val Panel = Color(0xFF101927)
private val Accent = Color(0xFF35D7FF)
private val MainText = Color(0xFFEAF7FF)
private val MutedText = Color(0xFF8CA5B8)

private const val PREFS_NAME = "nexora_launcher"
private const val KEY_HIDDEN = "hidden_packages"
private const val KEY_FAVORITES = "favorite_packages"
private const val HOME_PAGE_SIZE = 12

data class LauncherApp(
    val packageName: String,
    val label: String,
    val icon: Drawable,
    val isSystem: Boolean
)

class MainActivity : ComponentActivity() {

    private val prefs: SharedPreferences by lazy {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 11, 18)
        window.navigationBarColor = android.graphics.Color.rgb(7, 11, 18)

        setContent {
            MaterialTheme {
                NexoraApp(
                    loadApps = { loadApps() },
                    openApp = { launchInstalledApp(it) },
                    hiddenPackages = prefs.getStringSet(KEY_HIDDEN, emptySet())?.toSet() ?: emptySet(),
                    favoritePackages = prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet(),
                    saveHidden = { values -> prefs.edit().putStringSet(KEY_HIDDEN, values.toSet()).apply() },
                    saveFavorites = { values -> prefs.edit().putStringSet(KEY_FAVORITES, values.toSet()).apply() }
                )
            }
        }
    }

    private fun loadApps(): List<LauncherApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { item ->
                val info = item.activityInfo.applicationInfo
                val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                    (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                if (info.packageName == packageName) null else LauncherApp(
                    packageName = info.packageName,
                    label = item.loadLabel(packageManager).toString(),
                    icon = item.loadIcon(packageManager),
                    isSystem = isSystem
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    private fun launchInstalledApp(packageName: String) {
        packageManager.getLaunchIntentForPackage(packageName)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(it)
        }
    }
}

@Composable
private fun NexoraApp(
    loadApps: () -> List<LauncherApp>,
    openApp: (String) -> Unit,
    hiddenPackages: Set<String>,
    favoritePackages: Set<String>,
    saveHidden: (Set<String>) -> Unit,
    saveFavorites: (Set<String>) -> Unit
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf(emptyList<LauncherApp>()) }
    var screen by remember { mutableStateOf("home") }
    var page by remember { mutableStateOf(0) }
    var search by remember { mutableStateOf("") }
    var currentTime by remember { mutableStateOf(nowTime()) }
    var currentDate by remember { mutableStateOf(nowDate()) }

    LaunchedEffect(Unit) {
        apps = loadApps()
        while (true) {
            currentTime = nowTime()
            currentDate = nowDate()
            delay(1000)
        }
    }

    val visibleApps = apps.filterNot { hiddenPackages.contains(it.packageName) }
    val systemApps = visibleApps.filter { it.isSystem }
    val downloadedApps = visibleApps.filterNot { it.isSystem }
    val favorites = apps.filter { favoritePackages.contains(it.packageName) && !hiddenPackages.contains(it.packageName) }
    val filteredApps = visibleApps.filter {
        it.label.contains(search, ignoreCase = true) ||
            it.packageName.contains(search, ignoreCase = true)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Background) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp)) {
            Header(
                onHome = { screen = "home"; search = "" },
                onDrawer = { screen = "drawer"; search = "" },
                onSettings = { screen = "settings"; search = "" }
            )

            when (screen) {
                "drawer" -> {
                    Spacer(Modifier.size(22.dp))
                    Text("جميع التطبيقات", color = MainText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.size(14.dp))
                    SearchBox(value = search, onValueChange = { search = it })
                    Spacer(Modifier.size(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("التطبيقات المتاحة", color = MutedText, fontSize = 12.sp)
                        Text("${filteredApps.size} تطبيق", color = Accent, fontSize = 12.sp)
                    }
                    Spacer(Modifier.size(12.dp))
                    if (filteredApps.isEmpty()) {
                        EmptyMessage(if (apps.isEmpty()) "لم يتم العثور على تطبيقات قابلة للتشغيل." else "لا توجد نتائج مطابقة.")
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                AppTile(app, onClick = { openApp(app.packageName) }, onLongClick = {
                                    val next = favoritePackages.toMutableSet()
                                    if (!next.add(app.packageName)) next.remove(app.packageName)
                                    saveFavorites(next)
                                })
                            }
                        }
                    }
                    Text("اضغط مطولاً على تطبيق لإضافته إلى المفضلة أو إزالته منها.", color = MutedText, fontSize = 10.sp)
                }

                "settings" -> {
                    Spacer(Modifier.size(22.dp))
                    Text("إعدادات التطبيقات", color = MainText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("إخفاء التطبيقات من قائمة NEXORA فقط؛ لن يتم حذفها أو تعطيلها.", color = MutedText, fontSize = 12.sp)
                    Spacer(Modifier.size(14.dp))
                    SearchBox(value = search, onValueChange = { search = it })
                    Spacer(Modifier.size(10.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(1),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(apps.filter {
                            it.label.contains(search, true) || it.packageName.contains(search, true)
                        }, key = { it.packageName }) { app ->
                            val isHidden = hiddenPackages.contains(app.packageName)
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .background(Panel, RoundedCornerShape(14.dp))
                                    .clickable {
                                        val next = hiddenPackages.toMutableSet()
                                        if (isHidden) next.remove(app.packageName) else next.add(app.packageName)
                                        saveHidden(next)
                                    }.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIcon(app, 38)
                                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                    Text(app.label, color = MainText, fontSize = 13.sp)
                                    Text(if (app.isSystem) "تطبيق نظام" else "تطبيق تم تنزيله", color = MutedText, fontSize = 10.sp)
                                }
                                Text(if (isHidden) "مخفي — إظهار" else "ظاهر — إخفاء",
                                    color = if (isHidden) Accent else MutedText, fontSize = 11.sp)
                            }
                        }
                    }
                }

                else -> {
                    Box(
                        Modifier.fillMaxWidth()
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF17364D), Color(0xFF0C1929), Color(0xFF101D2C))),
                                RoundedCornerShape(26.dp)
                            )
                            .border(1.dp, Color(0xFF24465D), RoundedCornerShape(26.dp))
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(7.dp).background(Accent, CircleShape))
                                Spacer(Modifier.size(8.dp))
                                Text("NEXORA  /  SYSTEM READY", color = Accent, fontSize = 9.sp, letterSpacing = 1.3.sp)
                            }
                            Spacer(Modifier.size(10.dp))
                            Text(currentTime, color = MainText, fontSize = 58.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
                            Text(currentDate, color = MutedText, fontSize = 13.sp)
                            Spacer(Modifier.size(14.dp))
                            Text("YOUR SPACE. YOUR CONTROL.", color = MainText, fontSize = 9.sp, letterSpacing = 1.4.sp)
                        }
                    }
                    Spacer(Modifier.size(22.dp))

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("المفضلة", color = MainText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text("صفحة ${page + 1} / 3", color = Accent, fontSize = 11.sp)
                    }
                    Spacer(Modifier.size(12.dp))

                    val pageApps = if (page == 0 && favorites.isEmpty()) {
                        systemApps.take(HOME_PAGE_SIZE)
                    } else {
                        favorites.drop(page * HOME_PAGE_SIZE).take(HOME_PAGE_SIZE)
                    }

                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth()
                            .pointerInput(page) {
                                var totalDrag = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { totalDrag = 0f },
                                    onDragEnd = {
                                        if (totalDrag < -70) page = (page + 1).coerceAtMost(2)
                                        if (totalDrag > 70) page = (page - 1).coerceAtLeast(0)
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        totalDrag += dragAmount
                                    }
                                )
                            }
                    ) {
                        if (pageApps.isEmpty()) {
                            EmptyMessage("لا توجد تطبيقات مفضلة في هذه الصفحة. افتح قائمة التطبيقات واضغط مطولاً على تطبيق لإضافته.")
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                items(pageApps, key = { it.packageName }) { app ->
                                    AppTile(app, onClick = { openApp(app.packageName) }, onLongClick = {
                                        val next = favoritePackages.toMutableSet()
                                        if (!next.add(app.packageName)) next.remove(app.packageName)
                                        saveFavorites(next)
                                    })
                                }
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        repeat(3) { index ->
                            Box(
                                Modifier.padding(horizontal = 4.dp).size(if (page == index) 18.dp else 7.dp, 7.dp)
                                    .background(if (page == index) Accent else MutedText, RoundedCornerShape(8.dp))
                            )
                        }
                    }
                    Spacer(Modifier.size(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        BottomAction("التطبيقات", "▦") { screen = "drawer"; search = "" }
                        BottomAction("الإعدادات", "⚙") { screen = "settings"; search = "" }
                        BottomAction("البيئة الافتراضية", "▣") {
                            context.startActivity(Intent(context, VirtualAppsActivity::class.java))
                        }
                    }
                    Text(
                        text = "${systemApps.size} تطبيق نظام • ${downloadedApps.size} تطبيق إضافي",
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        color = MutedText, fontSize = 10.sp, textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(onHome: () -> Unit, onDrawer: () -> Unit, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.clickable(onClick = onHome)) {
            Text("NEXORA", color = MainText, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.5.sp)
            Text("YOUR SPACE. YOUR CONTROL.", color = Accent, fontSize = 8.sp, letterSpacing = 1.5.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("▦", color = Accent, fontSize = 23.sp, modifier = Modifier.clickable(onClick = onDrawer))
            Text("⚙", color = Accent, fontSize = 21.sp, modifier = Modifier.clickable(onClick = onSettings))
        }
    }
}

@Composable
private fun SearchBox(value: String, onValueChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("⌕", color = Accent, fontSize = 20.sp)
        Spacer(Modifier.size(8.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = MainText, fontSize = 14.sp),
            decorationBox = { inner ->
                if (value.isEmpty()) Text("ابحث عن تطبيق...", color = MutedText, fontSize = 14.sp)
                inner()
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(app: LauncherApp, onClick: () -> Unit, onLongClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 10.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(52.dp).background(Color(0xFF1B3044), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
            AppIcon(app, 42)
        }
        Spacer(Modifier.size(7.dp))
        Text(app.label, color = MainText, fontSize = 10.sp, maxLines = 2, textAlign = TextAlign.Center)
    }
}

@Composable
private fun AppIcon(app: LauncherApp, size: Int) {
    Image(
        bitmap = remember(app.packageName) { app.icon.toBitmap(width = 144, height = 144).asImageBitmap() },
        contentDescription = app.label,
        modifier = Modifier.size(size.dp)
    )
}

@Composable
private fun BottomAction(label: String, symbol: String, onClick: () -> Unit) {
    Column(
        Modifier.background(Panel, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(symbol, color = Accent, fontSize = 22.sp)
        Text(label, color = MainText, fontSize = 11.sp)
    }
}

@Composable
private fun EmptyMessage(message: String) {
    Box(Modifier.fillMaxWidth().padding(22.dp), contentAlignment = Alignment.Center) {
        Text(message, color = MutedText, textAlign = TextAlign.Center, fontSize = 13.sp)
    }
}

private fun nowTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
private fun nowDate(): String = SimpleDateFormat("EEEE، d MMMM", Locale.getDefault()).format(Date())
