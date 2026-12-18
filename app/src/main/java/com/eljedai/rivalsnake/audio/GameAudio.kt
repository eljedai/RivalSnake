package com.eljedai.rivalsnake.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.eljedai.rivalsnake.R
import kotlin.random.Random

class GameAudio(private val context: Context) {
    private val attrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private val soundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(attrs)
        .build()

    private val loadedSamples = HashMap<Int, Int>()
    private val loaded = HashSet<Int>()
    private val requested = intArrayOf(
        R.raw.sfx_eat, R.raw.sfx_golden, R.raw.sfx_bot_eat, R.raw.sfx_golden_spawn,
        R.raw.sfx_round_win, R.raw.sfx_round_lose, R.raw.sfx_collide,
        R.raw.sfx_click, R.raw.sfx_tick, R.raw.sfx_go,
    )

    private val trackIds = intArrayOf(
        R.raw.music_chill_1,
        R.raw.music_chill_2,
        R.raw.music_chill_3,
        R.raw.music_chill_4,
    )
    private var playlistOrder: MutableList<Int> = ArrayList()
    private var playlistPos = 0
    private var lastTrack = -1
    private val handler = Handler(Looper.getMainLooper())
    private var current: MediaPlayer? = null
    private var outgoing: MediaPlayer? = null
    private var crossfadeRunnable: Runnable? = null
    private var fadeRunnable: Runnable? = null

    private var soundEnabled = true
    private var musicEnabled = true
    private var foreground = true
    private var ducked = false

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    private var hapticsEnabled = true

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSamples.entries.firstOrNull { it.value == sampleId }?.let { loaded.add(it.key) }
            }
        }
        requested.forEach { resId ->
            val sampleId = soundPool.load(context, resId, 1)
            loadedSamples[resId] = sampleId
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
    }

    fun setHapticsEnabled(enabled: Boolean) {
        hapticsEnabled = enabled
    }

    fun setMusicEnabled(enabled: Boolean) {
        musicEnabled = enabled
        if (!enabled) {
            releaseMusic()
        } else {
            startMusic()
        }
    }

    fun applySettings(sound: Boolean, music: Boolean, haptics: Boolean) {
        soundEnabled = sound
        hapticsEnabled = haptics
        if (musicEnabled != music) {
            musicEnabled = music
            if (!music) releaseMusic() else startMusic()
        }
    }

    fun startMusic() {
        if (!musicEnabled || !foreground) return
        val active = current
        if (active == null) {
            startNextTrack(immediate = true)
            return
        }
        try {
            active.start()
        } catch (_: Exception) {
        }
        scheduleCrossfade(active)
    }

    fun onAppBackground() {
        foreground = false
        cancelCrossfade()
        cancelFade()
        try {
            current?.pause()
        } catch (_: Exception) {
        }
        try {
            outgoing?.pause()
        } catch (_: Exception) {
        }
    }

    fun onAppForeground() {
        foreground = true
        if (!musicEnabled) return
        val active = current
        if (active == null) {
            startNextTrack(immediate = true)
            return
        }
        settleFade()
        try {
            active.start()
        } catch (_: Exception) {
        }
        scheduleCrossfade(active)
    }

    fun setDucked(duck: Boolean) {
        if (ducked == duck) return
        ducked = duck
        if (fadeRunnable == null) {
            val volume = baseVolume()
            try {
                current?.setVolume(volume, volume)
            } catch (_: Exception) {
            }
            try {
                outgoing?.setVolume(volume, volume)
            } catch (_: Exception) {
            }
        }
    }

    private fun baseVolume(): Float = if (ducked) 0.16f else 0.55f

    private fun refillPlaylist() {
        val indices = (trackIds.indices).shuffled(Random.Default).toMutableList()
        if (indices.size > 1 && indices.first() == lastTrack) {
            val swapWith = indices.indexOfFirst { it != lastTrack }
            if (swapWith > 0) {
                val tmp = indices[0]
                indices[0] = indices[swapWith]
                indices[swapWith] = tmp
            }
        }
        playlistOrder = indices
        playlistPos = 0
    }

    private fun takeNextTrack(): Int {
        if (playlistPos >= playlistOrder.size) refillPlaylist()
        val idx = playlistOrder[playlistPos]
        playlistPos++
        lastTrack = idx
        return idx
    }

    private fun createPlayer(index: Int): MediaPlayer? = try {
        MediaPlayer.create(context, trackIds[index])
    } catch (_: Exception) {
        null
    }

    private fun startNextTrack(immediate: Boolean) {
        val index = if (playlistOrder.isEmpty() || playlistPos >= playlistOrder.size) {
            refillPlaylist()
            takeNextTrack()
        } else takeNextTrack()
        val player = createPlayer(index) ?: return
        val volume = if (immediate) baseVolume() else 0f
        player.setVolume(volume, volume)
        player.start()
        current = player
        scheduleCrossfade(player)
    }

    private fun scheduleCrossfade(player: MediaPlayer) {
        cancelCrossfade()
        if (!foreground || !musicEnabled) return
        val duration = try {
            player.duration
        } catch (_: Exception) {
            0
        }
        val position = try {
            player.currentPosition
        } catch (_: Exception) {
            0
        }
        if (duration <= 0) {
            player.setOnCompletionListener {
                if (foreground && musicEnabled && current === player) beginOrAdvance(player)
            }
            return
        }
        val remaining = duration - position
        val delay = (remaining - CROSSFADE_MS - 120L).coerceAtLeast(350L)
        val runnable = Runnable {
            if (foreground && musicEnabled && current === player) beginCrossfade(player)
        }
        crossfadeRunnable = runnable
        handler.postDelayed(runnable, delay)
    }

    private fun cancelCrossfade() {
        crossfadeRunnable?.let { handler.removeCallbacks(it) }
        crossfadeRunnable = null
    }

    private fun cancelFade() {
        fadeRunnable?.let { handler.removeCallbacks(it) }
        fadeRunnable = null
    }

    private fun beginOrAdvance(from: MediaPlayer) {
        from.setOnCompletionListener(null)
        val index = takeNextTrack()
        val next = createPlayer(index)
        if (next == null) {
            try {
                from.release()
            } catch (_: Exception) {
            }
            if (current === from) current = null
            startNextTrack(immediate = true)
            return
        }
        releasePlayer(from)
        current = next
        val volume = baseVolume()
        next.setVolume(volume, volume)
        next.start()
        scheduleCrossfade(next)
    }

    private fun beginCrossfade(from: MediaPlayer) {
        cancelCrossfade()
        if (!foreground || !musicEnabled) return
        val index = takeNextTrack()
        val next = createPlayer(index)
        if (next == null) {
            try {
                from.setOnCompletionListener {
                    if (foreground && musicEnabled && current === from) beginOrAdvance(from)
                }
            } catch (_: Exception) {
            }
            return
        }
        try {
            from.setOnCompletionListener(null)
        } catch (_: Exception) {
        }
        next.setVolume(0f, 0f)
        next.start()
        outgoing = from
        current = next
        val steps = 18
        val stepMs = CROSSFADE_MS.toLong() / steps
        var step = 0
        val runnable = object : Runnable {
            override fun run() {
                if (!foreground || !musicEnabled || current !== next) return
                step++
                val progress = (step.toFloat() / steps).coerceIn(0f, 1f)
                val base = baseVolume()
                try {
                    next.setVolume(base * progress, base * progress)
                    from.setVolume(base * (1f - progress), base * (1f - progress))
                } catch (_: Exception) {
                }
                if (step >= steps) {
                    fadeRunnable = null
                    if (outgoing === from) outgoing = null
                    releasePlayer(from)
                    scheduleCrossfade(next)
                } else {
                    handler.postDelayed(this, stepMs)
                }
            }
        }
        fadeRunnable = runnable
        handler.postDelayed(runnable, stepMs)
    }

    private fun settleFade() {
        val old = outgoing ?: return
        cancelFade()
        val base = baseVolume()
        try {
            current?.setVolume(base, base)
        } catch (_: Exception) {
        }
        outgoing = null
        releasePlayer(old)
    }

    private fun releasePlayer(player: MediaPlayer) {
        try {
            player.stop()
        } catch (_: Exception) {
        }
        try {
            player.release()
        } catch (_: Exception) {
        }
    }

    private fun releaseMusic() {
        cancelCrossfade()
        cancelFade()
        current?.let { releasePlayer(it) }
        outgoing?.let { releasePlayer(it) }
        current = null
        outgoing = null
    }

    private fun playSound(resId: Int, volume: Float = 1f, rate: Float = 1f) {
        if (!soundEnabled) return
        if (resId !in loaded) return
        val sample = loadedSamples[resId] ?: return
        try {
            soundPool.play(sample, volume, volume, 1, 0, rate)
        } catch (_: Exception) {
        }
    }

    fun playClick() = playSound(R.raw.sfx_click, 0.55f)

    fun playEat(golden: Boolean, byPlayer: Boolean) {
        if (golden) playSound(R.raw.sfx_golden, 0.95f)
        else if (byPlayer) playSound(R.raw.sfx_eat, 0.9f)
        else playSound(R.raw.sfx_bot_eat, 0.42f)
    }

    fun playGoldenSpawn() = playSound(R.raw.sfx_golden_spawn, 0.7f)
    fun playCollide() = playSound(R.raw.sfx_collide, 1f)
    fun playRoundWin() = playSound(R.raw.sfx_round_win, 0.85f)
    fun playRoundLose() = playSound(R.raw.sfx_round_lose, 0.78f)
    fun playTick() = playSound(R.raw.sfx_tick, 0.7f)
    fun playGo() = playSound(R.raw.sfx_go, 0.8f)

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!hapticsEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }

    private fun vibratePattern(timings: LongArray, amplitudes: IntArray) {
        if (!hapticsEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        if (!v.hasAmplitudeControl()) {
            vibrate(timings.sum().coerceAtMost(250), 160)
            return
        }
        try {
            v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        } catch (_: Exception) {
        }
    }

    fun hapticEat(golden: Boolean) {
        if (golden) vibratePattern(longArrayOf(0, 18, 35, 24), intArrayOf(0, 120, 0, 180))
        else vibrate(11, 70)
    }

    fun hapticCollide() = vibrate(55, 220)

    fun hapticWin() = vibratePattern(
        longArrayOf(0, 35, 55, 35, 55, 110),
        intArrayOf(0, 170, 0, 190, 0, 255),
    )

    fun hapticLose() = vibratePattern(longArrayOf(0, 70, 45, 150), intArrayOf(0, 220, 0, 160))
    fun hapticTick() = vibrate(14, 80)

    fun release() {
        releaseMusic()
        handler.removeCallbacksAndMessages(null)
        try {
            soundPool.release()
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val CROSSFADE_MS = 1800
    }
}
