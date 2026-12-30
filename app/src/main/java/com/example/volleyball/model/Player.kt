package com.example.volleyball.model

import java.util.UUID

data class Player(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val positions: Set<PlayerPosition>,
    val isActive: Boolean = true
) {
    constructor(
        id: String = UUID.randomUUID().toString(),
        name: String,
        position: PlayerPosition,
        isActive: Boolean = true
    ) : this(
        id = id,
        name = name,
        positions = setOf(position),
        isActive = isActive
    )

    val sortedPositions: List<PlayerPosition>
        get() = positions
            .ifEmpty { setOf(PlayerPosition.ALL_ROUNDER) }
            .sortedBy { it.priority }

    val primaryPosition: PlayerPosition
        get() = sortedPositions.first()

    fun formatPositions(): String =
        sortedPositions.joinToString(" · ") { it.displayName }

    fun hasPosition(position: PlayerPosition): Boolean =
        position in positions
}
