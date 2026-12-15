package com.home.dabingkitchenfresh.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import com.home.dabingkitchenfresh.R
import com.home.dabingkitchenfresh.data.AppPrefs

/**
 * 厨房开火动画 48kHz 立体声配音播放器（约 3.92s）。
 *
 * 设计要点：
 * 1. 采用 `AudioAttributes.USAGE_MEDIA` + `CONTENT_TYPE_SONIFICATION`，不主动抢占独占音频焦点，避免打断后台音乐或播客。
 * 2. 联动 [AppPrefs.cookingAnimationSoundEnabled]，支持从任意毫秒偏移续播（中途取消静音时卡点对齐动画）。
 * 3. 播放结束、异常或页面销毁调用 [stop] 时立即释放底层 `MediaPlayer` 解码器，确保零句柄与内存泄漏。
 */
class CookingSoundPlayer @JvmOverloads constructor(
    context: Context,
    private val prefs: AppPrefs? = null
) {
    private val appContext: Context = context.applicationContext
    private val lock = Any()
    private var mediaPlayer: MediaPlayer? = null

    private val audioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    /**
     * 当前是否开启厨房做菜配音（未绑定 AppPrefs 时默认开启）。
     */
    val isSoundEnabled: Boolean
        get() = prefs?.cookingAnimationSoundEnabled ?: true

    /**
     * 播放 3.92s 厨房做饭立体声配音。
     *
     * @param startMs 起始毫秒偏移（默认 0 从头播放；动画中途开启声音时可传入已播放毫秒数精准卡点续播）
     */
    @JvmOverloads
    fun playCookingSfx(startMs: Int = 0) {
        if (!isSoundEnabled) {
            stop()
            return
        }

        synchronized(lock) {
            releasePlayerLocked()

            try {
                val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val sessionId = audioManager?.generateAudioSessionId()
                    ?.takeIf { it > 0 }
                    ?: AudioManager.AUDIO_SESSION_ID_GENERATE

                val player = MediaPlayer.create(
                    appContext,
                    R.raw.cooking_sfx,
                    audioAttributes,
                    sessionId
                ) ?: return

                player.setVolume(0.95f, 0.95f)
                player.setOnCompletionListener { completed ->
                    synchronized(lock) {
                        if (mediaPlayer === completed) {
                            releasePlayerLocked()
                        } else {
                            safeReleaseSingle(completed)
                        }
                    }
                }
                player.setOnErrorListener { errored, _, _ ->
                    synchronized(lock) {
                        if (mediaPlayer === errored) {
                            releasePlayerLocked()
                        } else {
                            safeReleaseSingle(errored)
                        }
                    }
                    true
                }

                val durationMs = player.duration
                if (startMs > 20 && (durationMs <= 0 || startMs < durationMs - 120)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        player.seekTo(startMs.toLong(), MediaPlayer.SEEK_CLOSEST)
                    } else {
                        player.seekTo(startMs)
                    }
                }

                player.start()
                mediaPlayer = player
            } catch (_: Throwable) {
                releasePlayerLocked()
            }
        }
    }

    /**
     * 立即停止厨房配音并释放底层解码器资源。
     */
    fun stop() {
        synchronized(lock) {
            releasePlayerLocked()
        }
    }

    private fun releasePlayerLocked() {
        val current = mediaPlayer ?: return
        mediaPlayer = null
        safeReleaseSingle(current)
    }

    private fun safeReleaseSingle(player: MediaPlayer) {
        try {
            player.setOnCompletionListener(null)
            player.setOnErrorListener(null)
            if (player.isPlaying) {
                player.stop()
            }
        } catch (_: Throwable) {
            // 忽略非法状态异常，继续执行 release
        }
        try {
            player.release()
        } catch (_: Throwable) {
            // 忽略重复释放异常
        }
    }
}
