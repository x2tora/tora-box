package com.x2tora.torabox.ui.designsystem

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList

@Stable
class ToraBackStack<T : Any>(initial: T) {
    private val items: SnapshotStateList<T> = mutableStateListOf(initial)

    val current: T get() = items.last()
    val size: Int get() = items.size
    val canPop: Boolean get() = items.size > 1

    var lastWasPop: Boolean = false
        private set

    fun push(destination: T) {
        lastWasPop = false
        items.add(destination)
    }

    fun pop(): Boolean {
        if (items.size <= 1) return false
        lastWasPop = true
        items.removeAt(items.lastIndex)
        return true
    }

    fun replaceTop(destination: T) {
        lastWasPop = false
        if (items.isNotEmpty()) {
            items[items.lastIndex] = destination
        } else {
            items.add(destination)
        }
    }

    fun popToRoot() {
        if (items.size <= 1) return
        lastWasPop = true
        while (items.size > 1) {
            items.removeAt(items.lastIndex)
        }
    }
}

@Composable
fun <T : Any> rememberToraBackStack(initial: T): ToraBackStack<T> =
    remember { ToraBackStack(initial) }

@Composable
fun <T : Any> ToraNavDisplay(
    backStack: ToraBackStack<T>,
    onBack: () -> Unit = { backStack.pop() },
    content: @Composable (T) -> Unit
) {
    BackHandler(enabled = backStack.canPop) {
        onBack()
    }

    AnimatedContent(
        targetState = backStack.current,
        transitionSpec = {
            if (backStack.lastWasPop) {
                (slideInHorizontally(tween(ToraMotion.ExitMs, easing = ToraMotion.Easing)) { -it / 6 } +
                    fadeIn(tween(ToraMotion.ExitMs, easing = ToraMotion.Easing))) togetherWith
                    (slideOutHorizontally(tween(ToraMotion.ExitMs, easing = ToraMotion.Easing)) { it / 4 } +
                        fadeOut(tween(ToraMotion.ExitMs, easing = ToraMotion.Easing)))
            } else {
                (slideInHorizontally(tween(ToraMotion.EnterMs, easing = ToraMotion.Easing)) { it / 4 } +
                    fadeIn(tween(ToraMotion.EnterMs, easing = ToraMotion.Easing))) togetherWith
                    (slideOutHorizontally(tween(ToraMotion.EnterMs, easing = ToraMotion.Easing)) { -it / 6 } +
                        fadeOut(tween(ToraMotion.EnterMs, easing = ToraMotion.Easing)))
            }
        },
        label = "ToraNavDisplay"
    ) { destination ->
        content(destination)
    }
}
