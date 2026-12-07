package com.imaboli.vibemusic

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.core.content.ContextCompat
import kotlin.math.abs

object AudioMeter {
    @Volatile var level: Float = 0.08f
        private set
    @Volatile var bars: FloatArray = FloatArray(42) { 0.08f }
        private set
    @Volatile private var sessionId: Int = 0
    private var visualizer: Visualizer? = null

    @Synchronized fun bind(context: Context, id: Int) {
        sessionId = id
        start(context)
    }

    @Synchronized fun start(context: Context) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED || sessionId <= 0) return
        runCatching {
            visualizer?.release()
            val v = Visualizer(sessionId)
            v.captureSize = Visualizer.getCaptureSizeRange()[1]
            v.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(v: Visualizer, data: ByteArray, rate: Int) {
                    val count = 42
                    val next = FloatArray(count)
                    for (i in 0 until count) {
                        val from = i * data.size / count
                        val to = ((i + 1) * data.size / count).coerceAtLeast(from + 1)
                        var sum = 0f
                        for (j in from until to.coerceAtMost(data.size)) sum += abs(data[j].toInt()) / 128f
                        next[i] = (sum / (to - from).coerceAtLeast(1)).coerceIn(0.06f, 1f)
                    }
                    bars = next
                    level = (next.average().toFloat()).coerceIn(0.06f, 1f)
                }
                override fun onFftDataCapture(v: Visualizer, data: ByteArray, rate: Int) = Unit
            }, Visualizer.getMaxCaptureRate() / 2, true, false)
            v.enabled = true
            visualizer = v
        }
    }

    @Synchronized fun stop() {
        runCatching { visualizer?.enabled = false }
        runCatching { visualizer?.release() }
        visualizer = null
        level = 0.08f
        bars = FloatArray(42) { 0.08f }
    }
}
