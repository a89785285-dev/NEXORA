package com.nexora.launcher

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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

data class LauncherApp(
    val packageName: String,
    val label: String,
    val icon: Drawable
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 11, 18)
        window.navigationBarColor = android.graphics.Color.rgb(7, 11, 18)

        setContent {
            MaterialTheme {
                NexoraHome(
                    loadSystemApps = { loadSystemApps() },
                    openApp = { packageName -> launchInstalledApp(packageName) }
                )
            }
        }
    }

    private fun loadSystemApps(): List<LauncherApp> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        return packageManager.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { resolveInfo ->
                val info = resolveInfo.activityInfo.applicationInfo
                val isSystemApp =
                    (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                    (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

                if (!isSystemApp || info.packageName == packageName) {
                    null
                } else {
                    LauncherApp(
                        packageName = info.packageName,
                        label = resolveInfo.loadLabel(packageManager).toString(),
                        icon = resolveInfo.loadIcon(packageManager)
                    )
                }
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    private fun launchInstalledApp(packageName: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launchIntent)
        }
    }
}

@Composable
private fun NexoraHome(
    loadSystemApps: () -> List<LauncherApp>,
    openApp: (String) -> Unit
) {
    var apps by remember { mutableStateOf(emptyList<LauncherApp>()) }
    var currentTime by remember { mutableStateOf(nowTime()) }
    var currentDate by remember { mutableStateOf(nowDate()) }

    LaunchedEffect(Unit) {
        apps = loadSystemApps()
        while (true) {
            currentTime = nowTime()
            currentDate = nowDate()
            delay(1000)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "NEXORA",
                        color = MainText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    )
                    Text(
                        text = "ANDROID HOME",
                        color = Accent,
                        fontSize = 9.sp,
                        letterSpacing = 2.sp
                    )
                }
                Text(
                    text = "SYSTEM",
                    color = Accent,
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp
                )
            }

            Spacer(modifier = Modifier.size(42.dp))

            Text(
                text = currentTime,
                color = MainText,
                fontSize = 58.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-2).sp
            )
            Text(
                text = currentDate,
                color = MutedText,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.size(34.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تطبيقات النظام",
                    color = MainText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${apps.size} تطبيق",
                    color = Accent,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.size(14.dp))

            if (apps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لم يتم العثور على تطبيقات نظام قابلة للفتح على هذا الجهاز.",
                        color = MutedText,
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        SystemAppItem(app = app, onClick = { openApp(app.packageName) })
                    }
                }
            }

            Text(
                text = "التطبيقات التي تم تنزيلها مخفية من هذه الشاشة",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 4.dp),
                color = MutedText,
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SystemAppItem(
    app: LauncherApp,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(Panel, RoundedCornerShape(18.dp))
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            bitmap = remember(app.packageName) {
                app.icon.toBitmap(width = 144, height = 144).asImageBitmap()
            },
            contentDescription = app.label,
            modifier = Modifier.size(42.dp)
        )
        Spacer(modifier = Modifier.size(7.dp))
        Text(
            text = app.label,
            color = MainText,
            fontSize = 10.sp,
            maxLines = 2,
            textAlign = TextAlign.Center
        )
    }
}

private fun nowTime(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun nowDate(): String =
    SimpleDateFormat("EEEE، d MMMM", Locale.getDefault()).format(Date())
