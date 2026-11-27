package com.example.lab1.utils

import android.content.Context
import coil.ImageLoader
import coil.decode.SvgDecoder

// Közös Coil ImageLoader SVG támogatással: a backend a kategória ikonokat SVG-ben adja (pl. /icons/gym.svg)
object AppImageLoader {

    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader =
        instance ?: synchronized(this) {
            instance ?: ImageLoader.Builder(context.applicationContext)
                .components { add(SvgDecoder.Factory()) }
                .build()
                .also { instance = it }
        }
}
