package com.example.ar

import com.google.ar.core.Plane
import com.google.ar.core.Session
import com.google.ar.core.TrackingState

/**
 * Queries real ARCore detected horizontal and vertical planes.
 */
object PlaneDetectionManager {

    data class PlaneSnapshot(
        val planes: List<Plane>,
        val horizontalCount: Int,
        val verticalCount: Int
    )

    fun snapshot(session: Session): PlaneSnapshot {
        val allPlanes = runCatching {
            session.getAllTrackables(Plane::class.java)
        }.getOrNull().orEmpty()

        val active = mutableListOf<Plane>()
        var horizontal = 0
        var vertical = 0

        for (plane in allPlanes) {
            if (plane.trackingState == TrackingState.TRACKING && plane.subsumedBy == null) {
                active.add(plane)
                when (plane.type) {
                    Plane.Type.HORIZONTAL_UPWARD_FACING,
                    Plane.Type.HORIZONTAL_DOWNWARD_FACING -> horizontal++
                    Plane.Type.VERTICAL -> vertical++
                }
            }
        }

        return PlaneSnapshot(
            planes = active,
            horizontalCount = horizontal,
            verticalCount = vertical
        )
    }
}
