package com.eljedai.rivalsnake

import android.app.Application
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.eljedai.rivalsnake.audio.GameAudio
import com.eljedai.rivalsnake.data.GamePreferences

class RivalsApplication : Application() {
    lateinit var preferences: GamePreferences
        private set
    lateinit var audio: GameAudio
        private set
    lateinit var images: RivalImages
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = GamePreferences(this)
        audio = GameAudio(this)
        images = RivalImages(this)
    }
}


class RivalImages(private val app: Application) {
    val hero: ImageBitmap by lazy { decode(R.drawable.hero_menu) }
    val arenaBg: ImageBitmap by lazy { decode(R.drawable.arena_bg) }
    val headEmerald: ImageBitmap by lazy { decode(R.drawable.head_emerald) }
    val headRuby: ImageBitmap by lazy { decode(R.drawable.head_ruby) }

    private fun decode(resId: Int): ImageBitmap {
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
        }
        val bmp = BitmapFactory.decodeResource(app.resources, resId, opts)
            ?: error("No se pudo cargar el recurso de imagen $resId")
        return bmp.asImageBitmap()
    }
}
