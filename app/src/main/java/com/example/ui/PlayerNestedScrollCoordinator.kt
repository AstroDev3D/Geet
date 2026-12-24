package com.example.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

class PlayerNestedScrollCoordinator(
    private val canChildScrollBackward: () -> Boolean,
    private val onCollapseDrag: (Float) -> Unit,
    private val onDragEnd: (Float) -> Unit
) : NestedScrollConnection {

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val delta = available.y
        // If pulling up and we have player offset, consume it to expand the player back to 0
        // (Wait, GEET player only drags down, so offset >= 0)
        return Offset.Zero
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        val delta = available.y
        if (delta > 0 && !canChildScrollBackward()) {
            onCollapseDrag(delta)
            return Offset(0f, delta)
        }
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        // If there's an active drag offset, consume the fling and trigger drag end
        // Let the onDragEnd handle the settling
        if (!canChildScrollBackward() && available.y > 0) {
            onDragEnd(available.y)
            return Velocity(0f, available.y)
        }
        return Velocity.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        onDragEnd(available.y)
        return Velocity.Zero
    }
}
