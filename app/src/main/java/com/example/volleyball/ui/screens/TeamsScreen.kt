package com.example.volleyball.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.volleyball.R
import com.example.volleyball.domain.TeamGenerator
import com.example.volleyball.model.Player
import com.example.volleyball.model.PlayerPosition
import com.example.volleyball.model.SplitMode
import com.example.volleyball.model.Team
import com.example.volleyball.ui.VolleyballUiState
import com.example.volleyball.ui.components.PositionBadge
import com.example.volleyball.ui.components.PositionCountChip
import com.example.volleyball.ui.components.PositionTagChip
import com.example.volleyball.ui.theme.DarkTeamAccentColors
import com.example.volleyball.ui.theme.TeamAccentColors
import com.example.volleyball.ui.theme.VolleyballTheme
import kotlin.random.Random

private enum class LineupViewMode {
    COURT,
    LIST
}

@Composable
fun TeamsScreen(
    state: VolleyballUiState,
    onSplitModeChanged: (SplitMode) -> Unit,
    onTeamCountChanged: (Int) -> Unit,
    onTeamSizeChanged: (Int) -> Unit,
    onBalanceModeChanged: (Boolean) -> Unit,
    onGenerateTeams: () -> Unit,
    onShareTeams: () -> Unit,
    onGoToPlayers: () -> Unit,
    modifier: Modifier = Modifier,
    initialCourtView: Boolean = true
) {
    var viewMode by rememberSaveable {
        mutableStateOf(if (initialCourtView) LineupViewMode.COURT else LineupViewMode.LIST)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "draw_controls") {
            DrawControlsCard(
                activePlayerCount = state.activePlayers.size,
                splitMode = state.splitMode,
                teamCount = state.teamCount,
                teamSize = state.teamSize,
                balanceByPosition = state.balanceByPosition,
                canGenerate = state.canGenerateTeams,
                hasExistingTeams = state.generatedTeams.isNotEmpty(),
                onSplitModeChanged = onSplitModeChanged,
                onTeamCountChanged = onTeamCountChanged,
                onTeamSizeChanged = onTeamSizeChanged,
                onBalanceModeChanged = onBalanceModeChanged,
                onGenerateTeams = onGenerateTeams
            )
        }

        item(key = "teams_content") {
            when {
                !state.canGenerateTeams -> {
                    val requiredCount = if (state.splitMode == SplitMode.BY_TEAM_SIZE) {
                        state.teamSize
                    } else {
                        2
                    }
                    NotEnoughPlayersCard(
                        activeCount = state.activePlayers.size,
                        requiredCount = requiredCount,
                        splitMode = state.splitMode,
                        onGoToPlayers = onGoToPlayers
                    )
                }

                state.generatedTeams.isEmpty() -> {
                    ReadyToDrawCard(
                        activeCount = state.activePlayers.size,
                        splitMode = state.splitMode,
                        teamCount = state.teamCount.coerceAtMost(state.activePlayers.size),
                        teamSize = state.teamSize,
                        positionCounts = state.positionCounts
                    )
                }

                else -> {
                    AnimatedContent(
                        targetState = Triple(state.drawGeneration, state.generatedTeams, viewMode),
                        transitionSpec = {
                            (fadeIn() + slideInVertically { it / 18 }) togetherWith fadeOut()
                        },
                        label = "teamsAnimatedContent"
                    ) { (_, teams, activeView) ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${teams.size} ${if (teams.size == 1) "Team" else "Teams"} Ready",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    val playerTotal = teams.sumOf { it.players.size }
                                    val benchText = if (state.benchPlayers.isNotEmpty()) {
                                        " · ${state.benchPlayers.size} bench"
                                    } else {
                                        ""
                                    }
                                    Text(
                                        text = "$playerTotal playing$benchText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                                    ) {
                                        Row(modifier = Modifier.padding(3.dp)) {
                                            MiniTogglePill(
                                                label = "Court",
                                                selected = activeView == LineupViewMode.COURT,
                                                onClick = { viewMode = LineupViewMode.COURT }
                                            )
                                            MiniTogglePill(
                                                label = "List",
                                                selected = activeView == LineupViewMode.LIST,
                                                onClick = { viewMode = LineupViewMode.LIST }
                                            )
                                        }
                                    }
                                    TextButton(onClick = onShareTeams) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_share),
                                            contentDescription = "Share teams",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            val darkTheme = isSystemInDarkTheme()
                            val palette = if (darkTheme) DarkTeamAccentColors else TeamAccentColors
                            teams.forEachIndexed { index, team ->
                                val accent = palette[index % palette.size]
                                if (activeView == LineupViewMode.COURT) {
                                    TeamCourtCard(team = team, accentColor = accent)
                                } else {
                                    TeamLineupCard(team = team, accentColor = accent)
                                }
                            }

                            if (state.benchPlayers.isNotEmpty()) {
                                BenchPlayersCard(benchPlayers = state.benchPlayers)
                            }
                        }
                    }
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun MiniTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(7.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun DrawControlsCard(
    activePlayerCount: Int,
    splitMode: SplitMode,
    teamCount: Int,
    teamSize: Int,
    balanceByPosition: Boolean,
    canGenerate: Boolean,
    hasExistingTeams: Boolean,
    onSplitModeChanged: (SplitMode) -> Unit,
    onTeamCountChanged: (Int) -> Unit,
    onTeamSizeChanged: (Int) -> Unit,
    onBalanceModeChanged: (Boolean) -> Unit,
    onGenerateTeams: () -> Unit
) {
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SplitModeTab(
                        label = "By Team Count",
                        selected = splitMode == SplitMode.BY_TEAM_COUNT,
                        onClick = { onSplitModeChanged(SplitMode.BY_TEAM_COUNT) },
                        modifier = Modifier.weight(1f)
                    )
                    SplitModeTab(
                        label = "Players / Team",
                        selected = splitMode == SplitMode.BY_TEAM_SIZE,
                        onClick = { onSplitModeChanged(SplitMode.BY_TEAM_SIZE) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (splitMode == SplitMode.BY_TEAM_COUNT) {
                            "Number of teams"
                        } else {
                            "Team size"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (activePlayerCount > 0) {
                        val sizeHint = if (splitMode == SplitMode.BY_TEAM_COUNT) {
                            val effectiveTeams = teamCount.coerceAtMost(activePlayerCount)
                            val base = activePlayerCount / effectiveTeams
                            val extra = activePlayerCount % effectiveTeams
                            if (extra == 0) "$base per team" else "$base–${base + 1} per team"
                        } else {
                            val fullTeams = activePlayerCount / teamSize
                            val extras = activePlayerCount % teamSize
                            when {
                                fullTeams == 0 -> "Need ${teamSize - activePlayerCount} more"
                                extras == 0 -> "$fullTeams ${if (fullTeams == 1) "team" else "teams"} of $teamSize"
                                else -> "$fullTeams × $teamSize + $extras bench"
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = sizeHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (splitMode == SplitMode.BY_TEAM_COUNT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(2, 3, 4, 5).forEach { count ->
                            SelectorPill(
                                label = "$count Teams",
                                selected = teamCount == count,
                                onClick = { onTeamCountChanged(count) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(4, 5, 6, 7).forEach { size ->
                            SelectorPill(
                                label = if (size == 6) "6 (6v6)" else "$size / team",
                                selected = teamSize == size,
                                onClick = { onTeamSizeChanged(size) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Balance by position",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (balanceByPosition) {
                            "Spread Setters, Liberos, Blockers, Spikers & more evenly"
                        } else {
                            "Mix all active players completely at random"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = balanceByPosition,
                    onCheckedChange = onBalanceModeChanged
                )
            }

            Button(
                onClick = onGenerateTeams,
                enabled = canGenerate,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_shuffle),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val ctaText = when {
                    hasExistingTeams -> "Reshuffle Teams"
                    splitMode == SplitMode.BY_TEAM_SIZE -> "Make Teams of $teamSize"
                    else -> "Generate Random Teams"
                }
                Text(
                    text = ctaText,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun SplitModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(9.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SelectorPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamCourtCard(
    team: Team,
    accentColor: Color
) {
    val darkTheme = isSystemInDarkTheme()
    val badgeTextColor = if (darkTheme) Color(0xFF0D151F) else Color.White

    // Split players visually into front row (net players) and back row (defenders/receivers/servers)
    val ordered = team.players.sortedBy { it.primaryPosition.priority }
    val splitIndex = (ordered.size + 1) / 2
    val frontRow = ordered.take(minOf(3, splitIndex))
    val backRow = ordered.drop(frontRow.size).take(3)
    val overflow = ordered.drop(frontRow.size + backRow.size)

    val courtBrush = if (darkTheme) {
        Brush.verticalGradient(listOf(Color(0xFF17354A), Color(0xFF10283A)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFE9F3FA), Color(0xFFFDF3E6)))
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
        Column(modifier = Modifier.fillMaxWidth()) {
            // Tinted header strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accentColor.copy(alpha = if (darkTheme) 0.18f else 0.09f))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accentColor),
                            contentAlignment = Alignment.Center
                        ) {
                            val badgeLetter = ('A' + (team.number - 1).coerceIn(0, 25)).toString()
                            Text(
                                text = badgeLetter,
                                color = badgeTextColor,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = team.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        color = accentColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${team.players.size} ${if (team.players.size == 1) "player" else "players"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Styled Half-Court diagram
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(courtBrush)
                ) {
                    // Net bar across top & 3m attack line across middle
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val lineColor = if (darkTheme) {
                            Color.White.copy(alpha = 0.18f)
                        } else {
                            Color(0xFF0F4469).copy(alpha = 0.18f)
                        }
                        drawLine(
                            color = accentColor,
                            start = Offset(0f, 3f),
                            end = Offset(size.width, 3f),
                            strokeWidth = 6f
                        )
                        val attackY = size.height * 0.56f
                        drawLine(
                            color = lineColor,
                            start = Offset(12f, attackY),
                            end = Offset(size.width - 12f, attackY),
                            strokeWidth = 2.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "NET · FRONT ROW",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )

                        CourtRow(players = frontRow, accentColor = accentColor)

                        if (backRow.isNotEmpty()) {
                            CourtRow(players = backRow, accentColor = accentColor)
                        }

                        if (overflow.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                overflow.forEach { player ->
                                    CourtPlayerToken(player = player, accentColor = accentColor)
                                }
                            }
                        }
                    }
                }

                // Role coverage pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    team.positionCounts.forEach { (position, count) ->
                        PositionCountChip(position = position, count = count)
                    }
                }
            }
        }
    }
}

@Composable
private fun CourtRow(
    players: List<Player>,
    accentColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Top
    ) {
        players.forEach { player ->
            CourtPlayerToken(
                player = player,
                accentColor = accentColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CourtPlayerToken(
    player: Player,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val darkTheme = isSystemInDarkTheme()
    val roleColor = player.primaryPosition.badgeColor
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = roleColor,
                border = BorderStroke(2.dp, Color.White),
                shadowElevation = 2.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = player.primaryPosition.shortCode,
                        color = Color.White,
                        fontSize = if (player.primaryPosition.shortCode.length > 1) 12.sp else 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (player.sortedPositions.size > 1) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-4).dp),
                    shape = CircleShape,
                    color = accentColor,
                    border = BorderStroke(1.5.dp, Color.White)
                ) {
                    Text(
                        text = "+${player.sortedPositions.size - 1}",
                        color = if (darkTheme) Color(0xFF0D151F) else Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
        Text(
            text = player.name.substringBefore(" "),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = if (player.sortedPositions.size == 1) {
                player.primaryPosition.displayName
            } else {
                player.sortedPositions.joinToString("/") { it.shortCode }
            },
            style = MaterialTheme.typography.labelSmall,
            color = player.primaryPosition.contentColor(darkTheme),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamLineupCard(
    team: Team,
    accentColor: Color
) {
    val darkTheme = isSystemInDarkTheme()
    val badgeTextColor = if (darkTheme) Color(0xFF0D151F) else Color.White
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accentColor.copy(alpha = if (darkTheme) 0.18f else 0.09f))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accentColor),
                            contentAlignment = Alignment.Center
                        ) {
                            val badgeLetter = ('A' + (team.number - 1).coerceIn(0, 25)).toString()
                            Text(
                                text = badgeLetter,
                                color = badgeTextColor,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = team.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Surface(
                        color = accentColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${team.players.size} ${if (team.players.size == 1) "player" else "players"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    team.positionCounts.forEach { (position, count) ->
                        PositionCountChip(position = position, count = count)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    team.players.forEach { player ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PositionBadge(
                                position = player.primaryPosition,
                                size = 34.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = player.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    player.sortedPositions.forEach { role ->
                                        PositionTagChip(position = role)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BenchPlayersCard(benchPlayers: List<Player>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bench / Subs",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = "${benchPlayers.size} waiting",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            benchPlayers.forEach { player ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PositionBadge(
                        position = player.primaryPosition,
                        size = 32.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    PositionTagChip(position = player.primaryPosition)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadyToDrawCard(
    activeCount: Int,
    splitMode: SplitMode,
    teamCount: Int,
    teamSize: Int,
    positionCounts: Map<PlayerPosition, Int>
) {
    val heading = if (splitMode == SplitMode.BY_TEAM_COUNT) {
        "Ready to split $activeCount players into $teamCount teams"
    } else {
        val fullTeams = activeCount / teamSize
        val extras = activeCount % teamSize
        if (extras == 0) {
            "Ready to form $fullTeams ${if (fullTeams == 1) "team" else "teams"} of $teamSize"
        } else {
            "Ready to form $fullTeams ${if (fullTeams == 1) "team" else "teams"} of $teamSize ($extras bench)"
        }
    }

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
                .padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_teams),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = heading,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Tap the button above to deal balanced lineups onto the court.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (positionCounts.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayerPosition.entries
                        .filter { (positionCounts[it] ?: 0) > 0 }
                        .forEach { position ->
                            PositionCountChip(
                                position = position,
                                count = positionCounts[position] ?: 0
                            )
                        }
                }
            }
        }
    }
}

@Composable
private fun NotEnoughPlayersCard(
    activeCount: Int,
    requiredCount: Int,
    splitMode: SplitMode,
    onGoToPlayers: () -> Unit
) {
    val missing = (requiredCount - activeCount).coerceAtLeast(1)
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
                    painter = painterResource(R.drawable.ic_person_add),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = if (activeCount == 0) {
                    "No active players yet"
                } else {
                    "Need $missing more ${if (missing == 1) "player" else "players"}"
                },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (splitMode == SplitMode.BY_TEAM_SIZE) {
                    "Register at least $requiredCount active players to form a team of $requiredCount."
                } else {
                    "Register at least 2 active players in the Players tab before generating random teams."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onGoToPlayers,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Go to Players")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TeamsScreenCourtPreview() {
    val sample = TeamGenerator.sampleSquad() + listOf(
        Player(name = "Kai Tanaka", position = PlayerPosition.ALL_ROUNDER),
        Player(name = "Zoe Alvarez", position = PlayerPosition.SERVER)
    )
    val result = TeamGenerator.generateTeamsBySize(sample, teamSize = 6, balanceByPosition = true, random = Random(42))
    VolleyballTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            TeamsScreen(
                state = VolleyballUiState(
                    players = sample,
                    splitMode = SplitMode.BY_TEAM_SIZE,
                    teamSize = 6,
                    generatedTeams = result.teams,
                    benchPlayers = result.benchPlayers,
                    drawGeneration = 1
                ),
                onSplitModeChanged = {},
                onTeamCountChanged = {},
                onTeamSizeChanged = {},
                onBalanceModeChanged = {},
                onGenerateTeams = {},
                onShareTeams = {},
                onGoToPlayers = {},
                initialCourtView = true
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TeamsScreenListPreview() {
    val sample = TeamGenerator.sampleSquad()
    val result = TeamGenerator.generateTeamsBySize(sample, teamSize = 6, balanceByPosition = true, random = Random(42))
    VolleyballTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            TeamsScreen(
                state = VolleyballUiState(
                    players = sample,
                    splitMode = SplitMode.BY_TEAM_SIZE,
                    teamSize = 6,
                    generatedTeams = result.teams,
                    drawGeneration = 1
                ),
                onSplitModeChanged = {},
                onTeamCountChanged = {},
                onTeamSizeChanged = {},
                onBalanceModeChanged = {},
                onGenerateTeams = {},
                onShareTeams = {},
                onGoToPlayers = {},
                initialCourtView = false
            )
        }
    }
}
