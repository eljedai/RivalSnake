package com.eljedai.rivalsnake.data

import android.content.Context
import com.eljedai.rivalsnake.core.Difficulty
import com.eljedai.rivalsnake.core.GameConfig

data class AppSettings(
    val music: Boolean = true,
    val sound: Boolean = true,
    val haptics: Boolean = true,
)

data class DifficultyRecord(
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val bestVictoryTime: Float = 0f,
    val longestSnake: Float = 0f,
    val bestScore: Int = 0,
)

data class Records(
    val byDifficulty: Map<Difficulty, DifficultyRecord> = emptyMap(),
    val totalMatches: Int = 0,
    val totalWins: Int = 0,
) {
    fun of(difficulty: Difficulty): DifficultyRecord =
        byDifficulty[difficulty] ?: DifficultyRecord()
}

data class MatchRecordOutcome(
    val difficulty: Difficulty,
    val playerWon: Boolean,
    val durationSeconds: Float,
    val longestSnake: Float,
    val score: Int,
    val newBestTime: Boolean,
    val newLongest: Boolean,
    val newBestScore: Boolean,
    val newBestStreak: Boolean,
)


class GamePreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var difficulty: Difficulty
        get() = Difficulty.fromKey(prefs.getString(KEY_DIFFICULTY, Difficulty.CAZADOR.key))
        set(value) = prefs.edit().putString(KEY_DIFFICULTY, value.key).apply()

    var settings: AppSettings
        get() = AppSettings(
            music = prefs.getBoolean(KEY_MUSIC, true),
            sound = prefs.getBoolean(KEY_SOUND, true),
            haptics = prefs.getBoolean(KEY_HAPTICS, true),
        )
        set(value) {
            prefs.edit()
                .putBoolean(KEY_MUSIC, value.music)
                .putBoolean(KEY_SOUND, value.sound)
                .putBoolean(KEY_HAPTICS, value.haptics)
                .apply()
        }

    fun loadRecords(): Records {
        val map = Difficulty.entries.associateWith { d ->
            DifficultyRecord(
                matchesPlayed = prefs.getInt(key(d, "matches"), 0),
                wins = prefs.getInt(key(d, "wins"), 0),
                currentStreak = prefs.getInt(key(d, "streak"), 0),
                bestStreak = prefs.getInt(key(d, "best_streak"), 0),
                bestVictoryTime = prefs.getFloat(key(d, "best_time"), 0f),
                longestSnake = prefs.getFloat(key(d, "longest"), 0f),
                bestScore = prefs.getInt(key(d, "best_score"), 0),
            )
        }
        return Records(
            byDifficulty = map,
            totalMatches = prefs.getInt("total_matches", 0),
            totalWins = prefs.getInt("total_wins", 0),
        )
    }

    fun registerMatch(
        difficulty: Difficulty,
        playerWon: Boolean,
        durationSeconds: Float,
        longestSnake: Float,
        score: Int,
    ): Pair<Records, MatchRecordOutcome> {
        val current = loadRecords()
        val old = current.of(difficulty)
        val matches = old.matchesPlayed + 1
        val wins = old.wins + if (playerWon) 1 else 0
        val streak = if (playerWon) old.currentStreak + 1 else 0
        val bestStreak = maxOf(old.bestStreak, streak)
        val cleanTime = if (durationSeconds.isFinite() && durationSeconds > 0f) durationSeconds else 0f
        val newBestTime = playerWon && cleanTime > 0f && (old.bestVictoryTime <= 0f || cleanTime < old.bestVictoryTime)
        val bestTime = if (newBestTime) cleanTime else old.bestVictoryTime
        val newLongest = longestSnake > old.longestSnake
        val bestLongest = maxOf(old.longestSnake, longestSnake)
        val newBestScore = score > old.bestScore
        val bestScore = maxOf(old.bestScore, score)
        val newBestStreak = bestStreak > old.bestStreak

        val updated = old.copy(
            matchesPlayed = matches,
            wins = wins,
            currentStreak = streak,
            bestStreak = bestStreak,
            bestVictoryTime = bestTime,
            longestSnake = bestLongest,
            bestScore = bestScore,
        )
        val all = current.copy(
            byDifficulty = current.byDifficulty + (difficulty to updated),
            totalMatches = current.totalMatches + 1,
            totalWins = current.totalWins + if (playerWon) 1 else 0,
        )
        prefs.edit()
            .putInt(key(difficulty, "matches"), matches)
            .putInt(key(difficulty, "wins"), wins)
            .putInt(key(difficulty, "streak"), streak)
            .putInt(key(difficulty, "best_streak"), bestStreak)
            .putFloat(key(difficulty, "best_time"), bestTime)
            .putFloat(key(difficulty, "longest"), bestLongest)
            .putInt(key(difficulty, "best_score"), bestScore)
            .putInt("total_matches", all.totalMatches)
            .putInt("total_wins", all.totalWins)
            .apply()

        val outcome = MatchRecordOutcome(
            difficulty = difficulty,
            playerWon = playerWon,
            durationSeconds = cleanTime,
            longestSnake = longestSnake,
            score = score,
            newBestTime = newBestTime,
            newLongest = newLongest,
            newBestScore = newBestScore,
            newBestStreak = newBestStreak,
        )
        return all to outcome
    }

    private fun key(d: Difficulty, name: String) = "rec_${d.key}_$name"

    companion object {
        private const val PREFS_NAME = "rivals_prefs"
        private const val KEY_DIFFICULTY = "difficulty"
        private const val KEY_MUSIC = "music"
        private const val KEY_SOUND = "sound"
        private const val KEY_HAPTICS = "haptics"
        const val DEFAULT_LONGEST = GameConfig.INITIAL_LENGTH
    }
}
