package com.example.ar

import com.example.core.model.DepthSupportState
import com.example.core.model.PointSource
import com.google.ar.core.Config
import com.google.ar.core.DepthPoint
import com.google.ar.core.Frame
import com.google.ar.core.HitResult
import com.google.ar.core.Plane
import com.google.ar.core.Point
import com.google.ar.core.Session
import com.google.ar.core.TrackingState

/**
 * Configures and queries ARCore Depth API availability, falling back cleanly to plane detection.
 */
object DepthCapabilityManager {

    fun querySupport(session: Session): DepthSupportState {
        return runCatching {
            if (session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
                DepthSupportState.SUPPORTED_AUTOMATIC
            } else {
                DepthSupportState.UNAVAILABLE_FALLBACK_PLANES
            }
        }.getOrDefault(DepthSupportState.UNAVAILABLE_FALLBACK_PLANES)
    }

    fun applyBestDepthConfig(session: Session, config: Config): Boolean {
        val supported = runCatching {
            session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)
        }.getOrDefault(false)
        config.depthMode = if (supported) {
            Config.DepthMode.AUTOMATIC
        } else {
            Config.DepthMode.DISABLED
        }
        return supported
    }

    data class HitSelection(
        val hitResult: HitResult,
        val source: PointSource
    )

    /**
     * Selects the highest-quality real ARCore hit result at screen coordinates (xPx, yPx).
     * Prefers tracked Planes inside polygon bounds, then DepthPoints when active, then oriented feature Points.
     * Never invents or simulates hits.
     */
    fun selectBestHit(
        frame: Frame,
        xPx: Float,
        yPx: Float,
        preferDepth: Boolean
    ): HitSelection? {
        val hits = runCatching { frame.hitTest(xPx, yPx) }.getOrNull().orEmpty()
        if (hits.isEmpty()) return null

        var bestPlane: HitResult? = null
        var bestDepth: HitResult? = null
        var bestFeature: HitResult? = null

        for (hit in hits) {
            val trackable = hit.trackable
            when {
                trackable is DepthPoint && trackable.trackingState == TrackingState.TRACKING -> {
                    if (bestDepth == null) bestDepth = hit
                }
                trackable is Plane &&
                    trackable.trackingState == TrackingState.TRACKING &&
                    trackable.subsumedBy == null &&
                    trackable.isPoseInPolygon(hit.hitPose) -> {
                    if (bestPlane == null) bestPlane = hit
                }
                trackable is Point &&
                    trackable.trackingState == TrackingState.TRACKING &&
                    trackable.orientationMode == Point.OrientationMode.ESTIMATED_SURFACE_NORMAL -> {
                    if (bestFeature == null) bestFeature = hit
                }
            }
        }

        return if (preferDepth) {
            when {
                bestDepth != null -> HitSelection(bestDepth, PointSource.DEPTH)
                bestPlane != null -> HitSelection(bestPlane, PointSource.PLANE)
                bestFeature != null -> HitSelection(bestFeature, PointSource.POINT_CLOUD)
                else -> null
            }
        } else {
            when {
                bestPlane != null -> HitSelection(bestPlane, PointSource.PLANE)
                bestDepth != null -> HitSelection(bestDepth, PointSource.DEPTH)
                bestFeature != null -> HitSelection(bestFeature, PointSource.POINT_CLOUD)
                else -> null
            }
        }
    }
}
