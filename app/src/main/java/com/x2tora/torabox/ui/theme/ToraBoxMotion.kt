package com.x2tora.torabox.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.Alignment
import com.x2tora.torabox.ui.designsystem.ToraMotion

object ToraBoxMotion {
    fun expandEnter(): EnterTransition =
        expandVertically(
            animationSpec = tween(ToraMotion.EnterMs, easing = ToraMotion.Easing),
            expandFrom = Alignment.Top
        ) + fadeIn(animationSpec = tween(ToraMotion.EnterMs, easing = ToraMotion.Easing))

    fun shrinkExit(): ExitTransition =
        shrinkVertically(
            animationSpec = tween(ToraMotion.ExitMs, easing = ToraMotion.Easing),
            shrinkTowards = Alignment.Top
        ) + fadeOut(animationSpec = tween(ToraMotion.ExitMs, easing = ToraMotion.Easing))
}
