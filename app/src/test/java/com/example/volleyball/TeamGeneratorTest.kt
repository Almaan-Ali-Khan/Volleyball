package com.example.volleyball

import com.example.volleyball.domain.TeamGenerator
import com.example.volleyball.model.Player
import com.example.volleyball.model.PlayerPosition
import com.example.volleyball.model.formatForShare
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TeamGeneratorTest {

    @Test
    fun playerPosition_replacesWallWithBlockerAndRemovesSmasher() {
        val names = PlayerPosition.entries.map { it.name }
        assertTrue(PlayerPosition.BLOCKER.name in names)
        assertFalse("WALL" in names)
        assertFalse("SMASHER" in names)

        // Legacy saved values map safely
        assertEquals(PlayerPosition.BLOCKER, PlayerPosition.fromName("WALL"))
        assertEquals(PlayerPosition.SPIKE, PlayerPosition.fromName("SMASHER"))
    }

    @Test
    fun balancedDraw_sixVsSix_splitsEveryCoreRoleEvenly() {
        val squad = listOf(
            Player(name = "S1", position = PlayerPosition.SETTER),
            Player(name = "S2", position = PlayerPosition.SETTER),
            Player(name = "L1", position = PlayerPosition.LIBERO),
            Player(name = "L2", position = PlayerPosition.LIBERO),
            Player(name = "B1", position = PlayerPosition.BLOCKER),
            Player(name = "B2", position = PlayerPosition.BLOCKER),
            Player(name = "D1", position = PlayerPosition.DEFENSE),
            Player(name = "D2", position = PlayerPosition.DEFENSE),
            Player(name = "SP1", position = PlayerPosition.SPIKE),
            Player(name = "SP2", position = PlayerPosition.SPIKE),
            Player(name = "AR1", position = PlayerPosition.ALL_ROUNDER),
            Player(name = "AR2", position = PlayerPosition.ALL_ROUNDER)
        )
        val teams = TeamGenerator.generateTeams(
            players = squad,
            teamCount = 2,
            balanceByPosition = true,
            random = Random(123)
        )

        assertEquals(2, teams.size)
        assertEquals(6, teams[0].players.size)
        assertEquals(6, teams[1].players.size)

        val corePositions = listOf(
            PlayerPosition.SETTER,
            PlayerPosition.LIBERO,
            PlayerPosition.BLOCKER,
            PlayerPosition.DEFENSE,
            PlayerPosition.SPIKE,
            PlayerPosition.ALL_ROUNDER
        )
        for (team in teams) {
            for (position in corePositions) {
                assertEquals(
                    "Expected 1 ${position.displayName} in ${team.name}",
                    1,
                    team.positionCounts[position]
                )
            }
        }
    }

    @Test
    fun balancedDraw_multiRolePlayers_assignedOnceAndCountedForAllRoles() {
        val players = listOf(
            Player(name = "Pure Setter", position = PlayerPosition.SETTER),
            Player(name = "Setter+Blocker", positions = setOf(PlayerPosition.SETTER, PlayerPosition.BLOCKER)),
            Player(name = "Pure Blocker", position = PlayerPosition.BLOCKER),
            Player(name = "Libero+Defense", positions = setOf(PlayerPosition.LIBERO, PlayerPosition.DEFENSE))
        )

        val teams = TeamGenerator.generateTeams(
            players = players,
            teamCount = 2,
            balanceByPosition = true,
            random = Random(11)
        )

        assertEquals(2, teams.size)
        val assignedIds = teams.flatMap { it.players }.map { it.id }
        assertEquals(players.size, assignedIds.size)
        assertEquals(players.size, assignedIds.toSet().size)

        // Both teams should end up with a Setter and a Blocker covered
        for (team in teams) {
            assertTrue("Expected Setter in ${team.name}", (team.positionCounts[PlayerPosition.SETTER] ?: 0) >= 1)
            assertTrue("Expected Blocker in ${team.name}", (team.positionCounts[PlayerPosition.BLOCKER] ?: 0) >= 1)
        }
    }

    @Test
    fun balancedDraw_unevenCountsAndThreeTeams_keepsSizesWithinOne() {
        val players = listOf(
            Player(name = "P1", position = PlayerPosition.SETTER),
            Player(name = "P2", position = PlayerPosition.SETTER),
            Player(name = "P3", position = PlayerPosition.SETTER),
            Player(name = "P4", position = PlayerPosition.SETTER),
            Player(name = "P5", position = PlayerPosition.LIBERO),
            Player(name = "P6", position = PlayerPosition.LIBERO),
            Player(name = "P7", position = PlayerPosition.BLOCKER),
            Player(name = "P8", position = PlayerPosition.BLOCKER),
            Player(name = "P9", position = PlayerPosition.DEFENSE),
            Player(name = "P10", position = PlayerPosition.SPIKE),
            Player(name = "P11", position = PlayerPosition.SERVER)
        )

        val teams = TeamGenerator.generateTeams(
            players = players,
            teamCount = 3,
            balanceByPosition = true,
            random = Random(7)
        )

        assertEquals(3, teams.size)
        assertEquals(players.size, teams.sumOf { it.players.size })

        val sizes = teams.map { it.players.size }
        assertTrue("Team sizes should differ by at most 1: $sizes", sizes.max() - sizes.min() <= 1)
    }

    @Test
    fun generateTeams_excludesInactivePlayers() {
        val players = listOf(
            Player(name = "Active 1", position = PlayerPosition.SETTER, isActive = true),
            Player(name = "Active 2", position = PlayerPosition.LIBERO, isActive = true),
            Player(name = "Benched", position = PlayerPosition.BLOCKER, isActive = false)
        )

        val teams = TeamGenerator.generateTeams(players, teamCount = 2, random = Random(1))
        val assignedNames = teams.flatMap { it.players }.map { it.name }.toSet()

        assertEquals(setOf("Active 1", "Active 2"), assignedNames)
    }

    @Test
    fun generateTeams_clampsTeamCountToActivePlayerCount() {
        val players = listOf(
            Player(name = "A", position = PlayerPosition.SETTER),
            Player(name = "B", position = PlayerPosition.BLOCKER)
        )

        val teams = TeamGenerator.generateTeams(players, teamCount = 5, random = Random(9))
        assertEquals(2, teams.size)
        assertEquals(1, teams[0].players.size)
        assertEquals(1, teams[1].players.size)
    }

    @Test
    fun generateTeams_emptyInput_returnsEmptyList() {
        val teams = TeamGenerator.generateTeams(emptyList(), teamCount = 2)
        assertTrue(teams.isEmpty())
    }

    @Test
    fun pureRandomDraw_preservesAllPlayersAndBalancesSizes() {
        val squad = TeamGenerator.sampleSquad()
        val teams = TeamGenerator.generateTeams(
            players = squad,
            teamCount = 3,
            balanceByPosition = false,
            random = Random(99)
        )

        assertEquals(3, teams.size)
        val assignedIds = teams.flatMap { it.players }.map { it.id }.toSet()
        assertEquals(squad.map { it.id }.toSet(), assignedIds)
        teams.forEach { assertEquals(4, it.players.size) }
    }

    @Test
    fun generateTeams_differentSeedsProduceVariedAssignments() {
        val squad = TeamGenerator.sampleSquad()
        val distinctLineups = (1..20).map { seed ->
            TeamGenerator.generateTeams(
                players = squad,
                teamCount = 2,
                balanceByPosition = true,
                random = Random(seed)
            )[0].players.map { it.name }.toSet()
        }.toSet()

        assertTrue("Expected randomized lineups across seeds", distinctLineups.size > 1)
    }

    @Test
    fun generateTeamsBySize_twelvePlayers_createsTwoBalancedTeamsOfSix() {
        val squad = TeamGenerator.sampleSquad()
        val result = TeamGenerator.generateTeamsBySize(
            players = squad,
            teamSize = 6,
            balanceByPosition = true,
            random = Random(42)
        )

        assertEquals(2, result.teams.size)
        assertTrue(result.benchPlayers.isEmpty())
        result.teams.forEach { assertEquals(6, it.players.size) }
        for (team in result.teams) {
            assertEquals(1, team.positionCounts[PlayerPosition.SETTER])
            assertEquals(1, team.positionCounts[PlayerPosition.LIBERO])
            assertTrue((team.positionCounts[PlayerPosition.BLOCKER] ?: 0) >= 1)
        }
    }

    @Test
    fun generateTeamsBySize_fourteenPlayers_keepsTeamsOfSixAndAssignsTwoBench() {
        val squad = TeamGenerator.sampleSquad() + listOf(
            Player(name = "Extra Spike 1", position = PlayerPosition.SPIKE),
            Player(name = "Extra Spike 2", position = PlayerPosition.SPIKE)
        )
        val result = TeamGenerator.generateTeamsBySize(
            players = squad,
            teamSize = 6,
            balanceByPosition = true,
            random = Random(12)
        )

        assertEquals(2, result.teams.size)
        assertEquals(2, result.benchPlayers.size)
        result.teams.forEach { assertEquals(6, it.players.size) }
        // Scarce positions remain on court; extras come from the most abundant role (SPIKE)
        assertTrue(result.benchPlayers.all { it.hasPosition(PlayerPosition.SPIKE) })
    }

    @Test
    fun generateTeamsBySize_fewerThanSixPlayers_placesAllOnBench() {
        val players = TeamGenerator.sampleSquad().take(4)
        val result = TeamGenerator.generateTeamsBySize(players, teamSize = 6, random = Random(3))

        assertTrue(result.teams.isEmpty())
        assertEquals(4, result.benchPlayers.size)
    }

    @Test
    fun formatForShare_includesMultipleRolesAndBenchPlayers() {
        val squad = TeamGenerator.sampleSquad() + Player(
            name = "Kai Tanaka",
            positions = setOf(PlayerPosition.DEFENSE, PlayerPosition.SERVER)
        )
        val result = TeamGenerator.generateTeamsBySize(squad, teamSize = 6, random = Random(5))
        val text = result.teams.formatForShare(
            balanceByPosition = true,
            benchPlayers = result.benchPlayers
        )

        assertTrue(text.contains("Team A"))
        assertTrue(text.contains("Team B"))
        assertTrue(text.contains("Blocker"))
        assertTrue(text.contains("Bench / Subs (1 player)"))
        assertTrue(text.contains("Spike, Server"))
    }
}
