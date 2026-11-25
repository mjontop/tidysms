package com.linearsms.data.preferences

enum class AppFontSize(
    val displayName: String,
    val scaleFactor: Float,
    val description: String
) {
    EXTRA_SMALL("Extra Small", 0.85f, "85%"),
    SMALL("Small", 1.0f, "100%"),
    MEDIUM("Medium", 1.15f, "115% (Default)"),
    LARGE("Large", 1.30f, "130%"),
    EXTRA_LARGE("Extra Large", 1.45f, "145%");

    companion object {
        val DEFAULT = MEDIUM

        fun fromName(name: String?): AppFontSize {
            return entries.find { it.name.equals(name, ignoreCase = true) } ?: DEFAULT
        }
    }
}
