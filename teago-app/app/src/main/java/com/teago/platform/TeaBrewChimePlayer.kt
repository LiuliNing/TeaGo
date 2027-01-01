package com.teago.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 泡茶倒计时结束「温润清磬/茶铃」提示音播放器：
 * - 零外部音频文件与权限依赖，纯代码合成双音泛音余韵（880 Hz → 1318.5 Hz 五度清音）；
 * - 持久化记忆泡茶台「响铃/静音」开关，并在系统处于静音或仅震动模式时自动静默；
 * - 音频创建、播放与释放均在后台单线程顺序执行，避免阻塞主线程或连续触发叠音。
 */
class TeaBrewChimePlayer(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _soundEnabled = MutableStateFlow(prefs.getBoolean(KEY_SOUND_ENABLED, true))
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val audioExecutor: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "teago-brew-chime").apply { isDaemon = true }
    }
    private val chimePcm: ShortArray by lazy { synthesizeTeaChimePcm(SAMPLE_RATE) }
    private var activeTrack: AudioTrack? = null

    /** 切换声音提示开关并持久化保存。 */
    fun toggleSoundEnabled(): Boolean {
        val next = !_soundEnabled.value
        setSoundEnabled(next)
        return next
    }

    /** 设置声音提示开关并持久化保存。 */
    fun setSoundEnabled(enabled: Boolean) {
        _soundEnabled.value = enabled
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
    }

    /**
     * 播放一次茶铃提示音（若用户关闭开关或系统处于静音/振动模式则跳过）。
     */
    fun playBrewFinishedChime() {
        if (!_soundEnabled.value) return
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return
        }
        val pcm = chimePcm
        audioExecutor.execute {
            runCatching {
                releaseActiveTrackLocked()
                val byteLen = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(byteLen)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                val written = track.write(pcm, 0, pcm.size)
                if (written <= 0) {
                    track.release()
                    return@runCatching
                }
                activeTrack = track
                track.play()

                val durationMs = (pcm.size * 1000L) / SAMPLE_RATE + 150L
                audioExecutor.schedule(
                    {
                        runCatching {
                            if (activeTrack === track) {
                                releaseActiveTrackLocked()
                            }
                        }
                    },
                    durationMs,
                    TimeUnit.MILLISECONDS,
                )
            }
        }
    }

    private fun releaseActiveTrackLocked() {
        val prev = activeTrack ?: return
        activeTrack = null
        runCatching {
            if (prev.playState == AudioTrack.PLAYSTATE_PLAYING) {
                prev.stop()
            }
        }
        runCatching { prev.release() }
    }

    companion object {
        private const val PREFS_NAME = "teago_brew_prefs"
        private const val KEY_SOUND_ENABLED = "brew_timer_sound_enabled"
        const val SAMPLE_RATE: Int = 44100

        /**
         * 合成双音温润清磬/茶铃 16-bit 单声道 PCM 样本（约 1.05 秒）：
         * - 第一声（0.00s 起）：880 Hz（A5）为主体并叠加柔和二次/三次泛音，6ms 柔起音 + 自然指数衰减；
         * - 第二声（0.24s 起）：1318.5 Hz（E6）五度清音叠加泛音，带来温润悠远的茶室回响；
         * - 末尾 30ms 平滑淡出至零，彻底消除起止爆音与削波。
         */
        internal fun synthesizeTeaChimePcm(sampleRate: Int = SAMPLE_RATE): ShortArray {
            val totalDurationSec = 1.05
            val totalSamples = (sampleRate * totalDurationSec).roundToInt()
            val out = ShortArray(totalSamples)
            val attackSec = 0.006
            val tailFadeSec = 0.030
            val note2StartSec = 0.24

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                var sample = 0.0

                // 第一声：A5 (880 Hz) 清磬
                run {
                    val attack = (t / attackSec).coerceIn(0.0, 1.0)
                    val env = attack * exp(-t / 0.22)
                    val wave = 0.68 * sin(2.0 * PI * 880.0 * t) +
                        0.22 * sin(2.0 * PI * 1760.0 * t) +
                        0.08 * sin(2.0 * PI * 2637.0 * t)
                    sample += 0.48 * env * wave
                }

                // 第二声：E6 (1318.5 Hz) 五度余韵
                if (t >= note2StartSec) {
                    val dt = t - note2StartSec
                    val attack = (dt / attackSec).coerceIn(0.0, 1.0)
                    val env = attack * exp(-dt / 0.28)
                    val wave = 0.72 * sin(2.0 * PI * 1318.5 * dt) +
                        0.20 * sin(2.0 * PI * 2637.0 * dt) +
                        0.06 * sin(2.0 * PI * 3955.5 * dt)
                    sample += 0.46 * env * wave
                }

                // 末尾平滑淡出，防止停止瞬间产生咔哒声
                val remainSec = totalDurationSec - t
                if (remainSec < tailFadeSec) {
                    sample *= (remainSec / tailFadeSec).coerceIn(0.0, 1.0)
                }

                val clamped = sample.coerceIn(-0.85, 0.85)
                out[i] = (clamped * Short.MAX_VALUE).roundToInt().toShort()
            }
            return out
        }
    }
}
