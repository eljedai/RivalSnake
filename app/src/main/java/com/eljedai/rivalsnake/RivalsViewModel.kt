package com.eljedai.rivalsnake

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eljedai.rivalsnake.core.Difficulty
import com.eljedai.rivalsnake.core.EnginePhase
import com.eljedai.rivalsnake.core.GameConfig
import com.eljedai.rivalsnake.core.GameEngine
import com.eljedai.rivalsnake.core.GameEvent
import com.eljedai.rivalsnake.core.RoundCause
import com.eljedai.rivalsnake.core.RoundOutcome
import com.eljedai.rivalsnake.core.RoundReport
import com.eljedai.rivalsnake.core.shortestDelta
import com.eljedai.rivalsnake.core.wrap
import com.eljedai.rivalsnake.data.AppSettings
import com.eljedai.rivalsnake.data.MatchRecordOutcome
import com.eljedai.rivalsnake.data.Records
import com.eljedai.rivalsnake.game.GameFx
import com.eljedai.rivalsnake.update.UpdateManager
import com.eljedai.rivalsnake.update.UpdateUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class AppScreen { HOME, GAME, RECORDS, SETTINGS, HOW_TO }

data class MatchSummary(
    val won: Boolean,
    val difficulty: Difficulty,
    val playerWins: Int,
    val botWins: Int,
    val score: Int,
    val longestSnake: Float,
    val durationSeconds: Float,
    val foods: Int,
    val goldenFoods: Int,
    val outcome: MatchRecordOutcome?,
)

data class GameHudState(
    val active: Boolean = false,
    val phase: EnginePhase = EnginePhase.IDLE,
    val countdownValue: Int = 0,
    val showGo: Boolean = false,
    val roundNumber: Int = 1,
    val playerWins: Int = 0,
    val botWins: Int = 0,
    val playerScore: Int = 0,
    val botScore: Int = 0,
    val playerCm: Int = GameConfig.INITIAL_LENGTH.toInt(),
    val botCm: Int = GameConfig.INITIAL_LENGTH.toInt(),
    val roundSeconds: Int = 0,
    val speedTier: Int = 0,
    val goldenActive: Boolean = false,
    val paused: Boolean = false,
    val roundOverlay: RoundReport? = null,
    val matchSummary: MatchSummary? = null,
    val hasLastReport: Boolean = false,
)

class RivalsViewModel(app: Application) : AndroidViewModel(app) {
    private val rivalsApp: RivalsApplication = app as RivalsApplication
    private val prefs = rivalsApp.preferences
    private val audio = rivalsApp.audio
    val images: RivalImages = rivalsApp.images

    var screen by mutableStateOf(AppScreen.HOME)
        private set

    var selectedDifficulty by mutableStateOf(prefs.difficulty)
        private set

    var settings by mutableStateOf(prefs.settings)
        private set

    var records by mutableStateOf(prefs.loadRecords())
        private set

    var hud by mutableStateOf(GameHudState())
        private set

    var frameTick by mutableLongStateOf(0L)
        private set


    var engine: GameEngine? = null
        private set

    val fx = GameFx()

    var updateUi by mutableStateOf<UpdateUiState>(UpdateUiState.Idle)
        private set

    var dismissedUpdateVersion by mutableStateOf<String?>(null)
        private set

    private val updater = UpdateManager(app, BuildConfig.VERSION_NAME) { newState ->
        updateUi = newState
    }


    var density: Float = 1f


    private var arenaAspect = 0f
    private var pendingMatch = false
    private var currentDifficulty = Difficulty.CAZADOR
    private var paused = false
    private var roundOverlay: RoundReport? = null
    private var matchSummary: MatchSummary? = null
    private var sessionToken = 0
    private var accumulator = 0f
    private var lastFrameNanos = 0L
    private var matchElapsed = 0f
    private var lastCountdownTick = -1
    private var goPlayed = false
    private var matchRecorded = false
    private var lastMatchOutcome: MatchRecordOutcome? = null

    init {
        audio.applySettings(settings.sound, settings.music, settings.haptics)
        audio.startMusic()
        updater.autoCheckIfDue()
    }


    fun playClick() = audio.playClick()

    fun navigateTo(destination: AppScreen) {
        if (screen == AppScreen.GAME) return
        audio.playClick()
        screen = destination
    }

    fun goBack() {
        if (screen == AppScreen.GAME || screen == AppScreen.HOME) return
        audio.playClick()
        screen = AppScreen.HOME
    }

    fun selectDifficulty(difficulty: Difficulty) {
        if (selectedDifficulty == difficulty) return
        audio.playClick()
        selectedDifficulty = difficulty
        prefs.difficulty = difficulty
    }

    fun updateSettings(newSettings: AppSettings) {
        if (settings == newSettings) return
        settings = newSettings
        prefs.settings = newSettings
        audio.applySettings(newSettings.sound, newSettings.music, newSettings.haptics)
        audio.playClick()
    }


    fun onPlayRequested() {
        audio.playClick()
        beginMatch(selectedDifficulty)
    }

    private fun beginMatch(difficulty: Difficulty) {
        sessionToken++
        currentDifficulty = difficulty
        paused = false
        roundOverlay = null
        matchSummary = null
        lastMatchOutcome = null
        matchRecorded = false
        fx.clear()
        pendingMatch = true
        engine = null
        matchElapsed = 0f
        accumulator = 0f
        lastFrameNanos = 0L
        screen = AppScreen.GAME
        audio.setDucked(false)
        if (arenaAspect > 0f) createEngineIfPending()
        updateHud()
    }


    fun onArenaMeasured(widthPx: Int, heightPx: Int) {
        if (widthPx <= 0 || heightPx <= 0) return
        val aspect = widthPx.toFloat() / heightPx.toFloat()
        val wasZero = arenaAspect <= 0f
        arenaAspect = aspect
        if (screen != AppScreen.GAME) return
        if (pendingMatch) {
            createEngineIfPending()
            return
        }
        val e = engine ?: return
        if (wasZero) return
        val engineAspect = e.worldWidth / e.worldHeight
        if (abs(engineAspect - aspect) > 0.025f && e.phase == EnginePhase.COUNTDOWN &&
            !paused && roundOverlay == null && matchSummary == null
        ) {
            pendingMatch = true
            createEngineIfPending()
        }
    }

    private fun createEngineIfPending() {
        if (!pendingMatch || arenaAspect <= 0f) return
        pendingMatch = false
        val worldHeight = GameConfig.WORLD_HEIGHT
        val worldWidth = worldHeight * arenaAspect
        val e = GameEngine(worldWidth, worldHeight)
        e.startMatch(currentDifficulty, System.nanoTime() xor (sessionToken * 0x9E3779B9L))
        engine = e
        matchElapsed = 0f
        paused = false
        roundOverlay = null
        matchSummary = null
        fx.clear()
        resetRoundRuntime()
        handleCountdownAudio(e)
        updateHud()
    }

    private fun resetRoundRuntime() {
        accumulator = 0f
        lastFrameNanos = 0L
        lastCountdownTick = -1
        goPlayed = false
    }

    fun pauseGame() {
        val e = engine ?: return
        if (paused || roundOverlay != null || matchSummary != null) return
        if (e.phase != EnginePhase.COUNTDOWN && e.phase != EnginePhase.RUNNING) return
        paused = true
        accumulator = 0f
        lastFrameNanos = 0L
        audio.playClick()
        audio.setDucked(true)
        updateHud()
    }

    fun resumeGame() {
        if (!paused) return
        paused = false
        accumulator = 0f
        lastFrameNanos = 0L
        audio.playClick()
        audio.setDucked(false)
        updateHud()
    }


    fun restartCurrentMatch() {
        if (screen != AppScreen.GAME) return
        audio.playClick()
        sessionToken++
        paused = false
        roundOverlay = null
        matchSummary = null
        lastMatchOutcome = null
        matchRecorded = false
        matchElapsed = 0f
        fx.clear()
        audio.setDucked(false)
        pendingMatch = true
        if (arenaAspect > 0f) createEngineIfPending() else updateHud()
    }

    fun onRematch() {
        matchSummary = null
        restartCurrentMatch()
    }

    fun exitToHome() {
        if (screen != AppScreen.GAME) return
        audio.playClick()
        goHomeInternal()
    }

    private fun goHomeInternal() {
        sessionToken++
        pendingMatch = false
        engine = null
        paused = false
        roundOverlay = null
        matchSummary = null
        lastMatchOutcome = null
        fx.clear()
        accumulator = 0f
        lastFrameNanos = 0L
        screen = AppScreen.HOME
        audio.setDucked(false)
        updateHud()
    }


    fun onContinueFromRound() {
        val e = engine ?: return
        val report = roundOverlay ?: return
        audio.playClick()
        if (report.matchOver) {
            val outcome = lastMatchOutcome
            matchSummary = MatchSummary(
                won = report.outcome == RoundOutcome.PLAYER_WIN,
                difficulty = currentDifficulty,
                playerWins = e.playerWins,
                botWins = e.botWins,
                score = e.player.score,
                longestSnake = e.player.maxLength,
                durationSeconds = matchElapsed,
                foods = e.player.foods,
                goldenFoods = e.player.goldenFoods,
                outcome = outcome,
            )
            roundOverlay = null
            audio.setDucked(true)
            updateHud()
            return
        }
        roundOverlay = null
        e.nextRound()
        resetRoundRuntime()
        audio.setDucked(false)
        handleCountdownAudio(e)
        updateHud()
    }


    fun setPlayerAim(x: Float, y: Float) {
        engine?.playerAim = com.eljedai.rivalsnake.core.Vec2(x, y)
    }

    fun releasePlayerAim() {
        engine?.playerAim = null
    }


    fun onAppForeground() {
        audio.onAppForeground()
    }

    fun checkForUpdates() {
        dismissedUpdateVersion = null
        updater.manualCheck()
    }

    fun dismissUpdateBanner() {
        dismissedUpdateVersion = (updateUi as? UpdateUiState.Available)?.release?.version
    }

    override fun onCleared() {
        updater.close()
        super.onCleared()
    }

    fun onAppBackground() {
        if (screen == AppScreen.GAME && engine != null && !paused && roundOverlay == null && matchSummary == null) {
            val phase = engine?.phase
            if (phase == EnginePhase.RUNNING || phase == EnginePhase.COUNTDOWN) {
                paused = true
                accumulator = 0f
                lastFrameNanos = 0L
                audio.setDucked(true)
                updateHud()
            }
        }
        audio.onAppBackground()
    }


    fun onFrame(nowNanos: Long) {
        if (screen != AppScreen.GAME) {
            lastFrameNanos = 0L
            return
        }
        val dt = if (lastFrameNanos == 0L) 0f else {
            ((nowNanos - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
        }
        lastFrameNanos = nowNanos
        val e = engine
        if (e != null && !paused && roundOverlay == null && matchSummary == null) {
            accumulator = (accumulator + dt).coerceAtMost(0.1f)
            var steps = 0
            while (accumulator >= FIXED_DT && steps < MAX_STEPS_PER_FRAME) {
                if (e.phase == EnginePhase.RUNNING) matchElapsed += FIXED_DT
                e.step(FIXED_DT)
                handleCountdownAudio(e)
                handleEvents(e)
                accumulator -= FIXED_DT
                steps++
                if (e.phase == EnginePhase.ROUND_OVER || e.phase == EnginePhase.MATCH_OVER) {
                    accumulator = 0f
                    break
                }
            }
            fx.update(dt, e.worldWidth, e.worldHeight)
        }
        frameTick++
        updateHud()
    }

    private fun handleCountdownAudio(e: GameEngine) {
        if (e.phase == EnginePhase.COUNTDOWN) {
            val v = ceil(e.countdown).toInt().coerceIn(1, 3)
            if (v != lastCountdownTick) {
                lastCountdownTick = v
                audio.playTick()
                audio.hapticTick()
            }
        } else if (e.phase == EnginePhase.RUNNING && !goPlayed) {
            goPlayed = true
            audio.playGo()
        }
    }

    private fun handleEvents(e: GameEngine) {
        for (event in e.drainEvents()) {
            when (event) {
                is GameEvent.FoodEaten -> {
                    fx.spawnEat(event.byPlayer, event.golden, event.foodX, event.foodY, event.points)
                    audio.playEat(event.golden, event.byPlayer)
                    if (event.byPlayer) audio.hapticEat(event.golden)
                }

                is GameEvent.GoldenSpawned -> {
                    fx.spawnGoldenSpawn(event.x, event.y)
                    audio.playGoldenSpawn()
                }

                is GameEvent.SpeedUp -> Unit

                is GameEvent.RoundEnded -> onRoundEnded(e, event.report)
            }
        }
    }

    private fun onRoundEnded(e: GameEngine, report: RoundReport) {
        if (report.matchOver && !matchRecorded) {
            matchRecorded = true
            val longest = maxOf(e.player.maxLength, e.player.length)
            val (updatedRecords, outcome) = prefs.registerMatch(
                difficulty = currentDifficulty,
                playerWon = report.outcome == RoundOutcome.PLAYER_WIN,
                durationSeconds = matchElapsed,
                longestSnake = longest,
                score = e.player.score,
            )
            records = updatedRecords
            lastMatchOutcome = outcome
        }

        val impactX: Float
        val impactY: Float
        val primary: Color
        val secondary = Color(0xFFFFE7A8)
        val ringColor: Color
        when (report.cause) {
            RoundCause.BOT_HIT_PLAYER -> {
                impactX = e.bot.x; impactY = e.bot.y
                primary = Color(0xFF62FFC2); ringColor = Color(0xFF19E6A0)
            }

            RoundCause.PLAYER_HIT_BOT -> {
                impactX = e.player.x; impactY = e.player.y
                primary = Color(0xFFFF6574); ringColor = Color(0xFFFF5466)
            }

            RoundCause.HEAD_ON, RoundCause.MUTUAL, RoundCause.TIME_DRAW -> {
                impactX = wrap(e.player.x + shortestDelta(e.player.x, e.bot.x, e.worldWidth) * 0.5f, e.worldWidth)
                impactY = wrap(e.player.y + shortestDelta(e.player.y, e.bot.y, e.worldHeight) * 0.5f, e.worldHeight)
                primary = Color(0xFFFFD36B); ringColor = Color(0xFFFFC857)
            }

            RoundCause.TIME_PLAYER_LONGER -> {
                impactX = e.bot.x; impactY = e.bot.y
                primary = Color(0xFF62FFC2); ringColor = Color(0xFF19E6A0)
            }

            RoundCause.TIME_BOT_LONGER -> {
                impactX = e.player.x; impactY = e.player.y
                primary = Color(0xFFFF6574); ringColor = Color(0xFFFF5466)
            }
        }

        val big = report.outcome != RoundOutcome.DRAW
        fx.spawnImpact(impactX, impactY, primary, secondary, big)
        fx.setFlash(
            when (report.outcome) {
                RoundOutcome.PLAYER_WIN -> Color(0xFF19E6A0)
                RoundOutcome.BOT_WIN -> Color(0xFFFF5466)
                RoundOutcome.DRAW -> Color(0xFFFFC857)
            },
            if (report.outcome == RoundOutcome.PLAYER_WIN) 0.85f else 0.65f,
        )
        audio.playCollide()
        when (report.outcome) {
            RoundOutcome.PLAYER_WIN -> audio.hapticWin()
            RoundOutcome.BOT_WIN -> audio.hapticLose()
            RoundOutcome.DRAW -> audio.hapticCollide()
        }

        val myToken = sessionToken
        viewModelScope.launch {
            delay(170)
            if (myToken != sessionToken || screen != AppScreen.GAME) return@launch
            when (report.outcome) {
                RoundOutcome.PLAYER_WIN -> audio.playRoundWin()
                RoundOutcome.BOT_WIN -> audio.playRoundLose()
                RoundOutcome.DRAW -> Unit
            }
        }
        viewModelScope.launch {
            delay(ROUND_OVERLAY_DELAY_MS)
            if (myToken != sessionToken || screen != AppScreen.GAME) return@launch
            val current = engine ?: return@launch
            if (current !== e) return@launch
            if (paused || matchSummary != null) return@launch
            roundOverlay = report
            updateHud()
        }
    }

    private fun updateHud() {
        val e = engine
        val new = if (e == null) {
            GameHudState()
        } else {
            val report = e.lastReport
            val roundOver = e.phase == EnginePhase.ROUND_OVER || e.phase == EnginePhase.MATCH_OVER
            GameHudState(
                active = true,
                phase = e.phase,
                countdownValue = if (e.phase == EnginePhase.COUNTDOWN) ceil(e.countdown).toInt().coerceIn(1, 3) else 0,
                showGo = e.phase == EnginePhase.RUNNING && e.roundTime < 0.95f,
                roundNumber = if (roundOver && report != null) report.roundNumber else e.currentRoundNumber,
                playerWins = e.playerWins,
                botWins = e.botWins,
                playerScore = e.player.score,
                botScore = e.bot.score,
                playerCm = e.player.length.roundToInt(),
                botCm = e.bot.length.roundToInt(),
                roundSeconds = e.roundTime.toInt(),
                speedTier = GameConfig.speedTier(e.roundTime),
                goldenActive = e.foods.any { it.isGolden },
                paused = paused,
                roundOverlay = roundOverlay,
                matchSummary = matchSummary,
                hasLastReport = report != null,
            )
        }
        if (new != hud) hud = new
    }

    companion object {
        private const val FIXED_DT = 1f / 60f
        private const val MAX_STEPS_PER_FRAME = 6
        private const val ROUND_OVERLAY_DELAY_MS = 760L
    }
}
