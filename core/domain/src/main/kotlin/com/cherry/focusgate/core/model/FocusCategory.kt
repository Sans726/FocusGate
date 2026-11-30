package com.cherry.focusgate.core.model

enum class FocusCategory(
    val id: String,
    val label: String,
    val icon: String
) {
    SHOPPING("shopping", "Shopping", "🛒"),
    SOCIAL("social", "Social", "👥"),
    STREAMING("streaming", "Streaming", "▶"),
    GAMING("gaming", "Gaming", "🎮"),
    NSFW("nsfw", "NSFW", "◇"),
    OTHER("other", "Otros", "⋯");

    companion object {
        fun fromId(id: String): FocusCategory? {
            return entries.firstOrNull { it.id == id }
        }
    }
}
