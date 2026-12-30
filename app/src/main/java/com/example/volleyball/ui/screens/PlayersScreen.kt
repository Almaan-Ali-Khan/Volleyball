package com.example.volleyball.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.volleyball.R
import com.example.volleyball.domain.TeamGenerator
import com.example.volleyball.model.Player
import com.example.volleyball.model.PlayerPosition
import com.example.volleyball.ui.VolleyballUiState
import com.example.volleyball.ui.components.EditPlayerDialog
import com.example.volleyball.ui.components.PositionBadge
import com.example.volleyball.ui.components.PositionChecklistForm
import com.example.volleyball.ui.components.PositionCountChip
import com.example.volleyball.ui.components.PositionTagChip
import com.example.volleyball.ui.theme.CourtNavy
import com.example.volleyball.ui.theme.CourtNavyLight
import com.example.volleyball.ui.theme.VolleyballTheme

@Composable
fun PlayersScreen(
    state: VolleyballUiState,
    onAddPlayer: (name: String, positions: Set<PlayerPosition>) -> Boolean,
    onUpdatePlayer: (id: String, name: String, positions: Set<PlayerPosition>) -> Unit,
    onToggleActive: (id: String) -> Unit,
    onDeletePlayer: (Player) -> Unit,
    onFilterSelected: (PlayerPosition?) -> Unit,
    onLoadSampleSquad: () -> Unit,
    onGoToTeams: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingPlayer by remember { mutableStateOf<Player?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "roster_banner") {
            RosterSummaryBanner(
                activeCount = state.activePlayers.size,
                totalCount = state.players.size,
                positionCounts = state.positionCounts,
                canGenerate = state.canGenerateTeams,
                onGoToTeams = onGoToTeams
            )
        }

        item(key = "register_card") {
            RegisterPlayerCard(
                onRegister = { name, positions ->
                    val added = onAddPlayer(name, positions)
                    if (added && state.positionFilter != null && state.positionFilter !in positions) {
                        onFilterSelected(null)
                    }
                    added
                }
            )
        }

        if (state.players.isNotEmpty()) {
            item(key = "filter_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Registered Roster",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${state.filteredPlayers.size} shown",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    PositionFilterRow(
                        players = state.players,
                        selectedFilter = state.positionFilter,
                        onFilterSelected = onFilterSelected
                    )
                }
            }
        }

        if (state.players.isEmpty()) {
            item(key = "empty_roster") {
                EmptyRosterCard(onLoadSampleSquad = onLoadSampleSquad)
            }
        } else if (state.filteredPlayers.isEmpty()) {
            item(key = "empty_filter") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No ${state.positionFilter?.displayName ?: "matching"} players yet",
                            style = MaterialTheme.typography.titleSmall
                        )
                        OutlinedButton(onClick = { onFilterSelected(null) }) {
                            Text("Show all players")
                        }
                    }
                }
            }
        } else {
            items(
                items = state.filteredPlayers,
                key = { it.id }
            ) { player ->
                PlayerRowCard(
                    player = player,
                    onToggleActive = { onToggleActive(player.id) },
                    onEdit = { editingPlayer = player },
                    onDelete = { onDeletePlayer(player) },
                    modifier = Modifier.animateItem()
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    editingPlayer?.let { target ->
        EditPlayerDialog(
            player = target,
            onDismiss = { editingPlayer = null },
            onSave = { name, positions ->
                onUpdatePlayer(target.id, name, positions)
                editingPlayer = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RosterSummaryBanner(
    activeCount: Int,
    totalCount: Int,
    positionCounts: Map<PlayerPosition, Int>,
    canGenerate: Boolean,
    onGoToTeams: () -> Unit
) {
    val gradient = Brush.linearGradient(
        colors = listOf(Color(0xFF0A324F), CourtNavy, CourtNavyLight)
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
        ) {
            // Subtle decorative court arcs & center line motif
            Canvas(modifier = Modifier.matchParentSize()) {
                val lineColor = Color.White.copy(alpha = 0.08f)
                drawCircle(
                    color = lineColor,
                    radius = size.height * 0.85f,
                    center = Offset(size.width * 0.96f, size.height * 0.1f),
                    style = Stroke(width = 3f)
                )
                drawCircle(
                    color = lineColor,
                    radius = size.height * 0.55f,
                    center = Offset(size.width * 0.96f, size.height * 0.1f),
                    style = Stroke(width = 2f)
                )
                drawLine(
                    color = lineColor,
                    start = Offset(0f, size.height * 0.72f),
                    end = Offset(size.width, size.height * 0.72f),
                    strokeWidth = 2f
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_volleyball),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "$activeCount Active Players",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = when {
                                    totalCount == 0 -> "Add players to build your squad"
                                    totalCount == activeCount -> "$totalCount registered · All ready"
                                    else -> "${totalCount - activeCount} sitting out · $totalCount total"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    if (canGenerate) {
                        Surface(
                            onClick = onGoToTeams,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_shuffle),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Draw",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondary
                                )
                            }
                        }
                    }
                }

                if (positionCounts.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlayerPosition.entries
                            .filter { (positionCounts[it] ?: 0) > 0 }
                            .forEach { position ->
                                PositionCountChip(
                                    position = position,
                                    count = positionCounts[position] ?: 0,
                                    onDarkBackground = true
                                )
                            }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegisterPlayerCard(
    onRegister: (name: String, positions: Set<PlayerPosition>) -> Boolean
) {
    var name by remember { mutableStateOf("") }
    var selectedPositions by remember { mutableStateOf(setOf(PlayerPosition.SETTER)) }
    var nameError by remember { mutableStateOf(false) }
    var roleError by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val submit = {
        val cleanName = name.trim()
        nameError = cleanName.isEmpty()
        roleError = selectedPositions.isEmpty()
        if (!nameError && !roleError && onRegister(cleanName, selectedPositions)) {
            name = ""
            focusManager.clearFocus()
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_person_add),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Text(
                    text = "Register Player",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (nameError && it.isNotBlank()) nameError = false
                },
                label = { Text("Player name") },
                placeholder = { Text("e.g., Alex Morgan") },
                singleLine = true,
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("Enter a player name to register") }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select roles (checklist)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (roleError) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = if (selectedPositions.isEmpty()) {
                                "Pick 1+"
                            } else {
                                "${selectedPositions.size} checked"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (roleError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                PositionChecklistForm(
                    selectedPositions = selectedPositions,
                    onTogglePosition = { role ->
                        selectedPositions = if (role in selectedPositions) {
                            selectedPositions - role
                        } else {
                            selectedPositions + role
                        }
                        if (roleError && selectedPositions.isNotEmpty()) roleError = false
                    }
                )

                if (roleError) {
                    Text(
                        text = "Please check at least one role for this player",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Button(
                onClick = submit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_person_add),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val buttonLabel = when (selectedPositions.size) {
                    0 -> "Register Player"
                    1 -> "Register as ${selectedPositions.first().displayName}"
                    else -> "Register (${selectedPositions.size} roles)"
                }
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun PositionFilterRow(
    players: List<Player>,
    selectedFilter: PlayerPosition?,
    onFilterSelected: (PlayerPosition?) -> Unit
) {
    val counts = remember(players) {
        players
            .flatMap { it.sortedPositions }
            .groupingBy { it }
            .eachCount()
    }
    val darkTheme = isSystemInDarkTheme()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedFilter == null,
            onClick = { onFilterSelected(null) },
            label = { Text("All (${players.size})") },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        )
        PlayerPosition.entries
            .filter { (counts[it] ?: 0) > 0 || it == selectedFilter }
            .forEach { position ->
                val count = counts[position] ?: 0
                FilterChip(
                    selected = selectedFilter == position,
                    onClick = { onFilterSelected(position) },
                    label = { Text("${position.displayName} ($count)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = position.badgeColor.copy(alpha = if (darkTheme) 0.24f else 0.14f),
                        selectedLabelColor = position.contentColor(darkTheme)
                    )
                )
            }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerRowCard(
    player: Player,
    onToggleActive: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val darkTheme = isSystemInDarkTheme()
    val contentAlpha = if (player.isActive) 1f else 0.55f
    val activeGreen = if (darkTheme) Color(0xFF6EE7B7) else Color(0xFF0F6B33)
    val statusBg by animateColorAsState(
        targetValue = if (player.isActive) {
            Color(0xFF15803D).copy(alpha = if (darkTheme) 0.24f else 0.12f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        label = "activeStatusBg"
    )
    val statusFg by animateColorAsState(
        targetValue = if (player.isActive) {
            activeGreen
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "activeStatusFg"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (player.isActive) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 11.dp, bottom = 11.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PositionBadge(
                position = player.primaryPosition,
                enabled = player.isActive,
                modifier = Modifier.alpha(contentAlpha)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(contentAlpha),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    player.sortedPositions.forEach { role ->
                        PositionTagChip(position = role, enabled = player.isActive)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = statusBg,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleActive)
            ) {
                Box(
                    modifier = Modifier.size(width = 48.dp, height = 38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (player.isActive) "In" else "Out",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg
                    )
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = "Edit ${player.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = "Delete ${player.name}",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyRosterCard(
    onLoadSampleSquad: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_players),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = "Your court is empty",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Check one or more roles above to register players, or load a ready-made 12-player squad.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onLoadSampleSquad,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Load Sample Squad (12)")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PlayersScreenPreview() {
    VolleyballTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PlayersScreen(
                state = VolleyballUiState(players = TeamGenerator.sampleSquad()),
                onAddPlayer = { _, _ -> true },
                onUpdatePlayer = { _, _, _ -> },
                onToggleActive = {},
                onDeletePlayer = {},
                onFilterSelected = {},
                onLoadSampleSquad = {},
                onGoToTeams = {}
            )
        }
    }
}
