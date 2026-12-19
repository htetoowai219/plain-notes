package com.plainsuite.plainnotes.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

@Immutable
object PlainSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

@Immutable
object PlainShapes {
    val sm = RoundedCornerShape(6.dp)
    val md = RoundedCornerShape(12.dp)
    val lg = RoundedCornerShape(16.dp)
    val full = CircleShape
}

@Immutable
object PlainMotion {
    const val STATE_CHANGE_MS = 75
    const val TAB_TRANSITION_MS = 90
    const val SURFACE_ENTER_MS = 140
    const val SURFACE_EXIT_MS = 100
}
