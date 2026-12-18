package com.eljedai.rivalsnake.ui

import java.util.Locale

fun formatClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
}

fun formatDuration(seconds: Float): String {
    if (!seconds.isFinite() || seconds <= 0f) return "—"
    val total = seconds.toInt().coerceAtLeast(0)
    val tenths = ((seconds - total) * 10f).toInt().coerceIn(0, 9)
    return String.format(Locale.US, "%d:%02d.%d", total / 60, total % 60, tenths)
}

fun formatCentimeters(cm: Float): String {
    if (cm <= 0f) return "—"
    return "${cm.toInt()} cm"
}
