package com.x2tora.torabox

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.x2tora.torabox.model.ThemeOption
import com.x2tora.torabox.notification.NotificationHelper
import com.x2tora.torabox.security.BiometricAuthHelper
import com.x2tora.torabox.ui.designsystem.ToraButton
import com.x2tora.torabox.ui.designsystem.ToraButtonVariant
import com.x2tora.torabox.ui.designsystem.ToraCard
import com.x2tora.torabox.ui.designsystem.ToraShapes
import com.x2tora.torabox.ui.designsystem.ToraTheme
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.screens.MainScaffoldScreen
import com.x2tora.torabox.ui.theme.ToraBoxTheme
import com.x2tora.torabox.viewmodel.ToraBoxViewModel

class MainActivity : FragmentActivity() {
    private var pendingSharedText by mutableStateOf<String?>(null)
    private var pendingShipmentId by mutableStateOf<String?>(null)
    private var pendingShortcutAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        consumeIntent(intent)
        val splashDeadlineMs = SystemClock.elapsedRealtime() + if (savedInstanceState == null) 450L else 0L
        splashScreen.setKeepOnScreenCondition {
            SystemClock.elapsedRealtime() < splashDeadlineMs
        }
        splashScreen.setOnExitAnimationListener { splashViewProvider ->
            val interpolator = DecelerateInterpolator(1.6f)
            val containerFade = ObjectAnimator.ofFloat(splashViewProvider.view, View.ALPHA, 1f, 0f).apply {
                duration = 260L
                this.interpolator = interpolator
            }
            val animators = mutableListOf<android.animation.Animator>(containerFade)
            runCatching { splashViewProvider.iconView }.getOrNull()?.let { icon ->
                animators += ObjectAnimator.ofFloat(icon, View.SCALE_X, 1f, 1.06f).apply {
                    duration = 260L
                    this.interpolator = interpolator
                }
                animators += ObjectAnimator.ofFloat(icon, View.SCALE_Y, 1f, 1.06f).apply {
                    duration = 260L
                    this.interpolator = interpolator
                }
            }
            AnimatorSet().apply {
                playTogether(animators)
                doOnEnd { splashViewProvider.remove() }
                start()
            }
        }
        enableEdgeToEdge()

        setContent {
            val viewModel: ToraBoxViewModel = viewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val effectiveDark = when (state.settings.themeOption) {
                ThemeOption.SYSTEM -> systemDark
                ThemeOption.LIGHT -> false
                ThemeOption.DARK -> true
            }

            val view = LocalView.current
            DisposableEffect(effectiveDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (effectiveDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (effectiveDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
                onDispose {}
            }
            SideEffect {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !effectiveDark
                    isAppearanceLightNavigationBars = !effectiveDark
                }
            }

            ToraBoxTheme(
                themeOption = state.settings.themeOption,
                amoledBlack = state.settings.amoledBlackEnabled
            ) {
                val isUnlocked by viewModel.isBiometricUnlocked.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                            Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val needsLock = state.settings.biometricLockEnabled &&
                    !isUnlocked &&
                    BiometricAuthHelper.canAuthenticate(this@MainActivity)

                LaunchedEffect(needsLock) {
                    if (needsLock) {
                        BiometricAuthHelper.authenticate(
                            activity = this@MainActivity,
                            onSuccess = { viewModel.markBiometricUnlocked() },
                            onError = {}
                        )
                    }
                }

                if (needsLock) {
                    val colors = ToraTheme.colors
                    val typo = ToraTheme.typography
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.canvas)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ToraCard(
                            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
                            contentPadding = PaddingValues(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(ToraShapes.card)
                                        .background(colors.brandSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ToraDuotoneIcon(
                                        icon = SolarBoldDuotoneIcons.Lock,
                                        contentDescription = null,
                                        size = 30.dp
                                    )
                                }
                                BasicText(
                                    text = "토라박스 잠금됨",
                                    style = typo.titleMedium.copy(
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                )
                                BasicText(
                                    text = "등록된 생체인증 또는 기기 비밀번호로 잠금을 해제하세요",
                                    style = typo.bodyMedium.copy(
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                )
                                ToraButton(
                                    text = "잠금 해제",
                                    onClick = {
                                        BiometricAuthHelper.authenticate(
                                            activity = this@MainActivity,
                                            onSuccess = { viewModel.markBiometricUnlocked() },
                                            onError = {}
                                        )
                                    },
                                    variant = ToraButtonVariant.Primary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    MainScaffoldScreen(
                        viewModel = viewModel,
                        pendingSharedText = pendingSharedText,
                        onConsumeSharedText = { pendingSharedText = null },
                        pendingShipmentId = pendingShipmentId,
                        onConsumeShipmentId = { pendingShipmentId = null },
                        pendingShortcutAction = pendingShortcutAction,
                        onConsumeShortcutAction = { pendingShortcutAction = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?) {
        if (intent == null) return
        val shipmentId = intent.getStringExtra(NotificationHelper.EXTRA_SHIPMENT_ID)
        if (!shipmentId.isNullOrBlank()) {
            pendingShipmentId = shipmentId
            intent.removeExtra(NotificationHelper.EXTRA_SHIPMENT_ID)
        }
        when (intent.action) {
            Intent.ACTION_SEND -> if (intent.type == "text/plain") {
                val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!shared.isNullOrBlank()) pendingSharedText = shared
            }
            "com.x2tora.torabox.ACTION_SCAN_BARCODE",
            "com.x2tora.torabox.ACTION_ADD_SHIPMENT",
            "com.x2tora.torabox.ACTION_CLIPBOARD_TRACK" -> {
                pendingShortcutAction = intent.action
            }
        }
    }
}
