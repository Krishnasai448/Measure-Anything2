package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ar.ARCoreGLSurfaceView
import com.example.ar.ARCoreSurfaceController
import com.example.ar.ARSessionManager
import com.example.ar.CameraCaptureManager
import com.example.ar.SessionInitResult
import com.example.core.math.MeasurementEngine
import com.example.core.math.UnitConversionManager
import com.example.core.model.ArSupportState
import com.example.core.model.AreaUnit
import com.example.core.model.ConfidenceLevel
import com.example.core.model.DeviceCapabilities
import com.example.core.model.LinearUnit
import com.example.core.model.MeasurementMode
import com.example.core.model.ObjectAxisStep
import com.example.core.model.TrackingStatusKind
import com.example.ui.components.ConfidenceBadge
import com.example.ui.components.SaveMeasurementDialog
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.HudGlassDark
import com.example.ui.theme.HudLabelBg
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PrecisionCyan
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.WarningGold
import com.example.ui.viewmodel.ArMeasureUiState
import com.example.ui.viewmodel.ArMeasureViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ArMeasureScreen(
    mode: MeasurementMode,
    capabilities: DeviceCapabilities,
    defaultLinearUnit: LinearUnit,
    defaultAreaUnit: AreaUnit,
    showPlaneGrid: Boolean,
    showConfidenceWarnings: Boolean,
    hapticFeedback: Boolean,
    onRefreshCapabilities: () -> Unit,
    onBack: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenCompatibility: () -> Unit,
    onSavedToDetails: (Long) -> Unit,
    vm: ArMeasureViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val state by vm.uiState.collectAsStateWithLifecycle()

    var showSaveDialog by remember { mutableStateOf(false) }
    var glViewRef by remember { mutableStateOf<ARCoreGLSurfaceView?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshCapabilities() }

    LaunchedEffect(mode) {
        vm.configureMode(mode, defaultLinearUnit, defaultAreaUnit)
    }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearMessage()
        }
    }

    // If ARCore is unsupported or permission missing, render an honest, safe fallback screen
    if (!capabilities.cameraPermissionGranted ||
        capabilities.arSupportState != ArSupportState.SUPPORTED_INSTALLED ||
        !capabilities.hasRearCamera
    ) {
        ArUnavailableFallback(
            mode = mode,
            capabilities = capabilities,
            onRequestCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) },
            onOpenCompatibility = onOpenCompatibility,
            onBack = onBack
        )
        return
    }

    val sessionManager = remember(context) { ARSessionManager(context) }
    val surfaceController = remember(sessionManager) {
        ARCoreSurfaceController(
            sessionManager = sessionManager,
            onFrameStatus = { status -> vm.onFrameStatus(status) },
            onOverlayUpdated = { overlay -> vm.onOverlayUpdated(overlay) },
            onAnchorPlaced = { pos, source, confidence ->
                if (hapticFeedback) {
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                }
                vm.onAnchorPlaced(pos, source, confidence)
            },
            onAnchorPlaceFailed = { msg -> vm.showMessage(msg) }
        )
    }

    // Keep GL renderer state synchronized with ViewModel
    LaunchedEffect(state.points, state.mode, state.linearUnit, showPlaneGrid, state.isPolygonClosed) {
        surfaceController.updateRenderState(
            points = state.points,
            mode = state.mode,
            unit = state.linearUnit,
            showPlanes = showPlaneGrid,
            polygonClosed = state.isPolygonClosed
        )
    }

    // Proper ARCore Session lifecycle management tied to Compose LifecycleOwner
    DisposableEffect(lifecycleOwner, activity, sessionManager) {
        fun tryResume() {
            val act = activity ?: return
            when (val result = sessionManager.createOrResume(act)) {
                is SessionInitResult.Ready -> {
                    vm.setSessionError(null)
                    glViewRef?.onResume()
                }
                is SessionInitResult.InstallRequested -> {
                    vm.setSessionError("Installing Google Play Services for AR…")
                }
                is SessionInitResult.Error -> {
                    vm.setSessionError(result.message)
                }
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> tryResume()
                Lifecycle.Event.ON_PAUSE -> {
                    glViewRef?.onPause()
                    sessionManager.pause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            tryResume()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            surfaceController.releaseAllAnchors()
            glViewRef?.onPause()
            sessionManager.close()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // 1. Live ARCore Camera OpenGL Surface
        AndroidView(
            factory = { ctx ->
                ARCoreGLSurfaceView(ctx, surfaceController).also { glViewRef = it }
            },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        surfaceController.requestPlacePointAtReticle(offset.x, offset.y)
                    }
                }
        )

        // 2. Crisp Vector Overlay (Polygon fill, measurement lines, anchor dots, preview rubber-band)
        MeasurementOverlayCanvas(
            state = state,
            modifier = Modifier.fillMaxSize()
        )

        // 3. Floating measurement pill labels positioned directly on projected midpoints
        state.overlay.segments.forEach { seg ->
            if (seg.mid.isInFrontOfCamera && seg.label.isNotBlank()) {
                val pillColor = if (seg.isHeightAxis) PrecisionCyan else SignalAmber
                Surface(
                    color = HudLabelBg,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, pillColor.copy(alpha = 0.8f)),
                    modifier = Modifier.offset {
                        IntOffset(
                            (seg.mid.xPx - 56f).roundToInt(),
                            (seg.mid.yPx - 20f).roundToInt()
                        )
                    }
                ) {
                    Text(
                        text = seg.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 4. Center Precision Reticle
        CenterReticle(
            locked = state.overlay.crosshairLocked,
            isTracking = state.frameStatus.isTrackingReady,
            isHeightMode = mode == MeasurementMode.HEIGHT ||
                (mode == MeasurementMode.OBJECT && state.objectStep == ObjectAxisStep.HEIGHT),
            previewLabel = state.overlay.previewDistanceMeters?.let {
                UnitConversionManager.formatLinear(it, state.linearUnit)
            },
            modifier = Modifier.align(Alignment.Center)
        )

        // 5. Top HUD Chrome (Back, Headline Readout, Unit Switcher, Help)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = HudGlassDark,
                    shape = CircleShape
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                }

                // Live numeric readout card
                Surface(
                    color = HudGlassDark,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        1.dp,
                        if (state.frameStatus.isTrackingReady) SignalAmber.copy(alpha = 0.6f)
                        else Color.White.copy(alpha = 0.25f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = mode.displayTitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = PrecisionCyan
                        )
                        Text(
                            text = if (!state.frameStatus.isTrackingReady && state.points.isEmpty()) {
                                "Initializing…"
                            } else {
                                state.primaryHeadline
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = {
                            if (mode == MeasurementMode.AREA || (mode == MeasurementMode.ROOM && state.isPolygonClosed)) {
                                vm.cycleAreaUnit()
                            } else {
                                vm.cycleLinearUnit()
                            }
                        },
                        color = HudGlassDark,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("ar_unit_button")
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (mode == MeasurementMode.AREA || (mode == MeasurementMode.ROOM && state.isPolygonClosed)) {
                                    state.areaUnit.symbol
                                } else {
                                    state.linearUnit.symbol
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = SignalAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        color = HudGlassDark,
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = onOpenHelp,
                            modifier = Modifier.testTag("ar_help_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = "Help",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Tracking status & confidence strip
            TrackingStatusBanner(
                state = state,
                showConfidenceWarnings = showConfidenceWarnings,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            // Mode-specific guidance chips
            AnimatedVisibility(visible = mode == MeasurementMode.OBJECT) {
                ObjectAxisStepBar(state = state)
            }

            AnimatedVisibility(visible = mode == MeasurementMode.ROOM && state.roomSummary != null) {
                state.roomSummary?.let { room ->
                    RoomStatsStrip(
                        wallCount = room.walls.size,
                        perimeter = UnitConversionManager.formatLinear(room.perimeterMeters, state.linearUnit),
                        wallHeight = room.wallHeightMeters?.let {
                            UnitConversionManager.formatLinear(it, state.linearUnit)
                        },
                        isClosed = room.isClosed
                    )
                }
            }

            AnimatedVisibility(visible = mode == MeasurementMode.AREA && state.areaResult != null && !state.areaResult!!.isValid && state.points.size >= 3) {
                Surface(
                    color = AlertCoral.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = state.areaResult?.validationError?.message ?: "Invalid polygon",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Session error alert if ARCore hit an exception
            state.sessionError?.let { err ->
                Surface(
                    color = AlertCoral.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // 6. Bottom One-Handed Control Deck
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SnackbarHost(hostState = snackbarHostState)

            // Secondary mode actions (Close Loop / Capture Wall Height)
            if ((mode == MeasurementMode.AREA || mode == MeasurementMode.ROOM) &&
                state.points.size >= 3 && !state.isPolygonClosed
            ) {
                Button(
                    onClick = { vm.closePolygon() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrecisionCyan,
                        contentColor = Color(0xFF001A16)
                    ),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.height(48.dp).testTag("ar_close_loop_button")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Close Loop & Calculate Area", fontWeight = FontWeight.Bold)
                }
            } else if (mode == MeasurementMode.ROOM && state.isPolygonClosed && !state.awaitingWallHeightPair) {
                OutlinedButton(
                    onClick = { vm.startWallHeightCapture() },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = HudGlassDark,
                        contentColor = PrecisionCyan
                    ),
                    border = BorderStroke(1.dp, PrecisionCyan),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.height(48.dp).testTag("ar_wall_height_button")
                ) {
                    Icon(Icons.Default.Height, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.roomWallHeightMeters == null) "Measure Ceiling Height" else "Re-measure Height")
                }
            } else if (state.awaitingWallHeightPair) {
                OutlinedButton(
                    onClick = { vm.cancelWallHeightCapture() },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = HudGlassDark,
                        contentColor = AlertCoral
                    ),
                    border = BorderStroke(1.dp, AlertCoral),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cancel Wall Height")
                }
            }

            // Primary dock bar
            Surface(
                color = HudGlassDark,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row {
                        IconButton(
                            onClick = { vm.undo() },
                            enabled = state.canUndo,
                            modifier = Modifier.testTag("ar_undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo",
                                tint = if (state.canUndo) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                        }
                        IconButton(
                            onClick = { vm.redo() },
                            enabled = state.canRedo,
                            modifier = Modifier.testTag("ar_redo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = "Redo",
                                tint = if (state.canRedo) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                        }
                        IconButton(
                            onClick = { vm.clearPoints() },
                            enabled = state.points.isNotEmpty(),
                            modifier = Modifier.testTag("ar_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Clear points",
                                tint = if (state.points.isNotEmpty()) AlertCoral else Color.White.copy(alpha = 0.3f)
                            )
                        }
                    }

                    // Shutter / Place Anchor Button
                    Surface(
                        onClick = { surfaceController.requestPlacePointAtReticle() },
                        color = if (state.overlay.crosshairLocked) SignalAmber else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape,
                        border = BorderStroke(3.dp, Color.White),
                        modifier = Modifier.size(64.dp).testTag("ar_place_point_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Place measurement point",
                                tint = if (state.overlay.crosshairLocked) Color(0xFF1A1200) else Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = {
                                val targetView = glViewRef ?: return@IconButton
                                scope.launch {
                                    CameraCaptureManager.captureAndSave(
                                        context = context,
                                        surfaceView = targetView,
                                        overlay = state.overlay,
                                        headlineText = state.primaryHeadline
                                    ).onSuccess { path ->
                                        vm.onScreenshotCaptured(path)
                                    }.onFailure { err ->
                                        vm.showMessage(err.message ?: "Capture failed")
                                    }
                                }
                            },
                            modifier = Modifier.testTag("ar_capture_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = "Capture screenshot",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = { showSaveDialog = true },
                            enabled = state.canSave,
                            modifier = Modifier.testTag("ar_save_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = "Save measurement",
                                tint = if (state.canSave) PrecisionCyan else Color.White.copy(alpha = 0.3f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        SaveMeasurementDialog(
            defaultName = "${mode.displayTitle} - ${state.primaryHeadline}",
            summaryLine = state.primaryHeadline,
            onDismiss = { showSaveDialog = false },
            onConfirm = { name, notes ->
                showSaveDialog = false
                vm.saveCurrentMeasurement(name, notes) { savedId ->
                    onSavedToDetails(savedId)
                }
            }
        )
    }
}

@Composable
private fun MeasurementOverlayCanvas(
    state: ArMeasureUiState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val overlay = state.overlay

        // Polygon fill
        if (overlay.polygonFillPoints.size >= 3 && overlay.polygonFillPoints.all { it.isInFrontOfCamera }) {
            val fillColor = if (state.areaResult?.isValid == false) {
                AlertCoral.copy(alpha = 0.22f)
            } else {
                PrecisionCyan.copy(alpha = 0.20f)
            }
            val path = Path().apply {
                moveTo(overlay.polygonFillPoints[0].xPx, overlay.polygonFillPoints[0].yPx)
                for (i in 1 until overlay.polygonFillPoints.size) {
                    lineTo(overlay.polygonFillPoints[i].xPx, overlay.polygonFillPoints[i].yPx)
                }
                close()
            }
            drawPath(path = path, color = fillColor)
        }

        // Live preview dashed rubber-band line from last anchor to center reticle
        val previewStart = overlay.previewStart
        if (previewStart != null && previewStart.isInFrontOfCamera) {
            drawLine(
                color = if (overlay.previewIsVertical) PrecisionCyan.copy(alpha = 0.85f) else SignalAmber.copy(alpha = 0.85f),
                start = Offset(previewStart.xPx, previewStart.yPx),
                end = Offset(size.width * 0.5f, size.height * 0.5f),
                strokeWidth = 5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f)),
                cap = StrokeCap.Round
            )
        }

        // Completed measurement segments
        overlay.segments.forEach { seg ->
            if (seg.start.isInFrontOfCamera && seg.end.isInFrontOfCamera) {
                drawLine(
                    color = if (seg.isHeightAxis) PrecisionCyan else SignalAmber,
                    start = Offset(seg.start.xPx, seg.start.yPx),
                    end = Offset(seg.end.xPx, seg.end.yPx),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round,
                    pathEffect = if (seg.isClosingSegment) {
                        PathEffect.dashPathEffect(floatArrayOf(18f, 10f))
                    } else null
                )
            }
        }

        // Anchor point dots
        overlay.points.forEach { (point, sp) ->
            if (sp.isInFrontOfCamera) {
                val dotColor = when (point.confidence) {
                    ConfidenceLevel.HIGH -> SignalAmber
                    ConfidenceLevel.MEDIUM -> WarningGold
                    ConfidenceLevel.LOW -> AlertCoral
                }
                drawCircle(
                    color = Color.White,
                    radius = 14f,
                    center = Offset(sp.xPx, sp.yPx)
                )
                drawCircle(
                    color = dotColor,
                    radius = 8.5f,
                    center = Offset(sp.xPx, sp.yPx)
                )
            }
        }
    }
}

@Composable
private fun CenterReticle(
    locked: Boolean,
    isTracking: Boolean,
    isHeightMode: Boolean,
    previewLabel: String?,
    modifier: Modifier = Modifier
) {
    val ringColor = when {
        !isTracking -> Color.White.copy(alpha = 0.45f)
        locked && isHeightMode -> PrecisionCyan
        locked -> SignalAmber
        else -> Color.White.copy(alpha = 0.8f)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!previewLabel.isNullOrBlank()) {
            Surface(
                color = HudLabelBg,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, ringColor)
            ) {
                Text(
                    text = previewLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = ringColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        Canvas(modifier = Modifier.size(44.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = ringColor,
                radius = size.minDimension * 0.42f,
                center = center,
                style = Stroke(width = if (locked) 3.5f else 2.2f)
            )
            drawCircle(
                color = ringColor,
                radius = if (locked) 5.5f else 3.5f,
                center = center
            )
        }
    }
}

@Composable
private fun TrackingStatusBanner(
    state: ArMeasureUiState,
    showConfidenceWarnings: Boolean,
    modifier: Modifier = Modifier
) {
    val status = state.frameStatus
    val tint = when (status.statusKind) {
        TrackingStatusKind.SURFACE_LOCKED -> PrecisionCyan
        TrackingStatusKind.SCANNING_SURFACES,
        TrackingStatusKind.NO_SURFACE_AT_RETICLE,
        TrackingStatusKind.INITIALIZING -> SignalAmber
        TrackingStatusKind.INSUFFICIENT_LIGHT,
        TrackingStatusKind.EXCESSIVE_MOTION,
        TrackingStatusKind.INSUFFICIENT_FEATURES,
        TrackingStatusKind.TRACKING_LOST,
        TrackingStatusKind.CAMERA_UNAVAILABLE,
        TrackingStatusKind.AR_UNAVAILABLE -> AlertCoral
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = HudGlassDark,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, tint.copy(alpha = 0.55f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(tint, CircleShape)
                )
                Text(
                    text = status.message,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
        if (showConfidenceWarnings && status.confidenceAtReticle != null) {
            ConfidenceBadge(confidence = status.confidenceAtReticle)
        }
    }
}

@Composable
private fun ObjectAxisStepBar(state: ArMeasureUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        val steps = listOf(ObjectAxisStep.LENGTH, ObjectAxisStep.WIDTH, ObjectAxisStep.HEIGHT)
        steps.forEach { step ->
            val active = state.objectStep == step
            val done = when (step) {
                ObjectAxisStep.LENGTH -> state.objectDimensions?.lengthMeters != null
                ObjectAxisStep.WIDTH -> state.objectDimensions?.widthMeters != null
                ObjectAxisStep.HEIGHT -> state.objectDimensions?.heightMeters != null
                ObjectAxisStep.COMPLETE -> true
            }
            val color = when {
                done -> PrecisionCyan
                active -> SignalAmber
                else -> Color.White.copy(alpha = 0.45f)
            }
            Surface(
                color = HudGlassDark,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, color.copy(alpha = 0.8f))
            ) {
                Text(
                    text = "${step.shortCode}: ${step.title}",
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    fontWeight = if (active || done) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun RoomStatsStrip(
    wallCount: Int,
    perimeter: String,
    wallHeight: String?,
    isClosed: Boolean
) {
    Surface(
        color = HudGlassDark,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, PrecisionCyan.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "$wallCount wall${if (wallCount == 1) "" else "s"}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
            Text(
                text = "Perim $perimeter",
                style = MaterialTheme.typography.labelSmall,
                color = SignalAmber
            )
            wallHeight?.let {
                Text(
                    text = "H $it",
                    style = MaterialTheme.typography.labelSmall,
                    color = PrecisionCyan
                )
            }
            if (isClosed) {
                Text(
                    text = "Closed",
                    style = MaterialTheme.typography.labelSmall,
                    color = PrecisionCyan,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ArUnavailableFallback(
    mode: MeasurementMode,
    capabilities: DeviceCapabilities,
    onRequestCamera: () -> Unit,
    onOpenCompatibility: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                color = AlertCoral.copy(alpha = 0.14f),
                shape = CircleShape,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (!capabilities.cameraPermissionGranted) {
                            Icons.Default.CameraAlt
                        } else {
                            Icons.Default.Warning
                        },
                        contentDescription = null,
                        tint = if (!capabilities.cameraPermissionGranted) SignalAmber else AlertCoral,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Text(
                text = mode.displayTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Text(
                text = when {
                    !capabilities.cameraPermissionGranted ->
                        "Camera permission is required to initialize ARCore and place real-world measurement points."
                    capabilities.arSupportState == ArSupportState.SUPPORTED_NOT_INSTALLED ->
                        "Install Google Play Services for AR to unlock live ARCore measurements on this device."
                    capabilities.arSupportState == ArSupportState.SUPPORTED_APK_TOO_OLD ->
                        "Update Google Play Services for AR to enable stable plane detection and measuring."
                    capabilities.arSupportState == ArSupportState.UNSUPPORTED_DEVICE ->
                        "This device is not certified for ARCore, so live camera measuring is unavailable. Unit Converter and saved History remain fully usable offline."
                    else ->
                        "ARCore is not currently available on this device. Review compatibility details to resolve."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF9AA8BC),
                textAlign = TextAlign.Center
            )
            if (!capabilities.cameraPermissionGranted) {
                Button(
                    onClick = onRequestCamera,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalAmber,
                        contentColor = Color(0xFF1A1200)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(50.dp).testTag("fallback_grant_camera_button")
                ) {
                    Text("Grant Camera Permission", fontWeight = FontWeight.Bold)
                }
            }
            Button(
                onClick = onOpenCompatibility,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(50.dp)
            ) {
                Text("Open Compatibility Check")
            }
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Back to Home", color = Color.White)
            }
        }
    }
}
