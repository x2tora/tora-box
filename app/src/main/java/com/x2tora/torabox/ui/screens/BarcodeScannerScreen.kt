package com.x2tora.torabox.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHeroCard
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraSurfaceCard
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.LocalColorOSHaptics
import dev.irisui.effects.TouchDragAxes
import dev.irisui.effects.glass
import dev.irisui.effects.irisClickable
import dev.irisui.effects.touchMotion
import dev.irisui.navigation.IrisBackButton
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun BarcodeScannerScreen(
    onBarcodeDetected: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val irisHaptics = LocalColorOSHaptics.current
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = IrisTheme.shapes

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var lastScannedPreview by remember { mutableStateOf<String?>(null) }
    val deliveredOnce = remember { AtomicBoolean(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(torchEnabled, boundCamera) {
        boundCamera?.cameraControl?.enableTorch(torchEnabled)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasCameraPermission) {
            CameraBarcodePreview(
                lifecycleOwner = lifecycleOwner,
                onCameraBound = { boundCamera = it },
                onRawBarcode = { raw ->
                    val parsed = WaybillDetector.parseNotificationText(raw).waybillNumber
                        .ifBlank { WaybillDetector.normalizeWaybill(raw) }
                    if (parsed.length >= 6 && parsed.any(Char::isDigit)) {
                        lastScannedPreview = parsed
                        if (deliveredOnce.compareAndSet(false, true)) {
                            irisHaptics.perform(IrisHaptic.Confirm)
                            onBarcodeDetected(parsed)
                        }
                    }
                }
            )

            val accent = colors.accent
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            ) {
                drawRect(Color.Black.copy(alpha = 0.56f))
                val boxWidth = size.width * 0.78f
                val boxHeight = (boxWidth * 0.52f).coerceAtMost(size.height * 0.38f)
                val left = (size.width - boxWidth) / 2f
                val top = (size.height - boxHeight) / 2f - 30.dp.toPx()
                val radius = 24.dp.toPx()

                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(left, top),
                    size = Size(boxWidth, boxHeight),
                    cornerRadius = CornerRadius(radius, radius),
                    blendMode = BlendMode.Clear
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(left, top),
                    size = Size(boxWidth, boxHeight),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IrisBackButton(onClick = onBack)

                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics {
                            contentDescription = "카메라 플래시"
                            stateDescription = if (torchEnabled) "켜짐" else "꺼짐"
                            role = Role.Button
                        }
                        .touchMotion(shape = shapes.pill, dragAxes = TouchDragAxes.None)
                        .then(
                            if (torchEnabled) {
                                Modifier
                                    .clip(shapes.pill)
                                    .background(colors.accent, shapes.pill)
                            } else {
                                Modifier.glass(shapes.pill, GlassDefaults.bottomBar())
                            }
                        )
                        .irisClickable(onClick = { torchEnabled = !torchEnabled })
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    IrisText(
                        text = if (torchEnabled) "플래시 끄기" else "플래시 켜기",
                        style = typo.label,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = ToraIrisTheme.spacing.xl, vertical = ToraIrisTheme.spacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ToraHeroCard(
                    accentColor = colors.accent,
                    shape = ToraIrisTheme.shapes.xl,
                    containerColor = ToraIrisTheme.colors.scannerBackdrop,
                    contentPadding = PaddingValues(horizontal = ToraIrisTheme.spacing.lg, vertical = ToraIrisTheme.spacing.sm)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(ToraIrisTheme.spacing.xxs)
                    ) {
                        IrisText(
                            text = "운송장 바코드 · QR 스캔",
                            style = ToraIrisTheme.typography.titleMedium,
                            color = Color.White
                        )
                        IrisText(
                            text = lastScannedPreview?.let { "감지됨: $it" }
                                ?: "사각형 프레임 안에 택배 상자의 바코드를 맞춰 주세요",
                            style = ToraIrisTheme.typography.numericCaption.copy(fontWeight = FontWeight.Normal),
                            color = Color.White.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .padding(ToraIrisTheme.spacing.xl),
                contentAlignment = Alignment.Center
            ) {
                ToraSurfaceCard(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(ToraIrisTheme.spacing.xl)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(ToraIrisTheme.spacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(ToraIrisTheme.shapes.md)
                                .background(statusColors.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            ToraDuotoneIcon(
                                icon = SolarBoldDuotoneIcons.BarcodeScan,
                                contentDescription = null,
                                size = 32.dp,
                                primaryColor = colors.accent,
                                secondaryColor = colors.accent
                            )
                        }
                        IrisText(
                            text = "카메라 권한이 필요합니다",
                            style = ToraIrisTheme.typography.titleLarge,
                            color = colors.content,
                            textAlign = TextAlign.Center
                        )
                        IrisText(
                            text = "택배 상자나 영수증의 바코드·QR 코드를 스캔해 송장번호를 바로 입력하려면 카메라 권한을 허용해 주세요",
                            style = ToraIrisTheme.typography.bodySmall,
                            color = colors.contentSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(ToraIrisTheme.spacing.xxs))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ToraIrisTheme.spacing.xs)
                        ) {
                            IrisSecondaryButton(
                                text = "닫기",
                                onClick = onBack,
                                modifier = Modifier.weight(1f)
                            )
                            IrisPrimaryButton(
                                text = "권한 허용",
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraBarcodePreview(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onCameraBound: (Camera) -> Unit,
    onRawBarcode: (String) -> Unit
) {
    val context = LocalContext.current
    val previewView = remember { PreviewView(context) }
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember { BarcodeScanning.getClient() }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { scanner.close() }
            runCatching { analyzerExecutor.shutdown() }
        }
    }

    LaunchedEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: return@addListener
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { imageAnalysis ->
                    imageAnalysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                        val mediaImage = imageProxy.image
                        if (mediaImage == null) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val image = InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees
                        )
                        scanner.process(image)
                            .addOnSuccessListener { barcodes ->
                                barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                                    ?.rawValue
                                    ?.let(onRawBarcode)
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    }
                }

            runCatching {
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
                onCameraBound(camera)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}
