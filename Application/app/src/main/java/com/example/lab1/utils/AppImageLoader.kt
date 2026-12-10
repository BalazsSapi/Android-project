package com.example.lab1.utils

import android.content.Context
import coil.ImageLoader
import coil.decode.SvgDecoder

// Közös Coil ImageLoader SVG támogatással: a backend a kategória ikonokat SVG-ben adja (pl. /icons/gym.svg)
// [Networking 29] Közös Coil ImageLoader SVG-támogatással (a kategória ikonok SVG-k).
object AppImageLoader {

    @Volatile
    private var instance: ImageLoader? = null

    // [Networking 30] Lustán, egyszer felépített loader; az SvgDecoder teszi lehetővé az SVG-k megjelenítését.
    fun get(context: Context): ImageLoader =
        instance ?: synchronized(this) {
            instance ?: ImageLoader.Builder(context.applicationContext)
                .components { add(SvgDecoder.Factory()) }
                .build()
                .also { instance = it }
        }
}
