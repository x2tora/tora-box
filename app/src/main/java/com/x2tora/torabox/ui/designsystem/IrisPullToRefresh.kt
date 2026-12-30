package com.x2tora.torabox.ui.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.LocalColorOSHaptics
import dev.irisui.inputs.IrisLoadingSpinner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class IrisPullPhase {
    IDLE, PULLING, READY, REFRESHING, COMPLETE
}

@Composable
fun IrisPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    indicatorTopOffset: Dp = 0.dp,
    refreshingText: String = "배송 정보 업데이트 중...",
    content: @Composable BoxScope.() -> Unit
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val motion = ToraIrisTheme.motion
    val density = LocalDensity.current
    val haptics = LocalColorOSHaptics.current
    val scope = rememberCoroutineScope()

    val maxPullPx = with(density) { 120.dp.toPx() }
    val triggerPx = with(density) { 72.dp.toPx() }
    val restingPx = with(density) { 68.dp.toPx() }

    val offsetPx = remember { Animatable(0f) }
    var phase by remember { mutableStateOf(if (isRefreshing) IrisPullPhase.REFRESHING else IrisPullPhase.IDLE) }
    var sawExternalRefreshing by remember { mutableStateOf(isRefreshing) }
    var readyHapticFired by remember { mutableStateOf(false) }

    LaunchedEffect(isRefreshing, phase) {
        when (phase) {
            IrisPullPhase.IDLE -> {
                if (isRefreshing) {
                    sawExternalRefreshing = true
                    phase = IrisPullPhase.REFRESHING
                    offsetPx.animateTo(restingPx, motion.smoothFloat)
                }
            }
            IrisPullPhase.REFRESHING -> {
                if (isRefreshing) {
                    sawExternalRefreshing = true
                    if (offsetPx.targetValue != restingPx) {
                        offsetPx.animateTo(restingPx, motion.snappyFloat)
                    }
                } else {
                    if (!sawExternalRefreshing) {
                        delay(320L)
                    }
                    if (!isRefreshing && phase == IrisPullPhase.REFRESHING) {
                        phase = IrisPullPhase.COMPLETE
                    }
                }
            }
            IrisPullPhase.COMPLETE -> {
                delay(420L)
                offsetPx.animateTo(0f, motion.smoothFloat)
                sawExternalRefreshing = false
                readyHapticFired = false
                phase = IrisPullPhase.IDLE
            }
            else -> Unit
        }
    }

    val nestedScrollConnection = remember(maxPullPx, triggerPx, restingPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput &&
                    (phase == IrisPullPhase.PULLING || phase == IrisPullPhase.READY) &&
                    offsetPx.value > 0f && available.y < 0f
                ) {
                    val consumed = available.y.coerceAtLeast(-offsetPx.value)
                    val next = (offsetPx.value + consumed).coerceIn(0f, maxPullPx)
                    scope.launch { offsetPx.snapTo(next) }
                    if (next <= 0.5f) {
                        phase = IrisPullPhase.IDLE
                        readyHapticFired = false
                    } else if (next < triggerPx) {
                        phase = IrisPullPhase.PULLING
                        readyHapticFired = false
                    }
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput &&
                    phase != IrisPullPhase.REFRESHING &&
                    phase != IrisPullPhase.COMPLETE &&
                    available.y > 0f
                ) {
                    val resistance = (1f - (offsetPx.value / maxPullPx) * 0.45f).coerceIn(0.25f, 0.55f)
                    val delta = available.y * resistance
                    val next = (offsetPx.value + delta).coerceIn(0f, maxPullPx)
                    val consumedY = next - offsetPx.value
                    scope.launch { offsetPx.snapTo(next) }
                    if (next >= triggerPx) {
                        if (!readyHapticFired) {
                            readyHapticFired = true
                            haptics.perform(IrisHaptic.Tick)
                        }
                        phase = IrisPullPhase.READY
                    } else if (next > 2f) {
                        readyHapticFired = false
                        phase = IrisPullPhase.PULLING
                    }
                    return Offset(0f, if (consumedY > 0f) available.y else 0f)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (phase == IrisPullPhase.READY) {
                    sawExternalRefreshing = false
                    readyHapticFired = false
                    phase = IrisPullPhase.REFRESHING
                    scope.launch {
                        offsetPx.animateTo(restingPx, motion.snappyFloat)
                    }
                    onRefresh()
                    return available
                } else if (phase == IrisPullPhase.PULLING && offsetPx.value > 0f) {
                    readyHapticFired = false
                    phase = IrisPullPhase.IDLE
                    scope.launch {
                        offsetPx.animateTo(0f, motion.smoothFloat)
                    }
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val showHeader by remember {
        derivedStateOf {
            offsetPx.value > 1f || phase == IrisPullPhase.REFRESHING || phase == IrisPullPhase.COMPLETE
        }
    }

    val statusText = when (phase) {
        IrisPullPhase.PULLING -> "아래로 당겨 새로고침"
        IrisPullPhase.READY -> "놓으면 새로고침"
        IrisPullPhase.REFRESHING -> refreshingText
        IrisPullPhase.COMPLETE -> "업데이트 완료"
        IrisPullPhase.IDLE -> ""
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .nestedScroll(nestedScrollConnection)
    ) {
        if (showHeader) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = indicatorTopOffset)
                    .layout { measurable, constraints ->
                        val h = offsetPx.value.coerceAtLeast(0f).toInt()
                        val p = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
                        layout(p.width, h) {
                            p.place(0, 0)
                        }
                    }
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        alpha = (offsetPx.value / (restingPx * 0.55f)).coerceIn(0f, 1f)
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                when (phase) {
                    IrisPullPhase.REFRESHING -> {
                        IrisLoadingSpinner(size = 22.dp, color = colors.accent)
                    }
                    IrisPullPhase.COMPLETE -> {
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val strokePx = 2.4.dp.toPx()
                            val radius = (size.minDimension - strokePx) / 2f
                            val center = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(
                                color = statusColors.delivered,
                                radius = radius,
                                center = center,
                                style = Stroke(width = strokePx)
                            )
                            val checkPath = Path().apply {
                                moveTo(size.width * 0.30f, size.height * 0.52f)
                                lineTo(size.width * 0.45f, size.height * 0.67f)
                                lineTo(size.width * 0.72f, size.height * 0.37f)
                            }
                            drawPath(
                                path = checkPath,
                                color = statusColors.delivered,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                    else -> {
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val pullProgress = (offsetPx.value / triggerPx).coerceIn(0f, 1f)
                            val strokePx = 2.4.dp.toPx()
                            val inset = strokePx / 2f
                            val arcSize = Size(size.width - strokePx, size.height - strokePx)
                            val topLeft = Offset(inset, inset)
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = (size.minDimension - strokePx) / 2f
                            drawCircle(
                                color = colors.trackEmpty,
                                radius = radius,
                                center = center,
                                style = Stroke(width = strokePx)
                            )
                            val sweep = if (phase == IrisPullPhase.READY) 315f else (pullProgress * 290f)
                            drawArc(
                                color = colors.accent,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
                if (statusText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    IrisText(
                        text = statusText,
                        style = com.x2tora.torabox.ui.theme.iris.ToraIrisTheme.typography.caption,
                        color = if (phase == IrisPullPhase.COMPLETE) statusColors.delivered else colors.contentSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = offsetPx.value },
            content = content
        )
    }
}
