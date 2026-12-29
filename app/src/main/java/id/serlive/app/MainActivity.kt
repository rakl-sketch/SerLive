package id.serlive.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Purple = Color(0xFF8B2CF5)
val Night = Color(0xFF0D0A24)
val Panel = Color(0xFF1B1740)
val Muted = Color(0xFFB7B2D6)

private val colors = darkColorScheme(
    primary = Purple, onPrimary = Color.White,
    background = Night, onBackground = Color.White,
    surface = Night, onSurface = Color.White,
    surfaceVariant = Panel, onSurfaceVariant = Muted,
    surfaceContainer = Panel, secondaryContainer = Purple
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = colors) {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding()) { App() }
                }
            }
        }
    }
}

@Composable
fun App() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("serlive", Context.MODE_PRIVATE) }
    var intro by remember { mutableStateOf(!prefs.getBoolean("introDone", false)) }
    var page by rememberSaveable { mutableStateOf("home") }

    if (intro) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("▶", color = Purple, fontSize = 72.sp)
            Text("SerLive", style = MaterialTheme.typography.displaySmall)
            Text("Siapkan siaran server Minecraft kamu dari HP.", color = Muted)
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = {
                    prefs.edit().putBoolean("introDone", true).apply()
                    intro = false
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Mulai sekarang") }
        }
        return
    }

    val tabs = listOf("home" to "Beranda", "history" to "Riwayat", "settings" to "Pengaturan")
    val icons = listOf("🏠", "🕘", "⚙")
    val isTab = tabs.any { it.first == page }
    BackHandler(enabled = page != "home") { page = "home" }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            when (page) {
                "server" -> ServerScreen(prefs) { page = "home" }
                "camera" -> CameraScreen(prefs) { page = "home" }
                "ai" -> AiScreen(prefs) { page = "home" }
                "live" -> LiveScreen(prefs) { page = "home" }
                "record" -> RecordScreen(prefs) { page = "home" }
                "history" -> HistoryScreen(prefs)
                "settings" -> SettingsScreen(prefs)
                else -> HomeScreen(prefs) { page = it }
            }
        }
        if (isTab) NavigationBar {
            tabs.forEachIndexed { i, (key, label) ->
                NavigationBarItem(
                    selected = page == key,
                    onClick = { page = key },
                    icon = { Text(icons[i]) },
                    label = { Text(label) }
                )
            }
        }
    }
}
