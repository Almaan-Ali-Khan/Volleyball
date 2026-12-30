package com.example.volleyball.domain

import com.example.volleyball.model.Player
import com.example.volleyball.model.PlayerPosition
import com.example.volleyball.model.Team
import com.example.volleyball.model.TeamDrawResult
import kotlin.random.Random

object TeamGenerator {

    private val teamLabels = listOf(
        "Team A",
        "Team B",
        "Team C",
        "Team D",
        "Team E",
        "Team F"
    )

    /**
     * Generates [teamCount] teams from active players.
     *
     * When [balanceByPosition] is true, players are assigned while keeping team sizes within ±1
     * and balancing every role across teams (including players who hold multiple roles).
     */
    fun generateTeams(
        players: List<Player>,
        teamCount: Int,
        balanceByPosition: Boolean = true,
        random: Random = Random.Default
    ): List<Team> {
        val activePlayers = players.filter { it.isActive }
        if (activePlayers.isEmpty() || teamCount < 1) return emptyList()

        val actualTeamCount = teamCount.coerceIn(1, activePlayers.size)
        val buckets = List(actualTeamCount) { mutableListOf<Player>() }

        if (balanceByPosition) {
            val positionCountsPerTeam = List(actualTeamCount) { mutableMapOf<PlayerPosition, Int>() }

            // Place specialists first (1 role), then multi-role players, breaking ties by primary
            // role priority and shuffling inside each tie group so reshuffles stay varied.
            val orderedPlayers = activePlayers
                .shuffled(random)
                .sortedWith(
                    compareBy<Player> { it.sortedPositions.size }
                        .thenBy { it.primaryPosition.priority }
                )

            for (player in orderedPlayers) {
                val minTeamSize = buckets.minOf { it.size }
                val smallestTeams = buckets.indices.filter { buckets[it].size == minTeamSize }

                val roles = player.sortedPositions
                val bestOverlap = smallestTeams.minOf { teamIdx ->
                    roles.sumOf { role -> positionCountsPerTeam[teamIdx][role] ?: 0 }
                }
                val leastOverlapTeams = smallestTeams.filter { teamIdx ->
                    roles.sumOf { role -> positionCountsPerTeam[teamIdx][role] ?: 0 } == bestOverlap
                }

                val primaryRole = player.primaryPosition
                val bestPrimaryCount = leastOverlapTeams.minOf { teamIdx ->
                    positionCountsPerTeam[teamIdx][primaryRole] ?: 0
                }
                val candidateTeams = leastOverlapTeams.filter { teamIdx ->
                    (positionCountsPerTeam[teamIdx][primaryRole] ?: 0) == bestPrimaryCount
                }

                val targetIndex = candidateTeams.random(random)
                buckets[targetIndex].add(player)
                for (role in roles) {
                    positionCountsPerTeam[targetIndex][role] =
                        (positionCountsPerTeam[targetIndex][role] ?: 0) + 1
                }
            }

            // Local swap pass keeps exact team sizes while balancing multi-role coverage across teams.
            if (actualTeamCount > 1) {
                improveRoleBalanceBySwapping(buckets, positionCountsPerTeam)
            }
        } else {
            val shuffledAll = activePlayers.shuffled(random)
            val startOffset = random.nextInt(actualTeamCount)
            shuffledAll.forEachIndexed { index, player ->
                buckets[(index + startOffset) % actualTeamCount].add(player)
            }
        }

        return buckets.mapIndexed { index, members ->
            Team(
                number = index + 1,
                name = teamLabels.getOrElse(index) { "Team ${index + 1}" },
                players = members.sortedByPositionAndName()
            )
        }
    }

    /**
     * Generates full teams containing exactly [teamSize] players each (e.g. 6 players per team).
     *
     * Any leftover players (`activePlayers.size % teamSize`) are returned in
     * [TeamDrawResult.benchPlayers]. When [balanceByPosition] is true, bench players are drawn
     * from the most covered roles first so scarce positions stay on the court.
     */
    fun generateTeamsBySize(
        players: List<Player>,
        teamSize: Int,
        balanceByPosition: Boolean = true,
        random: Random = Random.Default
    ): TeamDrawResult {
        val activePlayers = players.filter { it.isActive }
        if (activePlayers.isEmpty() || teamSize < 1) {
            return TeamDrawResult()
        }

        val fullTeamCount = activePlayers.size / teamSize
        if (fullTeamCount == 0) {
            return TeamDrawResult(
                teams = emptyList(),
                benchPlayers = activePlayers.sortedByPositionAndName()
            )
        }

        val leftoverCount = activePlayers.size % teamSize
        val selectedPlayers: List<Player>
        val benchPlayers: List<Player>

        if (leftoverCount == 0) {
            selectedPlayers = activePlayers
            benchPlayers = emptyList()
        } else if (balanceByPosition) {
            val remaining = activePlayers.shuffled(random).toMutableList()
            val bench = mutableListOf<Player>()

            repeat(leftoverCount) {
                val roleSupply = mutableMapOf<PlayerPosition, Int>()
                remaining.forEach { player ->
                    player.sortedPositions.forEach { role ->
                        roleSupply[role] = (roleSupply[role] ?: 0) + 1
                    }
                }

                // Bench a player whose scarcest role is the most abundant so unique roles stay on court.
                val chosen = remaining.maxWith(
                    compareBy<Player> { player ->
                        player.sortedPositions.minOf { role -> roleSupply[role] ?: 0 }
                    }.thenBy { player ->
                        player.primaryPosition.priority
                    }.thenBy { player ->
                        -player.sortedPositions.size
                    }
                )
                remaining.remove(chosen)
                bench.add(chosen)
            }

            selectedPlayers = remaining
            benchPlayers = bench.sortedByPositionAndName()
        } else {
            val shuffled = activePlayers.shuffled(random)
            val playingCount = fullTeamCount * teamSize
            selectedPlayers = shuffled.take(playingCount)
            benchPlayers = shuffled.drop(playingCount).sortedByPositionAndName()
        }

        val teams = generateTeams(
            players = selectedPlayers,
            teamCount = fullTeamCount,
            balanceByPosition = balanceByPosition,
            random = random
        )
        return TeamDrawResult(
            teams = teams,
            benchPlayers = benchPlayers
        )
    }

    private fun improveRoleBalanceBySwapping(
        buckets: List<MutableList<Player>>,
        positionCountsPerTeam: List<MutableMap<PlayerPosition, Int>>
    ) {
        fun imbalanceScore(): Int {
            var total = 0
            for (teamCounts in positionCountsPerTeam) {
                for (count in teamCounts.values) {
                    total += count * count
                }
            }
            return total
        }

        fun applyDelta(teamIdx: Int, player: Player, delta: Int) {
            val counts = positionCountsPerTeam[teamIdx]
            for (role in player.sortedPositions) {
                val updated = (counts[role] ?: 0) + delta
                if (updated <= 0) counts.remove(role) else counts[role] = updated
            }
        }

        var improved = true
        var iterations = 0
        while (improved && iterations < 50) {
            improved = false
            iterations++
            val currentScore = imbalanceScore()

            outer@ for (i in 0 until buckets.size) {
                for (j in i + 1 until buckets.size) {
                    for (aIdx in buckets[i].indices) {
                        for (bIdx in buckets[j].indices) {
                            val a = buckets[i][aIdx]
                            val b = buckets[j][bIdx]

                            applyDelta(i, a, -1)
                            applyDelta(i, b, +1)
                            applyDelta(j, b, -1)
                            applyDelta(j, a, +1)

                            val newScore = imbalanceScore()
                            if (newScore < currentScore) {
                                buckets[i][aIdx] = b
                                buckets[j][bIdx] = a
                                improved = true
                                break@outer
                            } else {
                                // Revert swap
                                applyDelta(i, b, -1)
                                applyDelta(i, a, +1)
                                applyDelta(j, a, -1)
                                applyDelta(j, b, +1)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun List<Player>.sortedByPositionAndName(): List<Player> =
        sortedWith(
            compareBy<Player> { it.primaryPosition.priority }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        )

    /**
     * A 12-player sample squad covering the updated roles, including dual-role players.
     */
    fun sampleSquad(): List<Player> = listOf(
        Player(name = "Maya Chen", positions = setOf(PlayerPosition.SETTER)),
        Player(name = "Lucas Patel", positions = setOf(PlayerPosition.SETTER)),
        Player(name = "Priya Nair", positions = setOf(PlayerPosition.LIBERO)),
        Player(name = "Sam Rivera", positions = setOf(PlayerPosition.LIBERO)),
        Player(name = "Omar Haddad", positions = setOf(PlayerPosition.BLOCKER)),
        Player(name = "Grace Kim", positions = setOf(PlayerPosition.BLOCKER)),
        Player(name = "Noah Brooks", positions = setOf(PlayerPosition.DEFENSE)),
        Player(name = "Sofia Rossi", positions = setOf(PlayerPosition.DEFENSE)),
        Player(name = "Liam O'Connor", positions = setOf(PlayerPosition.SPIKE, PlayerPosition.SERVER)),
        Player(name = "Ava Mensah", positions = setOf(PlayerPosition.SPIKE)),
        Player(name = "Mateo Silva", positions = setOf(PlayerPosition.ALL_ROUNDER, PlayerPosition.BLOCKER)),
        Player(name = "Chloe Dubois", positions = setOf(PlayerPosition.ALL_ROUNDER, PlayerPosition.DEFENSE))
    )
}
