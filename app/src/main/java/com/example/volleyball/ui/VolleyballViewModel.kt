package com.example.volleyball.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.volleyball.data.PlayerRepository
import com.example.volleyball.domain.TeamGenerator
import com.example.volleyball.model.Player
import com.example.volleyball.model.PlayerPosition
import com.example.volleyball.model.SplitMode
import com.example.volleyball.model.Team
import com.example.volleyball.model.TeamDrawResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class VolleyballUiState(
    val players: List<Player> = emptyList(),
    val positionFilter: PlayerPosition? = null,
    val splitMode: SplitMode = SplitMode.BY_TEAM_COUNT,
    val teamCount: Int = 2,
    val teamSize: Int = 6,
    val balanceByPosition: Boolean = true,
    val generatedTeams: List<Team> = emptyList(),
    val benchPlayers: List<Player> = emptyList(),
    val drawGeneration: Int = 0
) {
    val activePlayers: List<Player>
        get() = players.filter { it.isActive }

    val filteredPlayers: List<Player>
        get() = if (positionFilter == null) {
            players
        } else {
            players.filter { it.hasPosition(positionFilter) }
        }

    val positionCounts: Map<PlayerPosition, Int>
        get() = activePlayers
            .flatMap { it.sortedPositions }
            .groupingBy { it }
            .eachCount()

    val canGenerateTeams: Boolean
        get() = when (splitMode) {
            SplitMode.BY_TEAM_COUNT -> activePlayers.size >= 2
            SplitMode.BY_TEAM_SIZE -> activePlayers.size >= teamSize
        }
}

class VolleyballViewModel(
    private val repository: PlayerRepository
) : ViewModel() {

    private val initialDraw = repository.loadLastDraw()

    private val _uiState = MutableStateFlow(
        VolleyballUiState(
            players = repository.loadPlayers(),
            splitMode = repository.loadSplitMode(),
            teamCount = repository.loadTeamCount(),
            teamSize = repository.loadTeamSize(),
            balanceByPosition = repository.loadBalanceByPosition(),
            generatedTeams = initialDraw.teams,
            benchPlayers = initialDraw.benchPlayers
        )
    )
    val uiState: StateFlow<VolleyballUiState> = _uiState.asStateFlow()

    fun addPlayer(rawName: String, positions: Set<PlayerPosition>): Boolean {
        val cleanName = rawName.trim()
        if (cleanName.isEmpty() || positions.isEmpty()) return false

        val newPlayer = Player(
            name = cleanName,
            positions = positions,
            isActive = true
        )
        _uiState.update { state ->
            val updated = listOf(newPlayer) + state.players
            repository.savePlayers(updated)
            state.copy(players = updated)
        }
        return true
    }

    fun updatePlayer(playerId: String, rawName: String, positions: Set<PlayerPosition>): Boolean {
        val cleanName = rawName.trim()
        if (cleanName.isEmpty() || positions.isEmpty()) return false

        _uiState.update { state ->
            val updated = state.players.map { player ->
                if (player.id == playerId) {
                    player.copy(name = cleanName, positions = positions)
                } else {
                    player
                }
            }
            repository.savePlayers(updated)

            val updatedTeams = state.generatedTeams.map { team ->
                team.copy(
                    players = team.players.map { member ->
                        if (member.id == playerId) {
                            member.copy(name = cleanName, positions = positions)
                        } else {
                            member
                        }
                    }.sortedWith(
                        compareBy<Player> { it.primaryPosition.priority }
                            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                    )
                )
            }
            val updatedBench = state.benchPlayers.map { member ->
                if (member.id == playerId) {
                    member.copy(name = cleanName, positions = positions)
                } else {
                    member
                }
            }
            repository.saveLastDraw(updatedTeams, updatedBench)
            state.copy(
                players = updated,
                generatedTeams = updatedTeams,
                benchPlayers = updatedBench
            )
        }
        return true
    }

    fun togglePlayerActive(playerId: String) {
        _uiState.update { state ->
            val updated = state.players.map { player ->
                if (player.id == playerId) player.copy(isActive = !player.isActive) else player
            }
            repository.savePlayers(updated)
            state.copy(players = updated)
        }
    }

    fun removePlayer(playerId: String): Player? {
        val removed = _uiState.value.players.firstOrNull { it.id == playerId } ?: return null
        _uiState.update { state ->
            val updated = state.players.filterNot { it.id == playerId }
            repository.savePlayers(updated)
            val updatedTeams = state.generatedTeams
                .map { team -> team.copy(players = team.players.filterNot { it.id == playerId }) }
                .filter { it.players.isNotEmpty() }
            val updatedBench = state.benchPlayers.filterNot { it.id == playerId }
            repository.saveLastDraw(updatedTeams, updatedBench)
            state.copy(
                players = updated,
                generatedTeams = updatedTeams,
                benchPlayers = updatedBench
            )
        }
        return removed
    }

    fun restorePlayer(player: Player) {
        _uiState.update { state ->
            if (state.players.any { it.id == player.id }) return@update state
            val updated = listOf(player) + state.players
            repository.savePlayers(updated)
            state.copy(players = updated)
        }
    }

    fun setPositionFilter(position: PlayerPosition?) {
        _uiState.update { state ->
            state.copy(
                positionFilter = if (state.positionFilter == position) null else position
            )
        }
    }

    fun loadSampleSquad() {
        _uiState.update { state ->
            val existingNames = state.players.map { it.name.lowercase() }.toSet()
            val toAdd = TeamGenerator.sampleSquad()
                .filterNot { it.name.lowercase() in existingNames }
            val updated = state.players + toAdd
            repository.savePlayers(updated)
            state.copy(players = updated, positionFilter = null)
        }
    }

    fun clearAllPlayers() {
        _uiState.update { state ->
            repository.savePlayers(emptyList())
            repository.saveLastDraw(emptyList(), emptyList())
            state.copy(
                players = emptyList(),
                positionFilter = null,
                generatedTeams = emptyList(),
                benchPlayers = emptyList()
            )
        }
    }

    fun setSplitMode(mode: SplitMode) {
        repository.saveSplitMode(mode)
        _uiState.update { it.copy(splitMode = mode) }
    }

    fun setTeamCount(count: Int) {
        val clamped = count.coerceIn(2, 5)
        repository.saveTeamCount(clamped)
        _uiState.update { it.copy(teamCount = clamped) }
    }

    fun setTeamSize(size: Int) {
        val clamped = size.coerceIn(4, 8)
        repository.saveTeamSize(clamped)
        _uiState.update { it.copy(teamSize = clamped) }
    }

    fun setBalanceByPosition(balance: Boolean) {
        repository.saveBalanceByPosition(balance)
        _uiState.update { it.copy(balanceByPosition = balance) }
    }

    fun generateTeams() {
        _uiState.update { state ->
            val result = when (state.splitMode) {
                SplitMode.BY_TEAM_COUNT -> {
                    TeamDrawResult(
                        teams = TeamGenerator.generateTeams(
                            players = state.players,
                            teamCount = state.teamCount,
                            balanceByPosition = state.balanceByPosition
                        ),
                        benchPlayers = emptyList()
                    )
                }

                SplitMode.BY_TEAM_SIZE -> {
                    TeamGenerator.generateTeamsBySize(
                        players = state.players,
                        teamSize = state.teamSize,
                        balanceByPosition = state.balanceByPosition
                    )
                }
            }
            repository.saveLastDraw(result.teams, result.benchPlayers)
            state.copy(
                generatedTeams = result.teams,
                benchPlayers = result.benchPlayers,
                drawGeneration = state.drawGeneration + 1
            )
        }
    }

    class Factory(private val repository: PlayerRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(VolleyballViewModel::class.java)) {
                return VolleyballViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
