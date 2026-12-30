package com.example.volleyball.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.volleyball.model.Player
import com.example.volleyball.model.PlayerPosition

@Composable
fun PositionBadge(
    position: PlayerPosition,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    enabled: Boolean = true
) {
    val darkTheme = isSystemInDarkTheme()
    val bgColor = if (enabled) {
        position.badgeColor.copy(alpha = if (darkTheme) 0.26f else 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val borderColor = if (enabled) {
        position.badgeColor.copy(alpha = if (darkTheme) 0.45f else 0.22f)
    } else {
        Color.Transparent
    }
    val contentColor = if (enabled) {
        position.contentColor(darkTheme)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = position.shortCode,
                color = contentColor,
                fontSize = if (position.shortCode.length > 1) 12.sp else 15.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.2.sp
            )
        }
    }
}

@Composable
fun PositionTagChip(
    position: PlayerPosition,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val darkTheme = isSystemInDarkTheme()
    val bgColor = if (enabled) {
        position.badgeColor.copy(alpha = if (darkTheme) 0.22f else 0.11f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (enabled) {
        position.contentColor(darkTheme)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        color = bgColor,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = position.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun PositionCountChip(
    position: PlayerPosition,
    count: Int,
    modifier: Modifier = Modifier,
    onDarkBackground: Boolean = false
) {
    val darkTheme = isSystemInDarkTheme()
    val container = if (onDarkBackground) {
        Color(0xFF08273D).copy(alpha = 0.58f)
    } else {
        position.badgeColor.copy(alpha = if (darkTheme) 0.22f else 0.12f)
    }
    val textColor = if (onDarkBackground) Color.White else position.contentColor(darkTheme)
    val dotColor = if (onDarkBackground) position.darkTextColor else textColor

    Surface(
        modifier = modifier,
        color = container,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = "$count ${position.shortCode}",
                style = MaterialTheme.typography.labelSmall,
                color = textColor
            )
        }
    }
}

/**
 * Compact 2-column multi-role checklist form so all 7 volleyball roles fit comfortably above the fold.
 */
@Composable
fun PositionChecklistForm(
    selectedPositions: Set<PlayerPosition>,
    onTogglePosition: (PlayerPosition) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val rows = remember { PlayerPosition.entries.chunked(2) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { position ->
                    PositionChecklistTile(
                        position = position,
                        isChecked = position in selectedPositions,
                        onToggle = { onTogglePosition(position) },
                        compact = compact,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PositionChecklistTile(
    position: PlayerPosition,
    isChecked: Boolean,
    onToggle: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val darkTheme = isSystemInDarkTheme()
    val containerColor by animateColorAsState(
        targetValue = if (isChecked) {
            position.badgeColor.copy(alpha = if (darkTheme) 0.24f else 0.11f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (darkTheme) 0.40f else 0.42f)
        },
        label = "checklistTileBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isChecked) {
            position.badgeColor.copy(alpha = if (darkTheme) 0.78f else 0.65f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        label = "checklistTileBorder"
    )

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (isChecked) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 2.dp,
                    end = 8.dp,
                    top = if (compact) 1.dp else 3.dp,
                    bottom = if (compact) 1.dp else 3.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isChecked,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = position.badgeColor,
                    checkmarkColor = Color.White,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = position.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Medium,
                    color = if (isChecked) {
                        position.contentColor(darkTheme)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compact) {
                    Text(
                        text = position.shortCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun EditPlayerDialog(
    player: Player,
    onDismiss: () -> Unit,
    onSave: (name: String, positions: Set<PlayerPosition>) -> Unit
) {
    var name by remember(player.id) { mutableStateOf(player.name) }
    var positions by remember(player.id) { mutableStateOf(player.positions) }
    var showNameError by remember { mutableStateOf(false) }
    var showRoleError by remember { mutableStateOf(false) }

    val trySave = {
        val cleanName = name.trim()
        showNameError = cleanName.isEmpty()
        showRoleError = positions.isEmpty()
        if (!showNameError && !showRoleError) {
            onSave(cleanName, positions)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit Player",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (showNameError && it.isNotBlank()) showNameError = false
                    },
                    label = { Text("Player name") },
                    singleLine = true,
                    isError = showNameError,
                    supportingText = if (showNameError) {
                        { Text("Please enter a player name") }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { trySave() }),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Roles checklist",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${positions.size} selected",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (showRoleError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }

                PositionChecklistForm(
                    selectedPositions = positions,
                    onTogglePosition = { role ->
                        positions = if (role in positions) positions - role else positions + role
                        if (showRoleError && positions.isNotEmpty()) showRoleError = false
                    },
                    compact = true
                )

                if (showRoleError) {
                    Text(
                        text = "Select at least one role",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = trySave) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
