package id.serlive.app

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.media.*
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

object Recorder {
    var busy by mutableStateOf(false)
        private set
    var status by mutableStateOf("")
        private set

    fun start(context: Context, hd: Boolean) {
        if (busy) return
        busy = true
        status = "Merekam 10 detik. Biarkan aplikasi tetap terbuka."
        val app = context.applicationContext
        thread {
            status = try {
                val result = record(app, if (hd) 1280 else 848, if (hd) 720 else 480)
                val prefs = app.getSharedPreferences("serlive", Context.MODE_PRIVATE)
                val old = prefs.getString("history", "").orEmpty()
                prefs.edit().putString("history", "$result\n$old").apply()
                "Selesai. $result"
            } catch (e: Exception) {
                "Gagal merekam: ${e.javaClass.simpleName}: ${e.message}"
            }
            busy = false
        }
    }

    private fun record(context: Context, width: Int, height: Int): String {
        val name = "SerLive_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".mp4"
        val folder = if (Build.VERSION.SDK_INT >= 29) context.cacheDir
            else context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)!!
        val file = File(folder, name)
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, width * height * 4)
            setInteger(MediaFormat.KEY_FRAME_RATE, 30)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var muxer: MediaMuxer? = null
        var track = -1
        val info = MediaCodec.BufferInfo()

        fun drain(end: Boolean) {
            var waits = 0
            while (true) {
                val index = codec.dequeueOutputBuffer(info, 10_000)
                if (index == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!end) return
                    check(++waits < 500) { "encoder tidak merespons" }
                } else if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    track = muxer!!.addTrack(codec.outputFormat)
                    muxer!!.start()
                } else if (index >= 0) {
                    val config = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                    if (!config && info.size > 0 && track >= 0) {
                        muxer!!.writeSampleData(track, codec.getOutputBuffer(index)!!, info)
                    }
                    codec.releaseOutputBuffer(index, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                }
            }
        }

        val frames = 300
        var seconds = 0.0
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = codec.createInputSurface()
            muxer = MediaMuxer(file.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            codec.start()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val begin = SystemClock.elapsedRealtime()
            for (frame in 0 until frames) {
                val canvas = surface.lockHardwareCanvas()
                canvas.drawColor(Color.rgb(13, 10, 36))
                paint.color = Color.rgb(139, 44, 245)
                canvas.drawCircle((frame * 8 % width).toFloat(), height / 2f, height / 8f, paint)
                paint.color = Color.WHITE
                paint.textSize = height / 14f
                canvas.drawText("SerLive uji rekam, frame ${frame + 1}", 40f, height / 8f, paint)
                surface.unlockCanvasAndPost(canvas)
                drain(false)
                val wait = begin + (frame + 1) * 1000L / 30 - SystemClock.elapsedRealtime()
                if (wait > 0) Thread.sleep(wait)
            }
            seconds = (SystemClock.elapsedRealtime() - begin) / 1000.0
            codec.signalEndOfInputStream()
            drain(true)
            muxer!!.stop()
            surface.release()
        } finally {
            codec.release()
            muxer?.release()
        }

        var place = file.path
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/SerLive")
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("tidak bisa membuat file di galeri")
            resolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out) } }
            file.delete()
            place = "Movies/SerLive/$name"
        }
        return "${height}p, $frames frame dalam %.1f detik, $place".format(seconds)
    }
}
