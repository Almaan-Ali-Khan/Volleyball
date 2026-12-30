package com.example.volleyball

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.volleyball.data.PlayerRepository
import com.example.volleyball.model.formatForShare
import com.example.volleyball.ui.VolleyballViewModel
import com.example.volleyball.ui.screens.PlayersScreen
import com.example.volleyball.ui.screens.TeamsScreen
import com.example.volleyball.ui.theme.VolleyballTheme
import kotlinx.coroutines.launch

private enum class AppTab(val label: String, val iconRes: Int) {
    PLAYERS("Players", R.drawable.ic_players),
    TEAMS("Teams", R.drawable.ic_teams)
}

class MainActivity : ComponentActivity() {

    private val viewModel: VolleyballViewModel by viewModels {
        VolleyballViewModel.Factory(PlayerRepository(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VolleyballTheme {
                VolleyballApp(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VolleyballApp(viewModel: VolleyballViewModel) {
    val state by viewModel.uiState.collectAsState()
    var currentTab by remember { mutableStateOf(AppTab.PLAYERS) }
    var showClearDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val shareLineups = {
        if (state.generatedTeams.isNotEmpty()) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Volleyball Teams")
                putExtra(
                    Intent.EXTRA_TEXT,
                    state.generatedTeams.formatForShare(
                        balanceByPosition = state.balanceByPosition,
                        benchPlayers = state.benchPlayers
                    )
                )
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share volleyball lineups"))
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_volleyball),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = if (currentTab == AppTab.PLAYERS) "Volleyball Roster" else "Team Draw",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                actions = {
                    if (currentTab == AppTab.PLAYERS) {
                        if (state.players.isNotEmpty()) {
                            TextButton(onClick = { showClearDialog = true }) {
                                Text(
                                    text = "Clear",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        } else {
                            TextButton(onClick = {
                                viewModel.loadSampleSquad()
                                scope.launch {
                                    snackbarHostState.showSnackbar("Loaded 12 sample players")
                                }
                            }) {
                                Text("Sample")
                            }
                        }
                    } else if (state.generatedTeams.isNotEmpty()) {
                        IconButton(onClick = shareLineups) {
                            Icon(
                                painter = painterResource(R.drawable.ic_share),
                                contentDescription = "Share teams",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = {
                            if (tab == AppTab.PLAYERS && state.activePlayers.isNotEmpty()) {
                                BadgedBox(
                                    badge = {
                                        Badge {
                                            Text(state.activePlayers.size.toString())
                                        }
                                    }
                                ) {
                                    Icon(
                                        painter = painterResource(tab.iconRes),
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            } else if (tab == AppTab.TEAMS && state.generatedTeams.isNotEmpty()) {
                                BadgedBox(
                                    badge = {
                                        Badge {
                                            Text(state.generatedTeams.size.toString())
                                        }
                                    }
                                ) {
                                    Icon(
                                        painter = painterResource(tab.iconRes),
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    painter = painterResource(tab.iconRes),
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Crossfade(
            targetState = currentTab,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            label = "tabCrossfade"
        ) { tab ->
            when (tab) {
                AppTab.PLAYERS -> {
                    PlayersScreen(
                        state = state,
                        onAddPlayer = { name, positions ->
                            val added = viewModel.addPlayer(name, positions)
                            if (added) {
                                val rolesLabel = positions
                                    .sortedBy { it.priority }
                                    .joinToString(", ") { it.displayName }
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(
                                        message = "Added ${name.trim()} ($rolesLabel)",
                                        duration = SnackbarDuration.Short
                                    )
                                }
                            }
                            added
                        },
                        onUpdatePlayer = { id, name, positions ->
                            viewModel.updatePlayer(id, name, positions)
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar("Updated $name")
                            }
                        },
                        onToggleActive = { id ->
                            viewModel.togglePlayerActive(id)
                        },
                        onDeletePlayer = { player ->
                            val removed = viewModel.removePlayer(player.id)
                            if (removed != null) {
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Removed ${removed.name}",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.restorePlayer(removed)
                                    }
                                }
                            }
                        },
                        onFilterSelected = { viewModel.setPositionFilter(it) },
                        onLoadSampleSquad = {
                            viewModel.loadSampleSquad()
                            scope.launch {
                                snackbarHostState.showSnackbar("Loaded 12 sample players")
                            }
                        },
                        onGoToTeams = {
                            if (state.generatedTeams.isEmpty() && state.canGenerateTeams) {
                                viewModel.generateTeams()
                            }
                            currentTab = AppTab.TEAMS
                        }
                    )
                }

                AppTab.TEAMS -> {
                    TeamsScreen(
                        state = state,
                        onSplitModeChanged = { viewModel.setSplitMode(it) },
                        onTeamCountChanged = { viewModel.setTeamCount(it) },
                        onTeamSizeChanged = { viewModel.setTeamSize(it) },
                        onBalanceModeChanged = { viewModel.setBalanceByPosition(it) },
                        onGenerateTeams = { viewModel.generateTeams() },
                        onShareTeams = shareLineups,
                        onGoToPlayers = { currentTab = AppTab.PLAYERS }
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear all players?") },
            text = {
                Text("This will remove all ${state.players.size} registered players and any generated teams.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllPlayers()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
