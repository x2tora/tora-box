package com.x2tora.torabox.ui.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.irisui.buttons.IrisTextButton
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.core.OverlayPortal
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.glass
import dev.irisui.effects.softShadow
import kotlinx.coroutines.delay

@Immutable
data class IrisToastMessage(
    val message: String,
    val actionLabel: String? = null,
    val durationMs: Long = 2600L,
    val onAction: (() -> Unit)? = null
)

@Stable
class IrisToastHostState {
    var current by mutableStateOf<IrisToastMessage?>(null)
        private set

    internal var token by mutableLongStateOf(0L)
        private set

    fun show(
        message: String,
        actionLabel: String? = null,
        durationMs: Long = 2600L,
        onAction: (() -> Unit)? = null
    ) {
        token += 1L
        current = IrisToastMessage(
            message = message,
            actionLabel = actionLabel,
            durationMs = durationMs,
            onAction = onAction
        )
    }

    fun dismiss() {
        current = null
    }
}

@Composable
fun rememberIrisToastHostState(): IrisToastHostState = remember { IrisToastHostState() }

@Composable
fun IrisToastHost(
    hostState: IrisToastHostState,
    modifier: Modifier = Modifier
) {
    val message = hostState.current
    val token = hostState.token
    val colors = IrisTheme.colors
    val shapes = IrisTheme.shapes
    var displayed by remember { mutableStateOf<IrisToastMessage?>(null) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(token, message) {
        if (message != null) {
            displayed = message
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f)
            )
            delay(message.durationMs)
            if (hostState.token == token) {
                hostState.dismiss()
            }
        } else if (displayed != null) {
            progress.animateTo(0f, tween(160))
            displayed = null
        }
    }

    val active = displayed ?: return
    OverlayPortal {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(modifier)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .graphicsLayer {
                        val p = progress.value
                        alpha = p.coerceIn(0f, 1f)
                        translationY = (1f - p) * 28.dp.toPx()
                    }
                    .then(
                        if (!colors.isDark) {
                            Modifier.softShadow(
                                shape = shapes.pill,
                                blur = 18.dp,
                                color = Color.Black.copy(alpha = 0.14f),
                                offsetY = 6.dp
                            )
                        } else {
                            Modifier
                        }
                    )
                    .glass(shapes.pill, GlassDefaults.popup())
                    .padding(
                        start = 18.dp,
                        end = if (active.actionLabel != null) 8.dp else 18.dp,
                        top = 10.dp,
                        bottom = 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IrisText(
                    text = active.message,
                    style = IrisTheme.typography.bodySmall,
                    color = colors.content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (active.actionLabel != null && active.onAction != null) {
                    IrisTextButton(
                        text = active.actionLabel,
                        onClick = {
                            hostState.dismiss()
                            active.onAction.invoke()
                        },
                        color = colors.accentText
                    )
                }
            }
        }
    }
}
