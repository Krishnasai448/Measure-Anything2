package com.example.core.math

import com.example.core.model.MeasurementPoint
import com.example.core.model.RoomSummary

/**
 * Computes room walls, perimeter, approximate floor area (only when polygon is closed & valid),
 * and optional wall surface area when a ceiling height is recorded.
 */
object RoomMeasurementManager {

    fun computeRoomSummary(
        corners: List<MeasurementPoint>,
        isClosed: Boolean,
        wallHeightMeters: Double? = null
    ): RoomSummary {
        val effectiveClosed = isClosed && corners.size >= 3
        val segments = MeasurementEngine.buildSegments(corners, closedLoop = effectiveClosed)
            .mapIndexed { index, seg -> seg.copy(label = "Wall ${index + 1}") }
        val perimeter = segments.sumOf { it.distanceMeters }
        val areaResult = if (effectiveClosed) {
            AreaCalculationManager.calculatePolygonArea(corners)
        } else {
            null
        }
        val wallArea = if (effectiveClosed && wallHeightMeters != null && wallHeightMeters > 0.0) {
            perimeter * wallHeightMeters
        } else {
            null
        }
        return RoomSummary(
            walls = segments,
            isClosed = effectiveClosed,
            perimeterMeters = perimeter,
            floorAreaResult = areaResult,
            wallHeightMeters = wallHeightMeters,
            approximateWallAreaSqMeters = wallArea
        )
    }
}
