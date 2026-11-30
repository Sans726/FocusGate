package com.cherry.focusgate

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.util.concurrent.ConcurrentHashMap

object AppIconCache {
    private val cache = ConcurrentHashMap<String, ImageBitmap?>()

    fun get(packageName: String): ImageBitmap? {
        return cache[packageName]
    }

    fun load(context: Context, packageName: String): ImageBitmap? {
        if (cache.containsKey(packageName)) {
            return cache[packageName]
        }

        val icon = runCatching {
            context.packageManager
                .getApplicationIcon(packageName)
                .toBitmap(width = 56, height = 56)
                .asImageBitmap()
        }.getOrNull()

        cache[packageName] = icon
        return icon
    }

    fun clear() {
        cache.clear()
    }
}
