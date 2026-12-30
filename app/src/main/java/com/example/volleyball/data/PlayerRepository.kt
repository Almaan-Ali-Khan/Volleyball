package com.example.volleyball.data

import android.content.Context
import androidx.core.content.edit
import com.example.volleyball.model.Player
import com.example.volleyball.model.PlayerPosition
import com.example.volleyball.model.SplitMode
import com.example.volleyball.model.Team
import com.example.volleyball.model.TeamDrawResult
import org.json.JSONArray
import org.json.JSONObject

class PlayerRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun loadPlayers(): List<Player> {
        val raw = prefs.getString(KEY_PLAYERS, null) ?: return emptyList()
        return parsePlayersJson(raw)
    }

    fun savePlayers(players: List<Player>) {
        prefs.edit {
            putString(KEY_PLAYERS, playersToJson(players).toString())
        }
    }

    fun loadTeamCount(): Int = prefs.getInt(KEY_TEAM_COUNT, 2).coerceIn(2, 5)

    fun saveTeamCount(teamCount: Int) {
        prefs.edit {
            putInt(KEY_TEAM_COUNT, teamCount.coerceIn(2, 5))
        }
    }

    fun loadSplitMode(): SplitMode {
        val raw = prefs.getString(KEY_SPLIT_MODE, null)
        return SplitMode.entries.firstOrNull { it.name == raw } ?: SplitMode.BY_TEAM_COUNT
    }

    fun saveSplitMode(mode: SplitMode) {
        prefs.edit {
            putString(KEY_SPLIT_MODE, mode.name)
        }
    }

    fun loadTeamSize(): Int = prefs.getInt(KEY_TEAM_SIZE, 6).coerceIn(4, 8)

    fun saveTeamSize(teamSize: Int) {
        prefs.edit {
            putInt(KEY_TEAM_SIZE, teamSize.coerceIn(4, 8))
        }
    }

    fun loadBalanceByPosition(): Boolean = prefs.getBoolean(KEY_BALANCE_MODE, true)

    fun saveBalanceByPosition(balance: Boolean) {
        prefs.edit {
            putBoolean(KEY_BALANCE_MODE, balance)
        }
    }

    fun loadLastDraw(): TeamDrawResult {
        val raw = prefs.getString(KEY_LAST_DRAW, null) ?: return TeamDrawResult()
        return try {
            val root = JSONObject(raw)
            val teamsArray = root.optJSONArray(FIELD_TEAMS) ?: JSONArray()
            val teams = buildList(teamsArray.length()) {
                for (i in 0 until teamsArray.length()) {
                    val obj = teamsArray.getJSONObject(i)
                    val number = obj.optInt(FIELD_TEAM_NUMBER, i + 1)
                    val name = obj.optString(FIELD_NAME, "Team $number")
                    val membersJson = obj.optJSONArray(FIELD_TEAM_PLAYERS) ?: JSONArray()
                    val members = parsePlayersArray(membersJson)
                    if (members.isNotEmpty()) {
                        add(Team(number = number, name = name, players = members))
                    }
                }
            }
            val benchJson = root.optJSONArray(FIELD_BENCH_PLAYERS) ?: JSONArray()
            TeamDrawResult(teams = teams, benchPlayers = parsePlayersArray(benchJson))
        } catch (_: Exception) {
            TeamDrawResult()
        }
    }

    fun saveLastDraw(teams: List<Team>, benchPlayers: List<Player>) {
        if (teams.isEmpty() && benchPlayers.isEmpty()) {
            prefs.edit { remove(KEY_LAST_DRAW) }
            return
        }
        val teamsArray = JSONArray()
        teams.forEach { team ->
            teamsArray.put(
                JSONObject()
                    .put(FIELD_TEAM_NUMBER, team.number)
                    .put(FIELD_NAME, team.name)
                    .put(FIELD_TEAM_PLAYERS, playersToJson(team.players))
            )
        }
        val root = JSONObject()
            .put(FIELD_TEAMS, teamsArray)
            .put(FIELD_BENCH_PLAYERS, playersToJson(benchPlayers))
        prefs.edit {
            putString(KEY_LAST_DRAW, root.toString())
        }
    }

    private fun playersToJson(players: List<Player>): JSONArray {
        val array = JSONArray()
        players.forEach { player ->
            val positionsArray = JSONArray()
            player.sortedPositions.forEach { positionsArray.put(it.name) }
            array.put(
                JSONObject()
                    .put(FIELD_ID, player.id)
                    .put(FIELD_NAME, player.name)
                    .put(FIELD_POSITIONS, positionsArray)
                    .put(FIELD_ACTIVE, player.isActive)
            )
        }
        return array
    }

    private fun parsePlayersJson(raw: String): List<Player> = try {
        parsePlayersArray(JSONArray(raw))
    } catch (_: Exception) {
        emptyList()
    }

    private fun parsePlayersArray(array: JSONArray): List<Player> = buildList(array.length()) {
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val id = obj.optString(FIELD_ID)
            val name = obj.optString(FIELD_NAME)
            if (id.isNotBlank() && name.isNotBlank()) {
                val parsedPositions = parsePositions(obj)
                add(
                    Player(
                        id = id,
                        name = name,
                        positions = parsedPositions,
                        isActive = obj.optBoolean(FIELD_ACTIVE, true)
                    )
                )
            }
        }
    }

    private fun parsePositions(obj: JSONObject): Set<PlayerPosition> {
        val array = obj.optJSONArray(FIELD_POSITIONS)
        if (array != null && array.length() > 0) {
            val set = buildSet {
                for (j in 0 until array.length()) {
                    add(PlayerPosition.fromName(array.optString(j)))
                }
            }
            if (set.isNotEmpty()) return set
        }
        // Backward compatibility with legacy single-role saves
        val legacySingle = obj.optString(FIELD_LEGACY_POSITION)
        if (legacySingle.isNotBlank()) {
            return setOf(PlayerPosition.fromName(legacySingle))
        }
        return setOf(PlayerPosition.ALL_ROUNDER)
    }

    companion object {
        private const val PREFS_NAME = "volleyball_prefs"
        private const val KEY_PLAYERS = "players_json"
        private const val KEY_TEAM_COUNT = "team_count"
        private const val KEY_SPLIT_MODE = "split_mode"
        private const val KEY_TEAM_SIZE = "team_size"
        private const val KEY_BALANCE_MODE = "balance_by_position"
        private const val KEY_LAST_DRAW = "last_draw_json"

        private const val FIELD_ID = "id"
        private const val FIELD_NAME = "name"
        private const val FIELD_POSITIONS = "positions"
        private const val FIELD_LEGACY_POSITION = "position"
        private const val FIELD_ACTIVE = "is_active"
        private const val FIELD_TEAMS = "teams"
        private const val FIELD_TEAM_NUMBER = "number"
        private const val FIELD_TEAM_PLAYERS = "players"
        private const val FIELD_BENCH_PLAYERS = "bench_players"
    }
}
