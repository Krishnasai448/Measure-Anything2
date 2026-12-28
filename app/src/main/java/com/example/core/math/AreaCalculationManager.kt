package com.example.core.math

import com.example.core.model.MeasurementPoint
import com.example.core.model.PolygonAreaResult
import com.example.core.model.PolygonValidationError
import com.example.core.model.Vec3
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Computes polygon area in AR world space by projecting onto the best-fit surface plane
 * (using Newell's normal) and applying the Shoelace formula, with strict validation
 * against duplicate points, collinearity, and self-intersections.
 */
object AreaCalculationManager {

    private const val MIN_EDGE_LENGTH_METERS = 0.01
    private const val MIN_VALID_AREA_SQ_METERS = 0.0001 // 1 cm²
    private const val EPSILON = 1e-7

    private data class Point2D(val x: Double, val y: Double)

    fun calculatePolygonArea(points: List<MeasurementPoint>): PolygonAreaResult =
        calculatePolygonAreaFromVec3(points.map { it.position })

    fun calculatePolygonAreaFromVec3(vertices: List<Vec3>): PolygonAreaResult {
        if (vertices.size < 3) {
            return PolygonAreaResult(
                isValid = false,
                validationError = PolygonValidationError.TOO_FEW_POINTS
            )
        }

        // Check consecutive (and closing) edge lengths for accidental duplicate taps
        var perimeter = 0.0
        for (i in vertices.indices) {
            val a = vertices[i]
            val b = vertices[(i + 1) % vertices.size]
            val dist = MeasurementEngine.distanceMeters(a, b)
            if (dist < MIN_EDGE_LENGTH_METERS) {
                return PolygonAreaResult(
                    isValid = false,
                    perimeterMeters = perimeter,
                    validationError = PolygonValidationError.DUPLICATE_POINTS
                )
            }
            perimeter += dist
        }

        // Estimate plane normal using Newell's method (handles horizontal floors, walls, and tilted planes)
        val rawNormal = estimateNormalNewell(vertices)
        val normal = if (rawNormal.length() < 1e-6) Vec3(0f, 1f, 0f) else rawNormal.normalized()

        // If plane is nearly horizontal, snap to world Y-up to reduce sensor noise
        val effectiveNormal = if (abs(normal.y) > 0.90f) Vec3(0f, 1f, 0f) else normal

        // Construct orthonormal 2D basis (u, v) on the projection plane
        val ref = if (abs(effectiveNormal.y) < 0.9f) Vec3(0f, 1f, 0f) else Vec3(1f, 0f, 0f)
        val uAxis = ref.cross(effectiveNormal).normalized()
        val vAxis = effectiveNormal.cross(uAxis).normalized()
        val origin = vertices.first()

        val projected = vertices.map { vertex ->
            val rel = vertex - origin
            Point2D(rel.dot(uAxis), rel.dot(vAxis))
        }

        // Reject self-intersecting (bowtie / crossed) polygons
        if (hasSelfIntersection(projected)) {
            return PolygonAreaResult(
                isValid = false,
                perimeterMeters = perimeter,
                validationError = PolygonValidationError.SELF_INTERSECTING,
                surfacePlaneNormal = effectiveNormal
            )
        }

        // Shoelace formula
        var sum = 0.0
        for (i in projected.indices) {
            val a = projected[i]
            val b = projected[(i + 1) % projected.size]
            sum += (a.x * b.y) - (b.x * a.y)
        }
        val area = abs(sum) * 0.5

        if (!area.isFinite() || area < MIN_VALID_AREA_SQ_METERS) {
            return PolygonAreaResult(
                isValid = false,
                perimeterMeters = perimeter,
                validationError = PolygonValidationError.DEGENERATE_AREA,
                surfacePlaneNormal = effectiveNormal
            )
        }

        return PolygonAreaResult(
            isValid = true,
            areaSqMeters = area,
            perimeterMeters = perimeter,
            validationError = null,
            surfacePlaneNormal = effectiveNormal
        )
    }

    private fun estimateNormalNewell(vertices: List<Vec3>): Vec3 {
        var nx = 0.0
        var ny = 0.0
        var nz = 0.0
        for (i in vertices.indices) {
            val curr = vertices[i]
            val next = vertices[(i + 1) % vertices.size]
            nx += (curr.y - next.y).toDouble() * (curr.z + next.z).toDouble()
            ny += (curr.z - next.z).toDouble() * (curr.x + next.x).toDouble()
            nz += (curr.x - next.x).toDouble() * (curr.y + next.y).toDouble()
        }
        return Vec3(nx.toFloat(), ny.toFloat(), nz.toFloat())
    }

    private fun hasSelfIntersection(polygon: List<Point2D>): Boolean {
        val n = polygon.size
        if (n < 4) return false
        for (i in 0 until n) {
            val a1 = polygon[i]
            val a2 = polygon[(i + 1) % n]
            for (j in i + 1 until n) {
                // Skip adjacent edges and same edge
                val adjacent = (j == i) || (j == (i + 1) % n) || (i == (j + 1) % n)
                if (adjacent) continue
                val b1 = polygon[j]
                val b2 = polygon[(j + 1) % n]
                if (segmentsIntersect(a1, a2, b1, b2)) return true
            }
        }
        return false
    }

    private fun segmentsIntersect(p1: Point2D, p2: Point2D, q1: Point2D, q2: Point2D): Boolean {
        val o1 = orientation(p1, p2, q1)
        val o2 = orientation(p1, p2, q2)
        val o3 = orientation(q1, q2, p1)
        val o4 = orientation(q1, q2, p2)

        if (o1 != o2 && o3 != o4) return true
        if (o1 == 0 && onSegment(p1, q1, p2)) return true
        if (o2 == 0 && onSegment(p1, q2, p2)) return true
        if (o3 == 0 && onSegment(q1, p1, q2)) return true
        if (o4 == 0 && onSegment(q1, p2, q2)) return true
        return false
    }

    private fun orientation(a: Point2D, b: Point2D, c: Point2D): Int {
        val value = (b.y - a.y) * (c.x - b.x) - (b.x - a.x) * (c.y - b.y)
        return when {
            abs(value) <= EPSILON -> 0
            value > 0.0 -> 1
            else -> 2
        }
    }

    private fun onSegment(a: Point2D, b: Point2D, c: Point2D): Boolean =
        b.x <= max(a.x, c.x) + EPSILON &&
            b.x >= min(a.x, c.x) - EPSILON &&
            b.y <= max(a.y, c.y) + EPSILON &&
            b.y >= min(a.y, c.y) - EPSILON
}
