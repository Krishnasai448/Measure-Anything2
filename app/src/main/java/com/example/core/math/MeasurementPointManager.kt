package com.example.core.math

import com.example.core.model.ConfidenceLevel
import com.example.core.model.MeasurementPoint
import com.example.core.model.PointSource
import com.example.core.model.Vec3

/**
 * Immutable undo/redo point stack supporting Quick, Object, Height, Room, and Area modes.
 */
class MeasurementPointManager {
    private var nextId = 1L
    private val undoStack = ArrayDeque<List<MeasurementPoint>>()
    private val redoStack = ArrayDeque<List<MeasurementPoint>>()

    var points: List<MeasurementPoint> = emptyList()
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun addPoint(
        position: Vec3,
        source: PointSource,
        confidence: ConfidenceLevel,
        axisLabel: String = ""
    ): MeasurementPoint {
        undoStack.addLast(points)
        redoStack.clear()
        val point = MeasurementPoint(
            id = nextId++,
            position = position,
            source = source,
            confidence = confidence,
            axisLabel = axisLabel
        )
        points = points + point
        return point
    }

    fun undo(): List<MeasurementPoint> {
        if (undoStack.isEmpty()) return points
        redoStack.addLast(points)
        points = undoStack.removeLast()
        return points
    }

    fun redo(): List<MeasurementPoint> {
        if (redoStack.isEmpty()) return points
        undoStack.addLast(points)
        points = redoStack.removeLast()
        return points
    }

    fun clear(): List<MeasurementPoint> {
        if (points.isEmpty()) return points
        undoStack.addLast(points)
        redoStack.clear()
        points = emptyList()
        return points
    }

    fun resetSession() {
        undoStack.clear()
        redoStack.clear()
        points = emptyList()
    }
}
