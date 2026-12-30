package com.example.volleyball.model

enum class SplitMode {
    BY_TEAM_COUNT,
    BY_TEAM_SIZE
}

data class Team(
    val number: Int,
    val name: String,
    val players: List<Player>
) {
    /** Counts how many players on this team can cover each position (including multi-role players). */
    val positionCounts: Map<PlayerPosition, Int>
        get() = players
            .flatMap { it.sortedPositions }
            .groupingBy { it }
            .eachCount()
            .toSortedMap(compareBy { it.priority })
}

data class TeamDrawResult(
    val teams: List<Team> = emptyList(),
    val benchPlayers: List<Player> = emptyList()
)

fun List<Team>.formatForShare(
    balanceByPosition: Boolean,
    benchPlayers: List<Player> = emptyList()
): String = buildString {
    val modeLabel = if (balanceByPosition) "Balanced by role" else "Pure random"
    appendLine("Volleyball Lineups ($modeLabel)")
    appendLine("=".repeat(28))
    this@formatForShare.forEachIndexed { index, team ->
        if (index > 0) appendLine()
        val label = if (team.players.size == 1) "player" else "players"
        appendLine("${team.name} (${team.players.size} $label)")
        team.players.forEach { player ->
            appendLine("  • ${player.name} — ${player.sortedPositions.joinToString(", ") { it.displayName }}")
        }
    }
    if (benchPlayers.isNotEmpty()) {
        appendLine()
        val label = if (benchPlayers.size == 1) "player" else "players"
        appendLine("Bench / Subs (${benchPlayers.size} $label)")
        benchPlayers.forEach { player ->
            appendLine("  • ${player.name} — ${player.sortedPositions.joinToString(", ") { it.displayName }}")
        }
    }
}
