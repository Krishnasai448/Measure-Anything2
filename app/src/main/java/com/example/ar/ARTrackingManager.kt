package com.example.ar

import com.example.core.math.MeasurementEngine
import com.example.core.model.ARFrameStatus
import com.example.core.model.PointSource
import com.example.core.model.TrackingStatusKind
import com.google.ar.core.Camera
import com.google.ar.core.Frame
import com.google.ar.core.LightEstimate
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState

/**
 * Translates genuine ARCore tracking state, light estimation, and plane counts into clear user guidance.
 */
object ARTrackingManager {

    fun evaluateFrameStatus(
        frame: Frame,
        camera: Camera,
        horizontalPlanes: Int,
        verticalPlanes: Int,
        depthSupported: Boolean,
        depthActive: Boolean,
        reticleSource: PointSource?
    ): ARFrameStatus {
        val lightLevel = runCatching {
            val estimate = frame.lightEstimate
            if (estimate.state == LightEstimate.State.VALID) {
                estimate.pixelIntensity.coerceIn(0f, 2f)
            } else {
                0.7f
            }
        }.getOrDefault(0.7f)

        val isHighMotion = camera.trackingFailureReason == TrackingFailureReason.EXCESSIVE_MOTION
        val confidence = reticleSource?.let {
            MeasurementEngine.confidenceForHit(it, lightLevel, isHighMotion)
        }

        if (camera.trackingState != TrackingState.TRACKING) {
            val (kind, msg) = when (camera.trackingFailureReason) {
                TrackingFailureReason.INSUFFICIENT_LIGHT ->
                    TrackingStatusKind.INSUFFICIENT_LIGHT to "Low light — brighten the area for stable tracking"
                TrackingFailureReason.EXCESSIVE_MOTION ->
                    TrackingStatusKind.EXCESSIVE_MOTION to "Move phone slowly to stabilize tracking"
                TrackingFailureReason.INSUFFICIENT_FEATURES ->
                    TrackingStatusKind.INSUFFICIENT_FEATURES to "Surface too plain — aim at edges or textured areas"
                TrackingFailureReason.CAMERA_UNAVAILABLE ->
                    TrackingStatusKind.CAMERA_UNAVAILABLE to "Camera unavailable — close other camera apps"
                TrackingFailureReason.BAD_STATE ->
                    TrackingStatusKind.TRACKING_LOST to "Tracking lost — pause briefly and pan slowly"
                TrackingFailureReason.NONE ->
                    if (camera.trackingState == TrackingState.PAUSED) {
                        TrackingStatusKind.INITIALIZING to "Tracking initializing — move phone slowly"
                    } else {
                        TrackingStatusKind.TRACKING_LOST to "Tracking stopped"
                    }
            }
            return ARFrameStatus(
                statusKind = kind,
                message = msg,
                isTrackingReady = false,
                horizontalPlaneCount = horizontalPlanes,
                verticalPlaneCount = verticalPlanes,
                depthActive = depthActive,
                depthSupported = depthSupported,
                lightLevelEstimate = lightLevel,
                pointSourceAtReticle = null,
                confidenceAtReticle = null
            )
        }

        val totalPlanes = horizontalPlanes + verticalPlanes
        val (kind, message) = when {
            reticleSource == PointSource.DEPTH ->
                TrackingStatusKind.SURFACE_LOCKED to "Depth lock active — tap to place point"
            reticleSource == PointSource.PLANE ->
                TrackingStatusKind.SURFACE_LOCKED to "Surface detected — tap to place point"
            reticleSource == PointSource.POINT_CLOUD ->
                TrackingStatusKind.NO_SURFACE_AT_RETICLE to "Feature point only (lower confidence) — scan surface closer"
            totalPlanes == 0 ->
                TrackingStatusKind.SCANNING_SURFACES to "Move phone slowly to scan flat surfaces"
            else ->
                TrackingStatusKind.NO_SURFACE_AT_RETICLE to "Aim reticle at the scanned surface to lock a point"
        }

        return ARFrameStatus(
            statusKind = kind,
            message = message,
            isTrackingReady = true,
            horizontalPlaneCount = horizontalPlanes,
            verticalPlaneCount = verticalPlanes,
            depthActive = depthActive,
            depthSupported = depthSupported,
            lightLevelEstimate = lightLevel,
            pointSourceAtReticle = reticleSource,
            confidenceAtReticle = confidence
        )
    }
}
