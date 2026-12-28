package com.example.ar

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.core.math.MeasurementEngine
import com.example.core.math.UnitConversionManager
import com.example.core.model.ARFrameStatus
import com.example.core.model.ConfidenceLevel
import com.example.core.model.LinearUnit
import com.example.core.model.MeasurementMode
import com.example.core.model.MeasurementPoint
import com.example.core.model.PointSource
import com.example.core.model.ProjectedFrameOverlay
import com.example.core.model.ProjectedSegmentOverlay
import com.example.core.model.ScreenPoint
import com.example.core.model.Vec3
import com.google.ar.core.Anchor
import com.google.ar.core.Camera
import com.google.ar.core.Frame
import com.google.ar.core.TrackingState
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * Bridge connecting the real ARCore GLSurfaceView thread to Compose state cleanly.
 * Renders the live camera feed and detected planes in OpenGL ES, anchors every placed
 * point to a real ARCore Anchor for drift-resistant tracking, and projects 3D points
 * to screen coordinates so Compose renders razor-sharp lines and floating measurement pills.
 */
class ARCoreSurfaceController(
    private val sessionManager: ARSessionManager,
    private val onFrameStatus: (ARFrameStatus) -> Unit,
    private val onOverlayUpdated: (ProjectedFrameOverlay) -> Unit,
    private val onAnchorPlaced: (Vec3, PointSource, ConfidenceLevel) -> Unit,
    private val onAnchorPlaceFailed: (String) -> Unit
) : GLSurfaceView.Renderer {

    private val backgroundRenderer = BackgroundCameraRenderer()
    private val planeRenderer = ARPlaneRenderer()

    private var viewportWidth = 1
    private var viewportHeight = 1

    private val viewMatrix = FloatArray(16)
    private val projectionMatrix = FloatArray(16)
    private val viewProjMatrix = FloatArray(16)

    // Real ARCore anchors keyed by MeasurementPoint ID so world drift correction stays live
    private val anchors = ConcurrentHashMap<Long, Anchor>()
    private val pendingAnchors = ConcurrentLinkedQueue<Anchor>()
    private val pendingPlaceTap = AtomicBoolean(false)
    @Volatile private var pendingTapX = -1f
    @Volatile private var pendingTapY = -1f

    @Volatile private var activePoints: List<MeasurementPoint> = emptyList()
    @Volatile private var activeMode: MeasurementMode = MeasurementMode.QUICK
    @Volatile private var activeUnit: LinearUnit = LinearUnit.CENTIMETERS
    @Volatile private var showPlaneGrid: Boolean = true
    @Volatile private var isPolygonClosed: Boolean = false

    private var frameCounter = 0

    fun requestPlacePointAtReticle(screenX: Float = -1f, screenY: Float = -1f) {
        pendingTapX = screenX
        pendingTapY = screenY
        pendingPlaceTap.set(true)
    }

    fun updateRenderState(
        points: List<MeasurementPoint>,
        mode: MeasurementMode,
        unit: LinearUnit,
        showPlanes: Boolean,
        polygonClosed: Boolean
    ) {
        // Bind newly added points in order to queued real ARCore anchors created on the GL thread
        val unboundPoints = points.filter { !anchors.containsKey(it.id) }.sortedBy { it.id }
        for (point in unboundPoints) {
            val anchor = pendingAnchors.poll() ?: break
            anchors[point.id] = anchor
        }

        // Release anchors removed by Undo / Clear
        val validIds = points.mapTo(mutableSetOf()) { it.id }
        val iterator = anchors.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.key !in validIds) {
                runCatching { entry.value.detach() }
                iterator.remove()
            }
        }

        activePoints = points
        activeMode = mode
        activeUnit = unit
        showPlaneGrid = showPlanes
        isPolygonClosed = polygonClosed
    }

    fun releaseAllAnchors() {
        anchors.values.forEach { anchor -> runCatching { anchor.detach() } }
        anchors.clear()
        while (true) {
            val anchor = pendingAnchors.poll() ?: break
            runCatching { anchor.detach() }
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.043f, 0.055f, 0.071f, 1.0f)
        backgroundRenderer.createOnGlThread()
        planeRenderer.createOnGlThread()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
        sessionManager.updateDisplayGeometry(viewportWidth, viewportHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val session = sessionManager.session ?: return

        try {
            session.setCameraTextureName(backgroundRenderer.textureId)
            val frame: Frame = session.update()
            val camera: Camera = frame.camera

            // Render real live camera image
            backgroundRenderer.draw(frame)

            camera.getViewMatrix(viewMatrix, 0)
            camera.getProjectionMatrix(projectionMatrix, 0, 0.05f, 100.0f)
            Matrix.multiplyMM(viewProjMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

            val planeSnap = PlaneDetectionManager.snapshot(session)
            if (showPlaneGrid && camera.trackingState == TrackingState.TRACKING) {
                planeRenderer.drawPlanes(planeSnap.planes, viewMatrix, projectionMatrix)
            }

            // Continuous reticle hit-test at screen center
            val centerX = viewportWidth * 0.5f
            val centerY = viewportHeight * 0.5f
            val reticleHit = if (camera.trackingState == TrackingState.TRACKING) {
                DepthCapabilityManager.selectBestHit(
                    frame = frame,
                    xPx = centerX,
                    yPx = centerY,
                    preferDepth = sessionManager.depthSupported
                )
            } else {
                null
            }

            val status = ARTrackingManager.evaluateFrameStatus(
                frame = frame,
                camera = camera,
                horizontalPlanes = planeSnap.horizontalCount,
                verticalPlanes = planeSnap.verticalCount,
                depthSupported = sessionManager.depthSupported,
                depthActive = sessionManager.depthSupported && reticleHit?.source == PointSource.DEPTH,
                reticleSource = reticleHit?.source
            )

            // Handle queued user tap to place a real ARCore Anchor
            if (pendingPlaceTap.getAndSet(false)) {
                handlePlaceTap(frame, camera, status, reticleHit, centerX, centerY)
            }

            // Project anchored world coordinates to crisp 2D screen overlay coordinates
            val overlay = buildProjectedOverlay(reticleHit, status)
            onOverlayUpdated(overlay)

            // Throttle status bar updates slightly to keep Compose silky smooth
            if (frameCounter++ % 4 == 0) {
                onFrameStatus(status)
            }
        } catch (_: Throwable) {
            // Keep render loop alive during rapid lifecycle transitions
        }
    }

    private fun handlePlaceTap(
        frame: Frame,
        camera: Camera,
        status: ARFrameStatus,
        reticleHit: DepthCapabilityManager.HitSelection?,
        centerX: Float,
        centerY: Float
    ) {
        if (camera.trackingState != TrackingState.TRACKING) {
            onAnchorPlaceFailed("Tracking is not ready yet — move phone slowly until a surface locks.")
            return
        }

        val hitSelection = if (pendingTapX >= 0f && pendingTapY >= 0f) {
            DepthCapabilityManager.selectBestHit(
                frame = frame,
                xPx = pendingTapX,
                yPx = pendingTapY,
                preferDepth = sessionManager.depthSupported
            ) ?: reticleHit
        } else {
            reticleHit
        }

        if (hitSelection == null) {
            onAnchorPlaceFailed("No surface locked at reticle — move closer or pan slowly over a textured area.")
            return
        }

        val anchor = runCatching { hitSelection.hitResult.createAnchor() }.getOrNull()
        if (anchor == null) {
            onAnchorPlaceFailed("Could not lock anchor here — try a slightly different spot.")
            return
        }

        val pose = anchor.pose
        val position = Vec3(pose.tx(), pose.ty(), pose.tz())
        val isHighMotion = !status.isTrackingReady
        val confidence = MeasurementEngine.confidenceForHit(
            source = hitSelection.source,
            lightLevel = status.lightLevelEstimate,
            isHighMotion = isHighMotion
        )
        pendingAnchors.add(anchor)
        onAnchorPlaced(position, hitSelection.source, confidence)
    }

    private fun buildProjectedOverlay(
        reticleHit: DepthCapabilityManager.HitSelection?,
        status: ARFrameStatus
    ): ProjectedFrameOverlay {
        val currentPoints = activePoints
        val mode = activeMode
        val unit = activeUnit

        // Use live ARCore anchor poses when available for true drift compensation
        val worldPoints = currentPoints.map { point ->
            val anchor = anchors[point.id]
            val livePos = if (anchor != null && anchor.trackingState == TrackingState.TRACKING) {
                val p = anchor.pose
                Vec3(p.tx(), p.ty(), p.tz())
            } else {
                point.position
            }
            point.copy(position = livePos)
        }

        val projectedPoints = worldPoints.map { pt ->
            pt to projectToScreen(pt.position)
        }

        val segments = mutableListOf<ProjectedSegmentOverlay>()
        when (mode) {
            MeasurementMode.OBJECT -> {
                val pairs = listOf(
                    Triple(0, 1, "L") to false,
                    Triple(2, 3, "W") to false,
                    Triple(4, 5, "H") to true
                )
                for ((indices, isVertical) in pairs) {
                    val (i0, i1, tag) = indices
                    if (worldPoints.size > i1) {
                        val a = worldPoints[i0]
                        val b = worldPoints[i1]
                        val dist = if (isVertical) {
                            MeasurementEngine.verticalHeightMeters(a.position, b.position)
                        } else {
                            MeasurementEngine.distanceMeters(a.position, b.position)
                        }
                        val mid = MeasurementEngine.midpoint(a.position, b.position)
                        segments.add(
                            ProjectedSegmentOverlay(
                                start = projectToScreen(a.position),
                                end = projectToScreen(b.position),
                                mid = projectToScreen(mid),
                                label = "$tag: ${UnitConversionManager.formatLinear(dist, unit)}",
                                isHeightAxis = isVertical
                            )
                        )
                    }
                }
            }
            MeasurementMode.HEIGHT -> {
                if (worldPoints.size >= 2) {
                    val base = worldPoints[0].position
                    val top = worldPoints[1].position
                    val verticalTop = Vec3(base.x, top.y, base.z)
                    val height = MeasurementEngine.verticalHeightMeters(base, top)
                    val mid = MeasurementEngine.midpoint(base, verticalTop)
                    segments.add(
                        ProjectedSegmentOverlay(
                            start = projectToScreen(base),
                            end = projectToScreen(verticalTop),
                            mid = projectToScreen(mid),
                            label = UnitConversionManager.formatLinear(height, unit),
                            isHeightAxis = true
                        )
                    )
                }
            }
            MeasurementMode.ROOM,
            MeasurementMode.AREA,
            MeasurementMode.QUICK -> {
                val closed = isPolygonClosed &&
                    (mode == MeasurementMode.AREA || mode == MeasurementMode.ROOM) &&
                    worldPoints.size >= 3
                val built = MeasurementEngine.buildSegments(worldPoints, closedLoop = closed)
                built.forEachIndexed { idx, seg ->
                    val mid = MeasurementEngine.midpoint(seg.start.position, seg.end.position)
                    val isClosing = closed && idx == built.lastIndex
                    segments.add(
                        ProjectedSegmentOverlay(
                            start = projectToScreen(seg.start.position),
                            end = projectToScreen(seg.end.position),
                            mid = projectToScreen(mid),
                            label = UnitConversionManager.formatLinear(seg.distanceMeters, unit),
                            isClosingSegment = isClosing
                        )
                    )
                }
            }
        }

        // Live rubber-band preview from the active anchor to the reticle target
        var previewStart: ScreenPoint? = null
        var previewDist: Double? = null
        var previewVertical = false
        val reticlePose = reticleHit?.hitResult?.hitPose
        val showPreview = reticlePose != null && !isPolygonClosed && when (mode) {
            MeasurementMode.QUICK -> worldPoints.isNotEmpty()
            MeasurementMode.HEIGHT -> worldPoints.size == 1
            MeasurementMode.OBJECT -> worldPoints.size == 1 || worldPoints.size == 3 || worldPoints.size == 5
            MeasurementMode.ROOM, MeasurementMode.AREA -> worldPoints.isNotEmpty()
        }
        if (showPreview && reticlePose != null) {
            val last = worldPoints.last()
            val targetVec = Vec3(reticlePose.tx(), reticlePose.ty(), reticlePose.tz())
            previewVertical = mode == MeasurementMode.HEIGHT ||
                (mode == MeasurementMode.OBJECT && worldPoints.size == 5)
            previewDist = if (previewVertical) {
                MeasurementEngine.verticalHeightMeters(last.position, targetVec)
            } else {
                MeasurementEngine.distanceMeters(last.position, targetVec)
            }
            previewStart = projectToScreen(last.position)
        }

        val fillPoints = if ((mode == MeasurementMode.AREA || mode == MeasurementMode.ROOM) &&
            isPolygonClosed && projectedPoints.size >= 3
        ) {
            projectedPoints.map { it.second }
        } else {
            emptyList()
        }

        return ProjectedFrameOverlay(
            points = projectedPoints,
            segments = segments,
            previewStart = previewStart,
            previewDistanceMeters = previewDist,
            previewIsVertical = previewVertical,
            crosshairLocked = reticleHit != null && status.isTrackingReady,
            crosshairSource = reticleHit?.source,
            crosshairConfidence = status.confidenceAtReticle,
            polygonFillPoints = fillPoints,
            viewWidthPx = viewportWidth,
            viewHeightPx = viewportHeight
        )
    }

    private fun projectToScreen(world: Vec3): ScreenPoint {
        val worldVec = floatArrayOf(world.x, world.y, world.z, 1.0f)
        val clipVec = FloatArray(4)
        Matrix.multiplyMV(clipVec, 0, viewProjMatrix, 0, worldVec, 0)
        val w = clipVec[3]
        if (w <= 0.001f) {
            return ScreenPoint(xPx = -1000f, yPx = -1000f, isInFrontOfCamera = false)
        }
        val ndcX = clipVec[0] / w
        val ndcY = clipVec[1] / w
        val screenX = (ndcX + 1f) * 0.5f * viewportWidth
        val screenY = (1f - ndcY) * 0.5f * viewportHeight
        return ScreenPoint(xPx = screenX, yPx = screenY, isInFrontOfCamera = true)
    }
}

class ARCoreGLSurfaceView(
    context: Context,
    controller: ARCoreSurfaceController
) : GLSurfaceView(context) {
    init {
        preserveEGLContextOnPause = true
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setRenderer(controller)
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}
