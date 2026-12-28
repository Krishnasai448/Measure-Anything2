package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MeasureAnythingApp
import com.example.core.math.AreaCalculationManager
import com.example.core.math.MeasurementEngine
import com.example.core.math.MeasurementPointManager
import com.example.core.math.RoomMeasurementManager
import com.example.core.math.UnitConversionManager
import com.example.core.model.ARFrameStatus
import com.example.core.model.AreaUnit
import com.example.core.model.ConfidenceLevel
import com.example.core.model.LinearUnit
import com.example.core.model.MeasurementMode
import com.example.core.model.MeasurementPoint
import com.example.core.model.ObjectAxisStep
import com.example.core.model.ObjectDimensions
import com.example.core.model.PointSource
import com.example.core.model.PolygonAreaResult
import com.example.core.model.ProjectedFrameOverlay
import com.example.core.model.RoomSummary
import com.example.core.model.Vec3
import com.example.data.local.MeasurementEntity
import com.example.data.serialization.MeasurementJsonCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ArMeasureUiState(
    val mode: MeasurementMode = MeasurementMode.QUICK,
    val linearUnit: LinearUnit = LinearUnit.CENTIMETERS,
    val areaUnit: AreaUnit = AreaUnit.SQ_METERS,
    val frameStatus: ARFrameStatus = ARFrameStatus(),
    val overlay: ProjectedFrameOverlay = ProjectedFrameOverlay(),
    val points: List<MeasurementPoint> = emptyList(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isPolygonClosed: Boolean = false,
    val roomWallHeightMeters: Double? = null,
    val awaitingWallHeightPair: Boolean = false,
    val wallHeightPoints: List<Vec3> = emptyList(),
    val objectDimensions: ObjectDimensions? = null,
    val objectStep: ObjectAxisStep = ObjectAxisStep.LENGTH,
    val roomSummary: RoomSummary? = null,
    val areaResult: PolygonAreaResult? = null,
    val lastScreenshotPath: String? = null,
    val sessionError: String? = null,
    val snackbarMessage: String? = null,
    val isComplete: Boolean = false
) {
    val canSave: Boolean
        get() = when (mode) {
            MeasurementMode.QUICK -> points.size >= 2
            MeasurementMode.OBJECT -> points.size >= 2
            MeasurementMode.HEIGHT -> points.size >= 2
            MeasurementMode.ROOM -> points.size >= 2
            MeasurementMode.AREA -> areaResult?.isValid == true && isPolygonClosed
        }

    val primaryHeadline: String
        get() = when (mode) {
            MeasurementMode.QUICK -> {
                if (points.size < 2) "Place 2 points"
                else UnitConversionManager.formatLinear(
                    MeasurementEngine.totalPathLengthMeters(points, closedLoop = false),
                    linearUnit
                )
            }
            MeasurementMode.HEIGHT -> {
                if (points.size < 2) "Mark base & top"
                else UnitConversionManager.formatLinear(
                    MeasurementEngine.verticalHeightMeters(points[0].position, points[1].position),
                    linearUnit
                )
            }
            MeasurementMode.OBJECT -> {
                val d = objectDimensions
                if (d?.lengthMeters == null) "Tap Length corners"
                else buildString {
                    append("L ${UnitConversionManager.formatLinear(d.lengthMeters, linearUnit)}")
                    d.widthMeters?.let { append(" • W ${UnitConversionManager.formatLinear(it, linearUnit)}") }
                    d.heightMeters?.let { append(" • H ${UnitConversionManager.formatLinear(it, linearUnit)}") }
                }
            }
            MeasurementMode.ROOM -> {
                val room = roomSummary
                if (room == null || room.walls.isEmpty()) "Mark room corners"
                else if (room.isClosed && room.floorAreaResult?.isValid == true) {
                    UnitConversionManager.formatArea(room.floorAreaResult.areaSqMeters, areaUnit)
                } else {
                    "Perimeter ${UnitConversionManager.formatLinear(room.perimeterMeters, linearUnit)}"
                }
            }
            MeasurementMode.AREA -> {
                val area = areaResult
                when {
                    points.size < 3 -> "Mark 3+ corners"
                    area?.isValid == true -> UnitConversionManager.formatArea(area.areaSqMeters, areaUnit)
                    else -> "Invalid polygon"
                }
            }
        }
}

class ArMeasureViewModel(application: Application) : AndroidViewModel(application) {

    private val historyRepo = (application as MeasureAnythingApp).container.historyRepository
    private val pointManager = MeasurementPointManager()

    private val _uiState = MutableStateFlow(ArMeasureUiState())
    val uiState: StateFlow<ArMeasureUiState> = _uiState.asStateFlow()

    fun configureMode(
        mode: MeasurementMode,
        defaultLinearUnit: LinearUnit,
        defaultAreaUnit: AreaUnit
    ) {
        if (_uiState.value.mode == mode && _uiState.value.points.isNotEmpty()) return
        pointManager.resetSession()
        _uiState.value = ArMeasureUiState(
            mode = mode,
            linearUnit = defaultLinearUnit,
            areaUnit = defaultAreaUnit
        )
    }

    fun onFrameStatus(status: ARFrameStatus) {
        _uiState.update { it.copy(frameStatus = status) }
    }

    fun onOverlayUpdated(overlay: ProjectedFrameOverlay) {
        _uiState.update { it.copy(overlay = overlay) }
    }

    fun setSessionError(message: String?) {
        _uiState.update { it.copy(sessionError = message) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun cycleLinearUnit() {
        val next = LinearUnit.entries.let { list ->
            val idx = list.indexOf(_uiState.value.linearUnit)
            list[(idx + 1) % list.size]
        }
        _uiState.update { it.copy(linearUnit = next) }
    }

    fun setLinearUnit(unit: LinearUnit) {
        _uiState.update { it.copy(linearUnit = unit) }
    }

    fun cycleAreaUnit() {
        val next = AreaUnit.entries.let { list ->
            val idx = list.indexOf(_uiState.value.areaUnit)
            list[(idx + 1) % list.size]
        }
        _uiState.update { it.copy(areaUnit = next) }
    }

    fun setAreaUnit(unit: AreaUnit) {
        _uiState.update { it.copy(areaUnit = unit) }
    }

    fun startWallHeightCapture() {
        _uiState.update {
            it.copy(
                awaitingWallHeightPair = true,
                wallHeightPoints = emptyList(),
                snackbarMessage = "Tap floor base, then ceiling edge for wall height."
            )
        }
    }

    fun cancelWallHeightCapture() {
        _uiState.update { it.copy(awaitingWallHeightPair = false, wallHeightPoints = emptyList()) }
    }

    fun onAnchorPlaced(position: Vec3, source: PointSource, confidence: ConfidenceLevel) {
        val current = _uiState.value

        // Dedicated optional wall-height capture inside Room mode
        if (current.mode == MeasurementMode.ROOM && current.awaitingWallHeightPair) {
            val updated = current.wallHeightPoints + position
            if (updated.size >= 2) {
                val height = MeasurementEngine.verticalHeightMeters(updated[0], updated[1])
                _uiState.update {
                    it.copy(
                        awaitingWallHeightPair = false,
                        wallHeightPoints = emptyList(),
                        roomWallHeightMeters = height,
                        snackbarMessage = "Wall height captured: ${UnitConversionManager.formatLinear(height, it.linearUnit)}"
                    )
                }
                recomputeDerivedState()
            } else {
                _uiState.update {
                    it.copy(
                        wallHeightPoints = updated,
                        snackbarMessage = "Now tap the ceiling / top edge."
                    )
                }
            }
            return
        }

        // Enforce mode point caps cleanly
        when (current.mode) {
            MeasurementMode.HEIGHT -> if (pointManager.points.size >= 2) {
                showMessage("Height uses 2 points. Tap Undo or Clear to re-measure.")
                return
            }
            MeasurementMode.OBJECT -> if (pointManager.points.size >= 6) {
                showMessage("All 3 axes captured. Save, Undo, or Clear to measure again.")
                return
            }
            MeasurementMode.AREA, MeasurementMode.ROOM -> if (current.isPolygonClosed) {
                showMessage("Loop is closed. Undo or Clear to place more corners.")
                return
            }
            MeasurementMode.QUICK -> Unit
        }

        val axisLabel = when (current.mode) {
            MeasurementMode.OBJECT -> when (pointManager.points.size) {
                0 -> "L1"
                1 -> "L2"
                2 -> "W1"
                3 -> "W2"
                4 -> "H1"
                else -> "H2"
            }
            MeasurementMode.HEIGHT -> if (pointManager.points.isEmpty()) "Base" else "Top"
            MeasurementMode.ROOM -> "C${pointManager.points.size + 1}"
            MeasurementMode.AREA -> "P${pointManager.points.size + 1}"
            MeasurementMode.QUICK -> "${pointManager.points.size + 1}"
        }

        pointManager.addPoint(position, source, confidence, axisLabel)
        val newSize = pointManager.points.size

        val statusHint = when {
            confidence == ConfidenceLevel.LOW ->
                "Point placed (Low confidence — try better lighting or textured surface)"
            current.mode == MeasurementMode.HEIGHT && newSize == 2 -> {
                val base = pointManager.points[0].position
                val top = pointManager.points[1].position
                if (MeasurementEngine.isHeightDriftExcessive(base, top)) {
                    "Height captured — warning: large horizontal tilt detected"
                } else {
                    "Measurement complete"
                }
            }
            current.mode == MeasurementMode.OBJECT && newSize == 6 -> "All 3 object dimensions captured"
            else -> "Point placed"
        }

        _uiState.update { it.copy(snackbarMessage = statusHint) }
        recomputeDerivedState()
    }

    fun closePolygon() {
        val current = _uiState.value
        if (current.points.size < 3) {
            showMessage("Place at least 3 corner points before closing the loop.")
            return
        }
        val area = AreaCalculationManager.calculatePolygonArea(current.points)
        if (!area.isValid) {
            showMessage(area.validationError?.message ?: "Polygon shape is invalid.")
            return
        }
        _uiState.update {
            it.copy(
                isPolygonClosed = true,
                areaResult = area,
                snackbarMessage = "Loop closed — ${UnitConversionManager.formatArea(area.areaSqMeters, it.areaUnit)}"
            )
        }
        recomputeDerivedState()
    }

    fun undo() {
        if (!pointManager.canUndo) return
        val wasClosed = _uiState.value.isPolygonClosed
        if (wasClosed) {
            _uiState.update { it.copy(isPolygonClosed = false) }
        }
        pointManager.undo()
        recomputeDerivedState()
    }

    fun redo() {
        if (!pointManager.canRedo) return
        pointManager.redo()
        recomputeDerivedState()
    }

    fun clearPoints() {
        pointManager.clear()
        _uiState.update {
            it.copy(
                isPolygonClosed = false,
                roomWallHeightMeters = null,
                awaitingWallHeightPair = false,
                wallHeightPoints = emptyList(),
                isComplete = false
            )
        }
        recomputeDerivedState()
    }

    fun onScreenshotCaptured(path: String) {
        _uiState.update {
            it.copy(
                lastScreenshotPath = path,
                snackbarMessage = "Screenshot saved to device."
            )
        }
    }

    private fun recomputeDerivedState() {
        val pts = pointManager.points
        val current = _uiState.value

        val objectDims = if (current.mode == MeasurementMode.OBJECT) {
            MeasurementEngine.calculateObjectDimensions(pts)
        } else null

        val objectStep = when {
            pts.size < 2 -> ObjectAxisStep.LENGTH
            pts.size < 4 -> ObjectAxisStep.WIDTH
            pts.size < 6 -> ObjectAxisStep.HEIGHT
            else -> ObjectAxisStep.COMPLETE
        }

        val areaResult = if (current.mode == MeasurementMode.AREA || current.mode == MeasurementMode.ROOM) {
            if (pts.size >= 3) AreaCalculationManager.calculatePolygonArea(pts) else null
        } else null

        val roomSummary = if (current.mode == MeasurementMode.ROOM && pts.isNotEmpty()) {
            RoomMeasurementManager.computeRoomSummary(
                corners = pts,
                isClosed = current.isPolygonClosed,
                wallHeightMeters = current.roomWallHeightMeters
            )
        } else null

        val complete = when (current.mode) {
            MeasurementMode.QUICK -> pts.size >= 2
            MeasurementMode.HEIGHT -> pts.size >= 2
            MeasurementMode.OBJECT -> pts.size >= 6
            MeasurementMode.ROOM -> current.isPolygonClosed && areaResult?.isValid == true
            MeasurementMode.AREA -> current.isPolygonClosed && areaResult?.isValid == true
        }

        _uiState.update {
            it.copy(
                points = pts,
                canUndo = pointManager.canUndo,
                canRedo = pointManager.canRedo,
                objectDimensions = objectDims,
                objectStep = objectStep,
                areaResult = areaResult,
                roomSummary = roomSummary,
                isComplete = complete
            )
        }
    }

    fun saveCurrentMeasurement(name: String, notes: String, onSaved: (Long) -> Unit) {
        val state = _uiState.value
        if (!state.canSave) return

        val points = state.points
        val confidence = MeasurementEngine.aggregateConfidence(points).name
        val source = MeasurementEngine.summarizePointSources(points)
        val encodedPoints = MeasurementJsonCodec.encodePoints(points)

        val (primaryVal, secondaryVal, isArea, unitCode, detailsJson) = when (state.mode) {
            MeasurementMode.QUICK -> {
                val segs = MeasurementEngine.buildSegments(points)
                val total = segs.sumOf { it.distanceMeters }
                SavePayload(
                    primary = total,
                    secondary = segs.size.toDouble(),
                    isArea = false,
                    unitCode = state.linearUnit.code,
                    details = MeasurementJsonCodec.encodeSegments(segs.map { it.label to it.distanceMeters })
                )
            }
            MeasurementMode.HEIGHT -> {
                val height = MeasurementEngine.verticalHeightMeters(points[0].position, points[1].position)
                val drift = MeasurementEngine.horizontalDistanceMeters(points[0].position, points[1].position)
                SavePayload(
                    primary = height,
                    secondary = drift,
                    isArea = false,
                    unitCode = state.linearUnit.code,
                    details = MeasurementJsonCodec.encodeSegments(
                        listOf("Vertical Height" to height, "Lateral Drift" to drift)
                    )
                )
            }
            MeasurementMode.OBJECT -> {
                val dims = state.objectDimensions ?: MeasurementEngine.calculateObjectDimensions(points)
                SavePayload(
                    primary = dims.lengthMeters ?: 0.0,
                    secondary = dims.footprintSqMeters,
                    isArea = false,
                    unitCode = state.linearUnit.code,
                    details = MeasurementJsonCodec.encodeObjectDetails(dims)
                )
            }
            MeasurementMode.ROOM -> {
                val room = state.roomSummary ?: RoomMeasurementManager.computeRoomSummary(
                    points,
                    state.isPolygonClosed,
                    state.roomWallHeightMeters
                )
                val hasValidArea = room.isClosed && room.floorAreaResult?.isValid == true
                SavePayload(
                    primary = if (hasValidArea) room.floorAreaResult!!.areaSqMeters else room.perimeterMeters,
                    secondary = if (hasValidArea) room.perimeterMeters else null,
                    isArea = hasValidArea,
                    unitCode = if (hasValidArea) state.areaUnit.code else state.linearUnit.code,
                    details = MeasurementJsonCodec.encodeRoomDetails(room)
                )
            }
            MeasurementMode.AREA -> {
                val area = state.areaResult ?: AreaCalculationManager.calculatePolygonArea(points)
                val segs = MeasurementEngine.buildSegments(points, closedLoop = true)
                SavePayload(
                    primary = area.areaSqMeters,
                    secondary = area.perimeterMeters,
                    isArea = true,
                    unitCode = state.areaUnit.code,
                    details = MeasurementJsonCodec.encodeSegments(segs.map { it.label to it.distanceMeters })
                )
            }
        }

        val entity = MeasurementEntity(
            name = name.trim().ifEmpty { "${state.mode.displayTitle} ${points.size} pts" },
            type = state.mode.id,
            primaryValue = primaryVal,
            secondaryValue = secondaryVal,
            unitCode = unitCode,
            isAreaMeasurement = isArea,
            detailsJson = detailsJson,
            pointsJson = encodedPoints,
            confidence = confidence,
            pointSource = source,
            notes = notes.trim(),
            screenshotPath = state.lastScreenshotPath
        )

        viewModelScope.launch {
            val id = historyRepo.save(entity)
            _uiState.update { it.copy(snackbarMessage = "Saved to Measurement History.") }
            onSaved(id)
        }
    }

    private data class SavePayload(
        val primary: Double,
        val secondary: Double?,
        val isArea: Boolean,
        val unitCode: String,
        val details: String
    )
}
