package com.example

import com.example.core.math.AreaCalculationManager
import com.example.core.math.MeasurementEngine
import com.example.core.math.MeasurementPointManager
import com.example.core.math.RoomMeasurementManager
import com.example.core.math.UnitConversionManager
import com.example.core.model.AreaUnit
import com.example.core.model.ConfidenceLevel
import com.example.core.model.LinearUnit
import com.example.core.model.PointSource
import com.example.core.model.PolygonValidationError
import com.example.core.model.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MeasurementEngineTest {

    @Test
    fun `3D Euclidean distance calculates accurately`() {
        val a = Vec3(0f, 0f, 0f)
        val b = Vec3(3f, 4f, 0f)
        assertEquals(5.0, MeasurementEngine.distanceMeters(a, b), 1e-6)

        val c = Vec3(1f, 2f, 2f)
        assertEquals(3.0, MeasurementEngine.distanceMeters(a, c), 1e-6)
    }

    @Test
    fun `vertical height uses Y displacement and detects excessive drift`() {
        val base = Vec3(0f, 0f, 0f)
        val verticalTop = Vec3(0.05f, 2.10f, 0.04f)
        assertEquals(2.10, MeasurementEngine.verticalHeightMeters(base, verticalTop), 1e-5)
        assertFalse(MeasurementEngine.isHeightDriftExcessive(base, verticalTop))

        val tiltedTop = Vec3(1.2f, 0.8f, 0.6f)
        assertTrue(MeasurementEngine.isHeightDriftExcessive(base, tiltedTop))
    }

    @Test
    fun `object dimensions computes length width height footprint and volume`() {
        val mgr = MeasurementPointManager()
        // Length: 2.0m
        mgr.addPoint(Vec3(0f, 0f, 0f), PointSource.PLANE, ConfidenceLevel.HIGH, "L1")
        mgr.addPoint(Vec3(2f, 0f, 0f), PointSource.PLANE, ConfidenceLevel.HIGH, "L2")
        // Width: 1.0m
        mgr.addPoint(Vec3(0f, 0f, 0f), PointSource.PLANE, ConfidenceLevel.HIGH, "W1")
        mgr.addPoint(Vec3(0f, 0f, 1f), PointSource.PLANE, ConfidenceLevel.HIGH, "W2")
        // Height: 0.75m
        mgr.addPoint(Vec3(0f, 0f, 0f), PointSource.DEPTH, ConfidenceLevel.HIGH, "H1")
        mgr.addPoint(Vec3(0f, 0.75f, 0f), PointSource.DEPTH, ConfidenceLevel.HIGH, "H2")

        val dims = MeasurementEngine.calculateObjectDimensions(mgr.points)
        assertEquals(2.0, dims.lengthMeters!!, 1e-5)
        assertEquals(1.0, dims.widthMeters!!, 1e-5)
        assertEquals(0.75, dims.heightMeters!!, 1e-5)
        assertEquals(2.0, dims.footprintSqMeters!!, 1e-5)
        assertEquals(1.5, dims.volumeCubicMeters!!, 1e-5)
    }

    @Test
    fun `polygon area calculates rectangle triangle L-shape and vertical plane`() {
        // 4m x 3m floor rectangle = 12 m²
        val rect = AreaCalculationManager.calculatePolygonAreaFromVec3(
            listOf(Vec3(0f, 0f, 0f), Vec3(4f, 0f, 0f), Vec3(4f, 0f, 3f), Vec3(0f, 0f, 3f))
        )
        assertTrue(rect.isValid)
        assertEquals(12.0, rect.areaSqMeters, 1e-4)
        assertEquals(14.0, rect.perimeterMeters, 1e-4)

        // Right triangle base 2m height 3m = 3 m²
        val tri = AreaCalculationManager.calculatePolygonAreaFromVec3(
            listOf(Vec3(0f, 0f, 0f), Vec3(2f, 0f, 0f), Vec3(0f, 0f, 3f))
        )
        assertTrue(tri.isValid)
        assertEquals(3.0, tri.areaSqMeters, 1e-4)

        // L-shape: 4x4 minus 2x2 = 12 m²
        val lShape = AreaCalculationManager.calculatePolygonAreaFromVec3(
            listOf(
                Vec3(0f, 0f, 0f),
                Vec3(4f, 0f, 0f),
                Vec3(4f, 0f, 2f),
                Vec3(2f, 0f, 2f),
                Vec3(2f, 0f, 4f),
                Vec3(0f, 0f, 4f)
            )
        )
        assertTrue(lShape.isValid)
        assertEquals(12.0, lShape.areaSqMeters, 1e-4)

        // Vertical wall 3m x 2m = 6 m²
        val wall = AreaCalculationManager.calculatePolygonAreaFromVec3(
            listOf(Vec3(0f, 0f, 0f), Vec3(3f, 0f, 0f), Vec3(3f, 2f, 0f), Vec3(0f, 2f, 0f))
        )
        assertTrue(wall.isValid)
        assertEquals(6.0, wall.areaSqMeters, 1e-4)
    }

    @Test
    fun `polygon validation rejects too few duplicate collinear and self intersecting polygons`() {
        val twoPts = AreaCalculationManager.calculatePolygonAreaFromVec3(
            listOf(Vec3(0f, 0f, 0f), Vec3(1f, 0f, 0f))
        )
        assertFalse(twoPts.isValid)
        assertEquals(PolygonValidationError.TOO_FEW_POINTS, twoPts.validationError)

        val dup = AreaCalculationManager.calculatePolygonAreaFromVec3(
            listOf(Vec3(0f, 0f, 0f), Vec3(0.002f, 0f, 0f), Vec3(1f, 0f, 1f))
        )
        assertFalse(dup.isValid)
        assertEquals(PolygonValidationError.DUPLICATE_POINTS, dup.validationError)

        val collinear = AreaCalculationManager.calculatePolygonAreaFromVec3(
            listOf(Vec3(0f, 0f, 0f), Vec3(1f, 0f, 0f), Vec3(2f, 0f, 0f))
        )
        assertFalse(collinear.isValid)
        assertEquals(PolygonValidationError.DEGENERATE_AREA, collinear.validationError)

        // Bowtie / hourglass self-intersecting quad
        val bowtie = AreaCalculationManager.calculatePolygonAreaFromVec3(
            listOf(Vec3(0f, 0f, 0f), Vec3(2f, 0f, 2f), Vec3(2f, 0f, 0f), Vec3(0f, 0f, 2f))
        )
        assertFalse(bowtie.isValid)
        assertEquals(PolygonValidationError.SELF_INTERSECTING, bowtie.validationError)
    }

    @Test
    fun `room summary calculates walls perimeter floor area and optional wall area`() {
        val mgr = MeasurementPointManager()
        mgr.addPoint(Vec3(0f, 0f, 0f), PointSource.PLANE, ConfidenceLevel.HIGH)
        mgr.addPoint(Vec3(5f, 0f, 0f), PointSource.PLANE, ConfidenceLevel.HIGH)
        mgr.addPoint(Vec3(5f, 0f, 4f), PointSource.PLANE, ConfidenceLevel.HIGH)
        mgr.addPoint(Vec3(0f, 0f, 4f), PointSource.PLANE, ConfidenceLevel.HIGH)

        val openRoom = RoomMeasurementManager.computeRoomSummary(mgr.points, isClosed = false)
        assertEquals(3, openRoom.walls.size)
        assertEquals(14.0, openRoom.perimeterMeters, 1e-4)
        assertNull(openRoom.floorAreaResult)

        val closedRoom = RoomMeasurementManager.computeRoomSummary(mgr.points, isClosed = true, wallHeightMeters = 2.5)
        assertEquals(4, closedRoom.walls.size)
        assertEquals(18.0, closedRoom.perimeterMeters, 1e-4)
        assertNotNull(closedRoom.floorAreaResult)
        assertEquals(20.0, closedRoom.floorAreaResult!!.areaSqMeters, 1e-4)
        assertEquals(45.0, closedRoom.approximateWallAreaSqMeters!!, 1e-4)
    }

    @Test
    fun `unit conversions match international NIST factors`() {
        assertEquals(100.0, UnitConversionManager.convertLinear(1.0, LinearUnit.METERS, LinearUnit.CENTIMETERS), 1e-6)
        assertEquals(1000.0, UnitConversionManager.convertLinear(1.0, LinearUnit.METERS, LinearUnit.MILLIMETERS), 1e-6)
        assertEquals(2.54, UnitConversionManager.convertLinear(1.0, LinearUnit.INCHES, LinearUnit.CENTIMETERS), 1e-6)
        assertEquals(12.0, UnitConversionManager.convertLinear(1.0, LinearUnit.FEET, LinearUnit.INCHES), 1e-6)
        assertEquals(3.0, UnitConversionManager.convertLinear(1.0, LinearUnit.YARDS, LinearUnit.FEET), 1e-6)

        assertEquals(10.7639104, UnitConversionManager.convertArea(1.0, AreaUnit.SQ_METERS, AreaUnit.SQ_FEET), 1e-4)
        assertEquals(10000.0, UnitConversionManager.convertArea(1.0, AreaUnit.SQ_METERS, AreaUnit.SQ_CENTIMETERS), 1e-4)

        assertEquals("5' 11\"", UnitConversionManager.formatFeetInches(1.8034))
    }

    @Test
    fun `point manager supports undo redo and clear`() {
        val mgr = MeasurementPointManager()
        mgr.addPoint(Vec3(0f, 0f, 0f), PointSource.PLANE, ConfidenceLevel.HIGH)
        mgr.addPoint(Vec3(1f, 0f, 0f), PointSource.DEPTH, ConfidenceLevel.HIGH)
        assertEquals(2, mgr.points.size)
        assertTrue(mgr.canUndo)
        assertFalse(mgr.canRedo)

        mgr.undo()
        assertEquals(1, mgr.points.size)
        assertTrue(mgr.canRedo)

        mgr.redo()
        assertEquals(2, mgr.points.size)

        mgr.clear()
        assertEquals(0, mgr.points.size)
        assertTrue(mgr.canUndo)

        mgr.undo()
        assertEquals(2, mgr.points.size)
    }
}
