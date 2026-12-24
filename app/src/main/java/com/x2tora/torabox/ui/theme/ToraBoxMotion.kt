package com.x2tora.torabox.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.Alignment
import dev.irisui.core.IrisEasing

object ToraBoxMotion {
    fun expandEnter(): EnterTransition =
        expandVertically(
            animationSpec = tween(220, easing = IrisEasing.Decelerate),
            expandFrom = Alignment.Top
        ) + fadeIn(animationSpec = tween(220, easing = IrisEasing.Decelerate))

    fun shrinkExit(): ExitTransition =
        shrinkVertically(
            animationSpec = tween(180, easing = IrisEasing.Standard),
            shrinkTowards = Alignment.Top
        ) + fadeOut(animationSpec = tween(180, easing = IrisEasing.Standard))
}
