package com.x2tora.torabox

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.animation.doOnEnd
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.x2tora.torabox.model.ThemeOption
import com.x2tora.torabox.notification.NotificationHelper
import com.x2tora.torabox.security.BiometricAuthHelper
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.screens.MainScaffoldScreen
import com.x2tora.torabox.ui.theme.ToraBoxTheme
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHeroCard
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.viewmodel.ToraBoxViewModel
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme

class MainActivity : FragmentActivity() {
    private var pendingSharedText by mutableStateOf<String?>(null)
    private var pendingShipmentId by mutableStateOf<String?>(null)
    private var pendingShortcutAction by mutableStateOf<String?>(null)
    @Volatile
    private var isInitialStateLoaded: Boolean = false

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        registerDynamicShortcuts()
        consumeIntent(intent)
        val splashDeadlineMs = SystemClock.elapsedRealtime() + if (savedInstanceState == null) 450L else 0L
        val maxSplashWaitMs = SystemClock.elapsedRealtime() + 1_500L
        splashScreen.setKeepOnScreenCondition {
            val now = SystemClock.elapsedRealtime()
            now < splashDeadlineMs || (!isInitialStateLoaded && now < maxSplashWaitMs)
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
            val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
            LaunchedEffect(isLoaded) {
                if (isLoaded) isInitialStateLoaded = true
            }
            val systemDark = isSystemInDarkTheme()
            val effectiveDark = when (state.settings.themeOption) {
                ThemeOption.SYSTEM -> systemDark
                ThemeOption.LIGHT -> false
                ThemeOption.DARK -> true
            }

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

                val needsLock = isLoaded &&
                    state.settings.biometricLockEnabled &&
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

                if (!isLoaded) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(IrisTheme.colors.background)
                    )
                } else if (needsLock) {
                    val colors = IrisTheme.colors
                    val statusColors = ToraStatusTheme.colors
                    val typo = ToraIrisTheme.typography
                    val shapes = ToraIrisTheme.shapes
                    val spacing = ToraIrisTheme.spacing
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.background)
                            .padding(spacing.xl),
                        contentAlignment = Alignment.Center
                    ) {
                        ToraHeroCard(
                            accentColor = colors.accent,
                            shape = shapes.xl,
                            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
                            contentPadding = PaddingValues(spacing.xl)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(shapes.md)
                                        .background(statusColors.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ToraDuotoneIcon(
                                        icon = SolarBoldDuotoneIcons.Lock,
                                        contentDescription = null,
                                        size = 30.dp,
                                        primaryColor = colors.accent,
                                        secondaryColor = colors.accent,
                                        secondaryAlpha = 0.35f
                                    )
                                }
                                IrisText(
                                    text = stringResource(R.string.lock_title),
                                    style = typo.titleLarge,
                                    color = colors.content,
                                    textAlign = TextAlign.Center
                                )
                                IrisText(
                                    text = stringResource(R.string.lock_subtitle),
                                    style = typo.bodySmall,
                                    color = colors.contentSecondary,
                                    textAlign = TextAlign.Center
                                )
                                IrisPrimaryButton(
                                    text = stringResource(R.string.lock_unlock_button),
                                    onClick = {
                                        BiometricAuthHelper.authenticate(
                                            activity = this@MainActivity,
                                            onSuccess = { viewModel.markBiometricUnlocked() },
                                            onError = {}
                                        )
                                    },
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

    private fun registerDynamicShortcuts() {
        val icon = IconCompat.createWithResource(this, R.mipmap.ic_launcher)
        val shortcuts = listOf(
            ShortcutInfoCompat.Builder(this, "scan_barcode")
                .setShortLabel(getString(R.string.shortcut_scan_short))
                .setLongLabel(getString(R.string.shortcut_scan_long))
                .setIcon(icon)
                .setIntent(
                    Intent("com.x2tora.torabox.ACTION_SCAN_BARCODE")
                        .setClass(this, MainActivity::class.java)
                )
                .build(),
            ShortcutInfoCompat.Builder(this, "add_manual")
                .setShortLabel(getString(R.string.shortcut_add_short))
                .setLongLabel(getString(R.string.shortcut_add_long))
                .setIcon(icon)
                .setIntent(
                    Intent("com.x2tora.torabox.ACTION_ADD_SHIPMENT")
                        .setClass(this, MainActivity::class.java)
                )
                .build(),
            ShortcutInfoCompat.Builder(this, "clipboard_track")
                .setShortLabel(getString(R.string.shortcut_clipboard_short))
                .setLongLabel(getString(R.string.shortcut_clipboard_long))
                .setIcon(icon)
                .setIntent(
                    Intent("com.x2tora.torabox.ACTION_CLIPBOARD_TRACK")
                        .setClass(this, MainActivity::class.java)
                )
                .build()
        )
        runCatching { ShortcutManagerCompat.setDynamicShortcuts(this, shortcuts) }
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
