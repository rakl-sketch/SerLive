package id.serlive.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation

@Composable
fun LiveScreen(prefs: SharedPreferences, back: () -> Unit) {
    val context = LocalContext.current
    var server by rememberSaveable { mutableStateOf(prefs.getString("rtmp", "").orEmpty()) }
    var key by remember { mutableStateOf("") }

    val capture = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val data = it.data
        if (it.resultCode == Activity.RESULT_OK && data != null) {
            context.startForegroundService(
                Intent(context, LiveService::class.java)
                    .putExtra("code", it.resultCode)
                    .putExtra("data", data)
                    .putExtra("url", server.trim().trimEnd('/') + "/" + key.trim())
                    .putExtra("hd", prefs.getString("quality", "720p 30 FPS").orEmpty().startsWith("720"))
            )
        } else LiveService.status = "Izin rekam layar ditolak."
    }
    fun askCapture() = capture.launch(
        context.getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent()
    )
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            askCapture()
        } else LiveService.status = "Izin audio ditolak."
    }

    Page("Live", back) {
        Text("Seluruh layar HP disiarkan, termasuk tombol dan notifikasi. Nyalakan Jangan Ganggu.")
        OutlinedTextField(server, { server = it }, Modifier.fillMaxWidth(),
            label = { Text("Server URL (rtmp://...)") }, singleLine = true)
        OutlinedTextField(key, { key = it }, Modifier.fillMaxWidth(),
            label = { Text("Stream key (tidak disimpan)") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation())
        Button(onClick = {
            val url = server.trim()
            if (!(url.startsWith("rtmp://") || url.startsWith("rtmps://")) || key.isBlank()) {
                LiveService.status = "Isi Server URL dan stream key."
            } else {
                prefs.edit().putString("rtmp", url).apply()
                val wanted = mutableListOf(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= 33) wanted.add(Manifest.permission.POST_NOTIFICATIONS)
                permissions.launch(wanted.toTypedArray())
            }
        }, enabled = !LiveService.running, modifier = Modifier.fillMaxWidth()) { Text("Mulai siaran") }
        if (LiveService.running) Button(onClick = {
            context.startService(Intent(context, LiveService::class.java).setAction("stop"))
        }, modifier = Modifier.fillMaxWidth()) { Text("Akhiri siaran") }
        Text(LiveService.status, color = Muted)
    }
}
