package com.cherry.focusgate.platform.security

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle

fun copySensitiveText(
    context: Context,
    label: String,
    value: String
) {
    val clip = ClipData.newPlainText(label, value)
    clip.description.extras = PersistableBundle().apply {
        // Literal recomendado para mantener compatibilidad con Android 12L;
        // en Android 13 coincide con ClipDescription.EXTRA_IS_SENSITIVE.
        putBoolean(SENSITIVE_CLIP_EXTRA, true)
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(clip)
}

private const val SENSITIVE_CLIP_EXTRA = "android.content.extra.IS_SENSITIVE"
