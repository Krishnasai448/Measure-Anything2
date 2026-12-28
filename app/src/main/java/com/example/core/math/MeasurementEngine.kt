package com.example.core.math

import com.example.core.model.ConfidenceLevel
import com.example.core.model.MeasurementPoint
import com.example.core.model.MeasurementSegment
import com.example.core.model.ObjectDimensions
import com.example.core.model.PointSource
import com.example.core.model.Vec3
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Pure 3D world-space measurement calculations.
 * All coordinates are genuine ARCore world-space metres.
 */
object MeasurementEngine {

    /** 3D Euclidean distance between two AR world-space coordinates in metres. */
    fun distanceMeters(a: Vec3, b: Vec3): Double {
        val dx = (b.x - a.x).toDouble()
        val dy = (b.y - a.y).toDouble()
        val dz = (b.z - a.z).toDouble()
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    /** Vertical displacement (gravity-aligned Y axis in ARCore world space). */
    fun verticalHeightMeters(base: Vec3, top: Vec3): Double =
        abs((top.y - base.y).toDouble())

    /** Lateral XZ drift between base and top points in Height mode. */
    fun horizontalDistanceMeters(a: Vec3, b: Vec3): Double =
        hypot((b.x - a.x).toDouble(), (b.z - a.z).toDouble())

    fun midpoint(a: Vec3, b: Vec3): Vec3 = Vec3(
        (a.x + b.x) * 0.5f,
        (a.y + b.y) * 0.5f,
        (a.z + b.z) * 0.5f
    )

    fun buildSegments(points: List<MeasurementPoint>, closedLoop: Boolean = false): List<MeasurementSegment> {
        if (points.size < 2) return emptyList()
        val result = mutableListOf<MeasurementSegment>()
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            result.add(
                MeasurementSegment(
                    start = a,
                    end = b,
                    distanceMeters = distanceMeters(a.position, b.position),
                    label = "S${i + 1}"
                )
            )
        }
        if (closedLoop && points.size >= 3) {
            val last = points.last()
            val first = points.first()
            result.add(
                MeasurementSegment(
                    start = last,
                    end = first,
                    distanceMeters = distanceMeters(last.position, first.position),
                    label = "S${points.size}"
                )
            )
        }
        return result
    }

    fun totalPathLengthMeters(points: List<MeasurementPoint>, closedLoop: Boolean = false): Double =
        buildSegments(points, closedLoop).sumOf { it.distanceMeters }

    /**
     * Computes Length (points 0..1), Width (points 2..3), and vertical Height (points 4..5).
     */
    fun calculateObjectDimensions(points: List<MeasurementPoint>): ObjectDimensions {
        val length = if (points.size >= 2) distanceMeters(points[0].position, points[1].position) else null
        val width = if (points.size >= 4) distanceMeters(points[2].position, points[3].position) else null
        val height = if (points.size >= 6) verticalHeightMeters(points[4].position, points[5].position) else null
        val heightDrift = if (points.size >= 6) horizontalDistanceMeters(points[4].position, points[5].position) else null
        val footprint = if (length != null && width != null) length * width else null
        val volume = if (footprint != null && height != null) footprint * height else null
        return ObjectDimensions(
            lengthMeters = length,
            widthMeters = width,
            heightMeters = height,
            heightDriftMeters = heightDrift,
            footprintSqMeters = footprint,
            volumeCubicMeters = volume
        )
    }

    /** Returns the lowest confidence across a set of points, ensuring honest quality reporting. */
    fun aggregateConfidence(points: List<MeasurementPoint>): ConfidenceLevel {
        if (points.isEmpty()) return ConfidenceLevel.LOW
        if (points.any { it.confidence == ConfidenceLevel.LOW }) return ConfidenceLevel.LOW
        if (points.any { it.confidence == ConfidenceLevel.MEDIUM }) return ConfidenceLevel.MEDIUM
        return ConfidenceLevel.HIGH
    }

    fun summarizePointSources(points: List<MeasurementPoint>): String {
        if (points.isEmpty()) return "None"
        val distinct = points.map { it.source }.distinct()
        return if (distinct.size == 1) distinct.first().label else "Mixed (${distinct.joinToString("/") { it.label }})"
    }

    fun confidenceForHit(source: PointSource, lightLevel: Float, isHighMotion: Boolean): ConfidenceLevel {
        if (isHighMotion || lightLevel < 0.2f) return ConfidenceLevel.LOW
        return when (source) {
            PointSource.DEPTH -> if (lightLevel >= 0.35f) ConfidenceLevel.HIGH else ConfidenceLevel.MEDIUM
            PointSource.PLANE -> if (lightLevel >= 0.35f) ConfidenceLevel.HIGH else ConfidenceLevel.MEDIUM
            PointSource.POINT_CLOUD -> ConfidenceLevel.LOW
        }
    }

    /** Returns true when horizontal drift during a vertical height measurement exceeds guidance threshold. */
    fun isHeightDriftExcessive(base: Vec3, top: Vec3): Boolean {
        val height = verticalHeightMeters(base, top)
        val drift = horizontalDistanceMeters(base, top)
        return drift > 0.35 && (height < 0.05 || drift / height > 0.45)
    }
}
