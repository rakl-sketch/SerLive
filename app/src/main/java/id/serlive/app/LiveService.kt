package id.serlive.app

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.sources.audio.InternalAudioSource
import com.pedro.encoder.input.sources.audio.MicrophoneSource
import com.pedro.encoder.input.sources.video.NoVideoSource
import com.pedro.encoder.input.sources.video.ScreenSource
import com.pedro.library.generic.GenericStream

class LiveService : Service(), ConnectChecker {
    companion object {
        var status by mutableStateOf("Siaran mati.")
        var running by mutableStateOf(false)
    }

    private var stream: GenericStream? = null
    private var projection: MediaProjection? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == "stop") {
            status = "Siaran dihentikan."
            stopSelf()
            return START_NOT_STICKY
        }
        if (stream != null) return START_NOT_STICKY
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("live", "Siaran", NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(
            this, 0, Intent(this, LiveService::class.java).setAction("stop"),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, "live")
            .setSmallIcon(R.drawable.ic_serlive)
            .setContentTitle("SerLive menyiarkan layar")
            .setContentText("Ketuk untuk menghentikan")
            .setContentIntent(stop)
            .setOngoing(true)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            } else startForeground(1, notification)

            @Suppress("DEPRECATION")
            val data = intent.getParcelableExtra<Intent>("data")!!
            val media = getSystemService(MediaProjectionManager::class.java)
                .getMediaProjection(intent.getIntExtra("code", 0), data)!!
            projection = media
            media.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    status = "Izin rekam layar dicabut."
                    stopSelf()
                }
            }, Handler(Looper.getMainLooper()))

            val hd = intent.getBooleanExtra("hd", true)
            val live = GenericStream(baseContext, this, NoVideoSource(), MicrophoneSource())
            stream = live
            live.getGlInterface().setForceRender(true, 30)
            check(live.prepareVideo(if (hd) 1280 else 848, if (hd) 720 else 480,
                if (hd) 2_500_000 else 1_200_000, rotation = 0)) { "encoder video menolak" }
            check(live.prepareAudio(44100, true, 128_000)) { "encoder audio menolak" }
            live.changeVideoSource(ScreenSource(applicationContext, media))
            if (Build.VERSION.SDK_INT >= 29) live.changeAudioSource(InternalAudioSource(media))
            running = true
            status = "Menghubungkan..."
            live.startStream(intent.getStringExtra("url")!!)
        } catch (e: Exception) {
            status = "Gagal memulai: ${e.javaClass.simpleName}: ${e.message}"
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stream?.let {
            if (it.isStreaming) it.stopStream()
            it.release()
        }
        stream = null
        projection?.stop()
        projection = null
        running = false
        super.onDestroy()
    }

    override fun onConnectionStarted(url: String) {}
    override fun onConnectionSuccess() { status = "Terhubung. Cek dashboard platform untuk memastikan live." }
    override fun onConnectionFailed(reason: String) {
        status = "Koneksi gagal: $reason"
        stopSelf()
    }
    override fun onNewBitrate(bitrate: Long) { status = "Mengirim ${bitrate / 1000} kbps" }
    override fun onDisconnect() {}
    override fun onAuthError() {
        status = "Server menolak autentikasi."
        stopSelf()
    }
    override fun onAuthSuccess() {}
}
