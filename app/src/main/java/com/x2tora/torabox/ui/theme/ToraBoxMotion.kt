package com.x2tora.torabox.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.Alignment
import com.x2tora.torabox.ui.theme.iris.ToraIrisMotionDefaults

object ToraBoxMotion {
    fun expandEnter(): EnterTransition =
        expandVertically(
            animationSpec = ToraIrisMotionDefaults.smoothIntSize,
            expandFrom = Alignment.Top
        ) + fadeIn(animationSpec = ToraIrisMotionDefaults.smoothFloat)

    fun shrinkExit(): ExitTransition =
        shrinkVertically(
            animationSpec = ToraIrisMotionDefaults.snappyIntSize,
            shrinkTowards = Alignment.Top
        ) + fadeOut(animationSpec = ToraIrisMotionDefaults.snappyFloat)
}
