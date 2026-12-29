package id.serlive.app

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun Page(title: String, onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) TextButton(onClick = onBack) { Text("←") }
            Text(title, style = MaterialTheme.typography.headlineSmall)
        }
        content()
    }
}

@Composable
fun Info(title: String, body: String, onClick: (() -> Unit)? = null) {
    val base = Modifier.fillMaxWidth()
    Card(if (onClick != null) base.clickable(onClick = onClick) else base) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, color = Muted)
        }
    }
}

@Composable
fun Toggle(prefs: SharedPreferences, key: String, label: String) {
    var on by remember { mutableStateOf(prefs.getBoolean(key, false)) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(on, { on = it; prefs.edit().putBoolean(key, it).apply() })
    }
}

@Composable
fun Choice(prefs: SharedPreferences, key: String, options: List<String>) {
    var picked by remember { mutableStateOf(prefs.getString(key, options.first())) }
    Column {
        options.forEach { option ->
            val pick = { picked = option; prefs.edit().putString(key, option).apply() }
            Row(
                Modifier.fillMaxWidth().clickable(onClick = pick),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = picked == option, onClick = pick)
                Text(option)
            }
        }
    }
}

@Composable
fun HomeScreen(prefs: SharedPreferences, open: (String) -> Unit) {
    val context = LocalContext.current
    val server = prefs.getString("host", "").orEmpty()
    val device = remember {
        val memory = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memory)
        val gb = 1024.0 * 1024.0 * 1024.0
        "Android ${Build.VERSION.RELEASE}, ${Build.SUPPORTED_ABIS.firstOrNull() ?: "?"}\n" +
            "RAM %.1f GB, ruang kosong %.1f GB".format(
                memory.totalMem / gb, context.filesDir.usableSpace / gb
            )
    }
    Page("SerLive") {
        Button(onClick = { open("live") }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("▶  Mulai Live")
        }
        Text("Siarkan layar ke RTMP. Game dijalankan di Amethyst.", color = Muted)
        Info("Pengaturan server", if (server.isEmpty()) "Belum diisi" else
            listOf(server, prefs.getString("port", "").orEmpty())
                .filter { it.isNotEmpty() }.joinToString(":")) { open("server") }
        Info("Kamera", prefs.getString("camera", "Manual").orEmpty()) { open("camera") }
        Info("AI Host", if (prefs.getBoolean("ai", false)) "Aktif (belum tersambung)" else "Nonaktif") { open("ai") }
        Info("Uji rekam", "Rekam animasi contoh ke MP4") { open("record") }
        Info("Perangkat ini", device)
    }
}

@Composable
fun ServerScreen(prefs: SharedPreferences, back: () -> Unit) {
    var host by rememberSaveable { mutableStateOf(prefs.getString("host", "").orEmpty()) }
    var port by rememberSaveable { mutableStateOf(prefs.getString("port", "").orEmpty()) }
    var version by rememberSaveable { mutableStateOf(prefs.getString("version", "").orEmpty()) }
    var message by remember { mutableStateOf("") }
    Page("Pengaturan server", back) {
        OutlinedTextField(host, { host = it; message = "" }, Modifier.fillMaxWidth(),
            label = { Text("Alamat server") }, singleLine = true)
        OutlinedTextField(port, { port = it; message = "" }, Modifier.fillMaxWidth(),
            label = { Text("Port (boleh kosong)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        OutlinedTextField(version, { version = it; message = "" }, Modifier.fillMaxWidth(),
            label = { Text("Versi Minecraft") }, singleLine = true)
        Toggle(prefs, "autoJoin", "Masuk server otomatis")
        Button(onClick = {
            val number = port.toIntOrNull()
            message = when {
                host.isBlank() || host.any { it.isWhitespace() } -> "Isi alamat server tanpa spasi."
                port.isNotBlank() && (number == null || number !in 1..65535) -> "Port harus angka 1 sampai 65535."
                else -> {
                    prefs.edit().putString("host", host).putString("port", port)
                        .putString("version", version.trim()).apply()
                    "Tersimpan."
                }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Simpan") }
        Text(message, color = Muted)
        ServerTest(host, port)
    }
}

@Composable
fun CameraScreen(prefs: SharedPreferences, back: () -> Unit) {
    var speed by remember { mutableFloatStateOf(prefs.getFloat("speed", 1f)) }
    Page("Kamera & mode", back) {
        Choice(prefs, "camera", listOf("Manual", "Auto Tour", "Follow Player", "Cinematic"))
        Text("Kecepatan gerak: %.1fx".format(speed))
        Slider(speed, { speed = it }, valueRange = 0.5f..2f,
            onValueChangeFinished = { prefs.edit().putFloat("speed", speed).apply() })
        Text("Pilihan disimpan. Kamera bergerak setelah mod SerLive dibuat.", color = Muted)
    }
}

@Composable
fun AiScreen(prefs: SharedPreferences, back: () -> Unit) {
    var prompt by rememberSaveable { mutableStateOf(prefs.getString("prompt", "").orEmpty()) }
    Page("AI Host", back) {
        Toggle(prefs, "ai", "Aktifkan AI Host")
        Text("Gaya jawaban")
        Choice(prefs, "style", listOf("Ramah & santai", "Singkat", "Formal"))
        OutlinedTextField(prompt, {
            prompt = it
            prefs.edit().putString("prompt", it).apply()
        }, Modifier.fillMaxWidth(), label = { Text("Info server yang boleh disebut") }, minLines = 4)
        Text("Belum tersambung ke layanan AI atau komentar live.", color = Muted)
    }
}

@Composable
fun RecordScreen(prefs: SharedPreferences, back: () -> Unit) {
    val context = LocalContext.current
    val quality = prefs.getString("quality", "720p 30 FPS").orEmpty()
    Page("Uji rekam", back) {
        Text("Kualitas: $quality. Tombol dan teks di layar ini tidak ikut terekam.")
        Button(
            onClick = { Recorder.start(context, quality.startsWith("720")) },
            enabled = !Recorder.busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (Recorder.busy) "Merekam..." else "Rekam 10 detik") }
        Text(Recorder.status, color = Muted)
    }
}

@Composable
fun HistoryScreen(prefs: SharedPreferences) {
    val busy = Recorder.busy
    val items = remember(busy) {
        prefs.getString("history", "").orEmpty().lines().filter { it.isNotBlank() }
    }
    Page("Riwayat") {
        if (items.isEmpty()) Info("Belum ada rekaman", "Coba Uji rekam di Beranda.")
        items.forEach { Info("Uji rekam", it) }
    }
}

@Composable
fun SettingsScreen(prefs: SharedPreferences) {
    Page("Pengaturan") {
        Text("Kualitas video")
        Choice(prefs, "quality", listOf("720p 30 FPS", "480p 30 FPS"))
        Info("Tentang", "SerLive 0.3. Bukan produk resmi Mojang atau Microsoft.")
    }
}
