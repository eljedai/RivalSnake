package com.eljedai.rivalsnake.update

import org.json.JSONObject

data class ReleaseInfo(
    val version: String,
    val tag: String,
    val apkName: String,
    val releasePageUrl: String,
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data class Checking(val manual: Boolean = false) : UpdateUiState
    data class Available(val release: ReleaseInfo) : UpdateUiState
    data class UpToDate(val versionName: String, val manual: Boolean = false) : UpdateUiState
    data class Error(val message: String, val manual: Boolean = false) : UpdateUiState
}

fun versionParts(raw: String?): List<Int>? {
    if (raw.isNullOrBlank()) return null
    var text = raw.trim()
    if (text.startsWith("v", ignoreCase = true)) text = text.substring(1)
    val core = text.substringBefore('-').substringBefore('+').trim()
    if (core.isEmpty()) return null
    val parts = core.split('.').map { it.toIntOrNull() ?: return null }
    if (parts.any { it < 0 }) return null
    return parts
}

fun compareVersions(first: String?, second: String?): Int {
    val a = versionParts(first) ?: return 0
    val b = versionParts(second) ?: return 0
    val size = maxOf(a.size, b.size)
    for (i in 0 until size) {
        val av = a.getOrElse(i) { 0 }
        val bv = b.getOrElse(i) { 0 }
        if (av != bv) return av.compareTo(bv)
    }
    return 0
}

fun isNewerVersion(candidate: String?, current: String?): Boolean =
    compareVersions(candidate, current) > 0

fun normalizedVersion(raw: String?): String? {
    val parts = versionParts(raw) ?: return null
    val trimmed = parts.dropLastWhile { it == 0 }.ifEmpty { listOf(0) }
    return trimmed.joinToString(".")
}

fun parseLatestRelease(json: String, currentVersion: String): ReleaseInfo? {
    val root = try {
        JSONObject(json)
    } catch (_: Exception) {
        return null
    }
    if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) return null
    val tag = root.optString("tag_name", "").trim()
    val version = normalizedVersion(tag) ?: return null
    if (!isNewerVersion(version, currentVersion)) return null
    val assets = root.optJSONArray("assets") ?: return null
    var apkName: String? = null
    for (i in 0 until assets.length()) {
        val item = assets.optJSONObject(i) ?: continue
        val name = item.optString("name", "")
        if (name.endsWith(".apk", ignoreCase = true)) {
            apkName = name
            break
        }
    }
    val name = apkName ?: return null
    val page = root.optString("html_url", "").trim().takeIf { it.startsWith("https://") }
        ?: "https://github.com/eljedai/RivalSnake/releases/latest"
    return ReleaseInfo(
        version = version,
        tag = tag,
        apkName = name,
        releasePageUrl = page,
    )
}
