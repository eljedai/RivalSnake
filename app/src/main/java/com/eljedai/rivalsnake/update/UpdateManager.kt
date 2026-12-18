package com.eljedai.rivalsnake.update

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class UpdateManager(
    context: Context,
    private val currentVersion: String,
    private val onState: (UpdateUiState) -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs = context.getSharedPreferences("rivals_update", Context.MODE_PRIVATE)
    private var job: Job? = null
    private var generation = 0
    private var state: UpdateUiState = UpdateUiState.Idle

    private sealed interface FetchOutcome {
        data object NoRelease : FetchOutcome
        data class Found(val release: ReleaseInfo) : FetchOutcome
        data class Failed(val message: String) : FetchOutcome
    }

    fun autoCheckIfDue() {
        if (state !is UpdateUiState.Idle) return
        val last = prefs.getLong(KEY_LAST_CHECK, 0L)
        if (System.currentTimeMillis() - last < AUTO_CHECK_INTERVAL_MS) return
        checkInternal(manual = false)
    }

    fun manualCheck() {
        when (state) {
            is UpdateUiState.Checking,
            is UpdateUiState.Available,
            -> return
            else -> checkInternal(manual = true)
        }
    }

    private fun checkInternal(manual: Boolean) {
        val gen = ++generation
        job?.cancel()
        publish(UpdateUiState.Checking(manual), gen)
        job = scope.launch {
            val outcome = try {
                withContext(Dispatchers.IO) { fetchLatest() }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                FetchOutcome.Failed("No se pudo comprobar la actualización. Revisa tu conexión.")
            }
            if (gen != generation) return@launch
            when (outcome) {
                is FetchOutcome.Failed -> publish(UpdateUiState.Error(outcome.message, manual), gen)
                is FetchOutcome.NoRelease -> {
                    prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
                    publish(UpdateUiState.UpToDate(currentVersion.substringBefore('-'), manual), gen)
                }
                is FetchOutcome.Found -> {
                    prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
                    publish(UpdateUiState.Available(outcome.release), gen)
                }
            }
        }
    }

    private fun fetchLatest(): FetchOutcome {
        val connection = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "RivalSnake-Updater")
        }
        return try {
            when (val code = connection.responseCode) {
                200 -> {
                    val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val release = parseLatestRelease(body, currentVersion)
                    if (release == null) FetchOutcome.NoRelease else FetchOutcome.Found(release)
                }
                404 -> FetchOutcome.NoRelease
                403, 429 -> FetchOutcome.Failed("GitHub ha limitado las consultas. Inténtalo más tarde.")
                else -> FetchOutcome.Failed("No se pudo comprobar la actualización (código $code).")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun publish(newState: UpdateUiState, gen: Int = generation) {
        if (gen != generation) return
        state = newState
        onState(newState)
    }

    fun close() {
        generation++
        job?.cancel()
        scope.cancel()
    }

    companion object {
        private const val RELEASES_API = "https://api.github.com/repos/eljedai/RivalSnake/releases/latest"
        private const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
        private const val KEY_LAST_CHECK = "last_check"
    }
}
