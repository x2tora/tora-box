package com.x2tora.torabox.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.x2tora.torabox.R
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHeroCard
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraSurfaceCard
import dev.irisui.buttons.IconButtonStyle
import dev.irisui.buttons.IrisIconButton
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.core.IrisIcons
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.LocalColorOSHaptics
import dev.irisui.effects.TouchDragAxes
import dev.irisui.effects.irisClickable
import dev.irisui.effects.touchMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

private fun createParcelBarcodeScanner(): BarcodeScanner {
    val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(
            Barcode.FORMAT_CODE_128,
            Barcode.FORMAT_CODE_39,
            Barcode.FORMAT_ITF,
            Barcode.FORMAT_EAN_13,
            Barcode.FORMAT_CODABAR,
            Barcode.FORMAT_QR_CODE
        )
        .build()
    return BarcodeScanning.getClient(options)
}

@Composable
fun BarcodeScannerScreen(
    onBarcodeDetected: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val irisHaptics = LocalColorOSHaptics.current
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = IrisTheme.shapes
    val density = LocalDensity.current

    val flashCd = stringResource(R.string.scanner_flash_cd)
    val flashOnState = stringResource(R.string.scanner_flash_on)
    val flashOffState = stringResource(R.string.scanner_flash_off)
    val galleryNoCodeMsg = stringResource(R.string.scanner_gallery_no_code)
    val galleryErrorMsg = stringResource(R.string.scanner_gallery_error)
    val cameraInitErrorFmt = stringResource(R.string.scanner_camera_error_init)
    val cameraBindErrorMsg = stringResource(R.string.scanner_camera_error_bind)

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var lastScannedPreview by remember { mutableStateOf<String?>(null) }
    var errorBannerText by remember { mutableStateOf<String?>(null) }
    var focusIndicatorOffset by remember { mutableStateOf<Offset?>(null) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var showZoomBadge by remember { mutableStateOf(false) }
    val deliveredOnce = remember { AtomicBoolean(false) }

    val handleRawBarcode: (String) -> Boolean = { raw ->
        val parsed = WaybillDetector.parseNotificationText(raw).waybillNumber
            .ifBlank { WaybillDetector.normalizeWaybill(raw) }
        if (parsed.length >= 6 && parsed.any(Char::isDigit)) {
            errorBannerText = null
            lastScannedPreview = parsed
            if (deliveredOnce.compareAndSet(false, true)) {
                irisHaptics.perform(IrisHaptic.Confirm)
                onBarcodeDetected(parsed)
            }
            true
        } else {
            false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) errorBannerText = null
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                scanBarcodeFromGalleryUri(
                    context = context,
                    uri = uri,
                    onSuccess = { raw ->
                        if (!handleRawBarcode(raw)) {
                            errorBannerText = galleryNoCodeMsg
                        }
                    },
                    onNotFound = {
                        errorBannerText = galleryNoCodeMsg
                    },
                    onFailure = {
                        errorBannerText = galleryErrorMsg
                    }
                )
            }
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted && !hasCameraPermission) {
                        hasCameraPermission = true
                        errorBannerText = null
                    } else if (!granted && hasCameraPermission) {
                        hasCameraPermission = false
                        torchEnabled = false
                        boundCamera = null
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    torchEnabled = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val hasFlashUnit = boundCamera?.cameraInfo?.hasFlashUnit() == true
    LaunchedEffect(hasFlashUnit) {
        if (!hasFlashUnit) torchEnabled = false
    }

    LaunchedEffect(torchEnabled, boundCamera, hasFlashUnit) {
        if (hasFlashUnit) {
            runCatching { boundCamera?.cameraControl?.enableTorch(torchEnabled) }
        }
    }

    LaunchedEffect(focusIndicatorOffset) {
        if (focusIndicatorOffset != null) {
            delay(900L)
            focusIndicatorOffset = null
        }
    }

    LaunchedEffect(showZoomBadge, zoomRatio) {
        if (showZoomBadge) {
            delay(1_200L)
            showZoomBadge = false
        }
    }

    val openGallery: () -> Unit = {
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasCameraPermission) {
            CameraBarcodePreview(
                lifecycleOwner = lifecycleOwner,
                onCameraBound = { camera ->
                    boundCamera = camera
                    if (camera != null) {
                        errorBannerText = null
                        zoomRatio = camera.cameraInfo.zoomState.value?.zoomRatio ?: 1f
                    }
                },
                onError = { isInitError, detail ->
                    errorBannerText = if (isInitError) {
                        String.format(cameraInitErrorFmt, detail)
                    } else {
                        cameraBindErrorMsg
                    }
                },
                onTapFocus = { offset ->
                    focusIndicatorOffset = offset
                },
                onZoomChanged = { nextZoom ->
                    zoomRatio = nextZoom
                    showZoomBadge = true
                },
                onRawBarcode = { raw ->
                    handleRawBarcode(raw)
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

            focusIndicatorOffset?.let { pt ->
                val ringSizePx = with(density) { 64.dp.toPx() }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (pt.x - ringSizePx / 2f).roundToInt(),
                                (pt.y - ringSizePx / 2f).roundToInt()
                            )
                        }
                        .size(64.dp)
                        .border(2.dp, colors.accent, CircleShape)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IrisIconButton(
                        icon = IrisIcons.Back,
                        onClick = onBack,
                        contentDescription = "뒤로",
                        style = IconButtonStyle.Plain,
                        tint = Color.White,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ToraIrisTheme.colors.scannerBackdrop)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .touchMotion(shape = shapes.pill, dragAxes = TouchDragAxes.None)
                                .clip(shapes.pill)
                                .background(ToraIrisTheme.colors.scannerBackdrop, shapes.pill)
                                .irisClickable(onClick = openGallery)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            IrisText(
                                text = stringResource(R.string.scanner_gallery),
                                style = typo.label,
                                color = Color.White,
                                maxLines = 1
                            )
                        }

                        if (hasFlashUnit) {
                            Box(
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .semantics {
                                        contentDescription = flashCd
                                        stateDescription = if (torchEnabled) flashOnState else flashOffState
                                        role = Role.Button
                                    }
                                    .touchMotion(shape = shapes.pill, dragAxes = TouchDragAxes.None)
                                    .clip(shapes.pill)
                                    .background(
                                        if (torchEnabled) colors.accent else ToraIrisTheme.colors.scannerBackdrop,
                                        shapes.pill
                                    )
                                    .irisClickable(onClick = { torchEnabled = !torchEnabled })
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                IrisText(
                                    text = if (torchEnabled) {
                                        stringResource(R.string.scanner_flash_turn_off)
                                    } else {
                                        stringResource(R.string.scanner_flash_turn_on)
                                    },
                                    style = typo.label,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                errorBannerText?.let { errText ->
                    ScannerErrorBanner(message = errText)
                }

                if (showZoomBadge) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(shapes.pill)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        IrisText(
                            text = stringResource(R.string.scanner_zoom_badge, zoomRatio),
                            style = typo.numericCaption,
                            color = Color.White
                        )
                    }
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
                            text = stringResource(R.string.scanner_title),
                            style = ToraIrisTheme.typography.titleMedium,
                            color = Color.White
                        )
                        IrisText(
                            text = lastScannedPreview?.let {
                                stringResource(R.string.scanner_detected, it)
                            } ?: stringResource(R.string.scanner_guide),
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
                            text = stringResource(R.string.scanner_permission_title),
                            style = ToraIrisTheme.typography.titleLarge,
                            color = colors.content,
                            textAlign = TextAlign.Center
                        )
                        IrisText(
                            text = stringResource(R.string.scanner_permission_desc),
                            style = ToraIrisTheme.typography.bodySmall,
                            color = colors.contentSecondary,
                            textAlign = TextAlign.Center
                        )
                        errorBannerText?.let { errText ->
                            ScannerErrorBanner(message = errText)
                        }
                        Spacer(modifier = Modifier.height(ToraIrisTheme.spacing.xxs))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ToraIrisTheme.spacing.xs)
                        ) {
                            IrisSecondaryButton(
                                text = stringResource(R.string.action_close),
                                onClick = onBack,
                                modifier = Modifier.weight(1f)
                            )
                            IrisPrimaryButton(
                                text = stringResource(R.string.scanner_permission_allow),
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ToraIrisTheme.spacing.xs)
                        ) {
                            IrisSecondaryButton(
                                text = stringResource(R.string.scanner_open_app_settings),
                                compact = true,
                                onClick = {
                                    runCatching {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        ).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            IrisSecondaryButton(
                                text = stringResource(R.string.scanner_gallery),
                                compact = true,
                                onClick = openGallery,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerErrorBanner(message: String) {
    val colors = IrisTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shapes.md)
            .background(colors.destructiveContainer.copy(alpha = 0.94f))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        IrisText(
            text = message,
            style = typo.captionStrong,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private suspend fun scanBarcodeFromGalleryUri(
    context: Context,
    uri: Uri,
    onSuccess: (String) -> Unit,
    onNotFound: () -> Unit,
    onFailure: () -> Unit
) {
    val inputImage = withContext(Dispatchers.IO) {
        runCatching { InputImage.fromFilePath(context, uri) }.getOrNull()
    }
    if (inputImage == null) {
        onFailure()
        return
    }
    val scanner = createParcelBarcodeScanner()
    scanner.process(inputImage)
        .addOnSuccessListener { barcodes ->
            val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
            if (raw != null) onSuccess(raw) else onNotFound()
        }
        .addOnFailureListener {
            onFailure()
        }
        .addOnCompleteListener {
            runCatching { scanner.close() }
        }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraBarcodePreview(
    lifecycleOwner: LifecycleOwner,
    onCameraBound: (Camera?) -> Unit,
    onError: (isInitError: Boolean, detail: String) -> Unit,
    onTapFocus: (Offset) -> Unit,
    onZoomChanged: (Float) -> Unit,
    onRawBarcode: (String) -> Unit
) {
    val context = LocalContext.current
    val previewView = remember { PreviewView(context) }
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember { createParcelBarcodeScanner() }
    val isDisposed = remember { AtomicBoolean(false) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var boundCameraRef by remember { mutableStateOf<Camera?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            isDisposed.set(true)
            runCatching { cameraProviderRef?.unbindAll() }
            cameraProviderRef = null
            boundCameraRef = null
            onCameraBound(null)
            runCatching { analyzerExecutor.shutdown() }
            runCatching { scanner.close() }
        }
    }

    DisposableEffect(lifecycleOwner) {
        var bindingCancelled = false
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            if (bindingCancelled || isDisposed.get()) return@addListener
            val providerResult = runCatching { cameraProviderFuture.get() }
            val cameraProvider = providerResult.getOrNull()
            if (cameraProvider == null) {
                val detail = providerResult.exceptionOrNull()?.localizedMessage ?: "CameraX"
                onError(true, detail)
                return@addListener
            }
            cameraProviderRef = cameraProvider
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { imageAnalysis ->
                    imageAnalysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                        if (bindingCancelled || isDisposed.get()) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val mediaImage = imageProxy.image
                        if (mediaImage == null) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val image = InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees
                        )
                        runCatching {
                            scanner.process(image)
                                .addOnSuccessListener { barcodes ->
                                    barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                                        ?.rawValue
                                        ?.let(onRawBarcode)
                                }
                                .addOnCompleteListener {
                                    imageProxy.close()
                                }
                        }.onFailure {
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
                boundCameraRef = camera
                onCameraBound(camera)
            }.onFailure { err ->
                onError(false, err.localizedMessage.orEmpty())
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            bindingCancelled = true
            runCatching { cameraProviderRef?.unbindAll() }
            boundCameraRef = null
            onCameraBound(null)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(boundCameraRef) {
                    detectTapGestures { offset ->
                        val cam = boundCameraRef ?: return@detectTapGestures
                        runCatching {
                            val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                            val action = FocusMeteringAction.Builder(
                                point,
                                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                            )
                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                .build()
                            cam.cameraControl.startFocusAndMetering(action)
                            onTapFocus(offset)
                        }
                    }
                }
                .pointerInput(boundCameraRef) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom == 1f) return@detectTransformGestures
                        val cam = boundCameraRef ?: return@detectTransformGestures
                        val zoomState = cam.cameraInfo.zoomState.value ?: return@detectTransformGestures
                        val nextZoom = (zoomState.zoomRatio * zoom)
                            .coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
                        runCatching {
                            cam.cameraControl.setZoomRatio(nextZoom)
                            onZoomChanged(nextZoom)
                        }
                    }
                }
        )
    }
}
