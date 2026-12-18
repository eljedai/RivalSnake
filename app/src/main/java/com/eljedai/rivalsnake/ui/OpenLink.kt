package com.eljedai.rivalsnake.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

fun openExternalUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        Toast.makeText(context, "No se pudo abrir el navegador.", Toast.LENGTH_SHORT).show()
    }
}
