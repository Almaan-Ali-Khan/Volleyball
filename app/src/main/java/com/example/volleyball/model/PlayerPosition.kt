package com.example.volleyball.model

import androidx.compose.ui.graphics.Color

enum class PlayerPosition(
    val displayName: String,
    val shortCode: String,
    val roleHint: String,
    val badgeColor: Color,
    val lightTextColor: Color,
    val darkTextColor: Color,
    val priority: Int
) {
    SETTER(
        displayName = "Setter",
        shortCode = "S",
        roleHint = "Sets up plays",
        badgeColor = Color(0xFF1565C0),
        lightTextColor = Color(0xFF0D4E99),
        darkTextColor = Color(0xFF83C5F7),
        priority = 0
    ),
    LIBERO(
        displayName = "Libero",
        shortCode = "L",
        roleHint = "Receive & dig",
        badgeColor = Color(0xFFB45309),
        lightTextColor = Color(0xFF92400E),
        darkTextColor = Color(0xFFFCD34D),
        priority = 1
    ),
    BLOCKER(
        displayName = "Blocker",
        shortCode = "B",
        roleHint = "Net defense & block",
        badgeColor = Color(0xFF0F766E),
        lightTextColor = Color(0xFF0B5D56),
        darkTextColor = Color(0xFF5EEAD4),
        priority = 2
    ),
    DEFENSE(
        displayName = "Defense",
        shortCode = "D",
        roleHint = "Back-row cover",
        badgeColor = Color(0xFF15803D),
        lightTextColor = Color(0xFF116330),
        darkTextColor = Color(0xFF86EFAC),
        priority = 3
    ),
    SPIKE(
        displayName = "Spike",
        shortCode = "SP",
        roleHint = "Wing hitter & finisher",
        badgeColor = Color(0xFFDC2626),
        lightTextColor = Color(0xFFB01E1E),
        darkTextColor = Color(0xFFFCA5A5),
        priority = 4
    ),
    ALL_ROUNDER(
        displayName = "All-Rounder",
        shortCode = "AR",
        roleHint = "Versatile player",
        badgeColor = Color(0xFF4F46E5),
        lightTextColor = Color(0xFF3E36B8),
        darkTextColor = Color(0xFFA5B4FC),
        priority = 5
    ),
    SERVER(
        displayName = "Server",
        shortCode = "SV",
        roleHint = "Serve specialist",
        badgeColor = Color(0xFF7E22CE),
        lightTextColor = Color(0xFF6B21A8),
        darkTextColor = Color(0xFFD8B4FE),
        priority = 6
    );

    fun contentColor(darkTheme: Boolean): Color =
        if (darkTheme) darkTextColor else lightTextColor

    companion object {
        fun fromName(name: String): PlayerPosition = when (name) {
            "WALL" -> BLOCKER
            "SMASHER" -> SPIKE
            else -> entries.firstOrNull { it.name == name } ?: ALL_ROUNDER
        }
    }
}
