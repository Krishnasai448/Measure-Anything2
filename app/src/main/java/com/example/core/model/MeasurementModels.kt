package com.example.core.model

import kotlin.math.sqrt

/**
 * Real-world 3D coordinate in ARCore world space (units: metres).
 */
data class Vec3(
    val x: Float,
    val y: Float,
    val z: Float
) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float) = Vec3(x * scalar, y * scalar, z * scalar)

    fun dot(other: Vec3): Double =
        x.toDouble() * other.x + y.toDouble() * other.y + z.toDouble() * other.z

    fun cross(other: Vec3): Vec3 = Vec3(
        y * other.z - z * other.y,
        z * other.x - x * other.z,
        x * other.y - y * other.x
    )

    fun length(): Double = sqrt(x.toDouble() * x + y.toDouble() * y + z.toDouble() * z)

    fun normalized(): Vec3 {
        val len = length()
        if (len < 1e-9) return Vec3(0f, 1f, 0f)
        return Vec3((x / len).toFloat(), (y / len).toFloat(), (z / len).toFloat())
    }
}

enum class PointSource(val label: String) {
    DEPTH("Depth"),
    PLANE("Surface"),
    POINT_CLOUD("Feature Point")
}

enum class ConfidenceLevel(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low")
}

enum class MeasurementMode(val id: String, val displayTitle: String) {
    QUICK("QUICK", "Quick Measure"),
    OBJECT("OBJECT", "Object Dimensions"),
    HEIGHT("HEIGHT", "Height Measure"),
    ROOM("ROOM", "Room Measure"),
    AREA("AREA", "Area Measure");

    companion object {
        fun fromId(id: String): MeasurementMode = entries.firstOrNull { it.id == id } ?: QUICK
    }
}

enum class LinearUnit(
    val code: String,
    val displayName: String,
    val symbol: String,
    val metersPerUnit: Double
) {
    METERS("m", "Metres", "m", 1.0),
    CENTIMETERS("cm", "Centimetres", "cm", 0.01),
    MILLIMETERS("mm", "Millimetres", "mm", 0.001),
    INCHES("in", "Inches", "in", 0.0254),
    FEET("ft", "Feet", "ft", 0.3048),
    YARDS("yd", "Yards", "yd", 0.9144);

    companion object {
        fun fromCode(code: String): LinearUnit = entries.firstOrNull { it.code == code } ?: METERS
    }
}

enum class AreaUnit(
    val code: String,
    val displayName: String,
    val symbol: String,
    val sqMetersPerUnit: Double
) {
    SQ_METERS("m2", "Square metres", "m²", 1.0),
    SQ_FEET("ft2", "Square feet", "ft²", 0.09290304),
    SQ_CENTIMETERS("cm2", "Square centimetres", "cm²", 0.0001);

    companion object {
        fun fromCode(code: String): AreaUnit = entries.firstOrNull { it.code == code } ?: SQ_METERS
    }
}

enum class ThemeMode(val code: String, val label: String) {
    DARK("DARK", "Dark"),
    LIGHT("LIGHT", "Light"),
    SYSTEM("SYSTEM", "System");

    companion object {
        fun fromCode(code: String): ThemeMode = entries.firstOrNull { it.code == code } ?: DARK
    }
}

data class MeasurementPoint(
    val id: Long,
    val position: Vec3,
    val source: PointSource,
    val confidence: ConfidenceLevel,
    val axisLabel: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

data class MeasurementSegment(
    val start: MeasurementPoint,
    val end: MeasurementPoint,
    val distanceMeters: Double,
    val label: String = ""
)

enum class ObjectAxisStep(val title: String, val shortCode: String, val instruction: String) {
    LENGTH("Length", "L", "Tap first corner of Length, then opposite corner"),
    WIDTH("Width", "W", "Tap first corner of Width, then opposite corner"),
    HEIGHT("Height", "H", "Tap bottom base, then top edge for vertical Height"),
    COMPLETE("Complete", "✓", "All three dimensions captured — save or adjust")
}

data class ObjectDimensions(
    val lengthMeters: Double?,
    val widthMeters: Double?,
    val heightMeters: Double?,
    val heightDriftMeters: Double?,
    val footprintSqMeters: Double?,
    val volumeCubicMeters: Double?
)

data class RoomSummary(
    val walls: List<MeasurementSegment>,
    val isClosed: Boolean,
    val perimeterMeters: Double,
    val floorAreaResult: PolygonAreaResult?,
    val wallHeightMeters: Double?,
    val approximateWallAreaSqMeters: Double?
)

enum class PolygonValidationError(val message: String) {
    TOO_FEW_POINTS("Place at least 3 corner points to calculate an area."),
    DUPLICATE_POINTS("Two consecutive points are too close together (< 1 cm)."),
    SELF_INTERSECTING("Polygon edges cross each other. Undo and place corners in perimeter order."),
    DEGENERATE_AREA("Points are nearly in a straight line — spread corners across a flat surface.")
}

data class PolygonAreaResult(
    val isValid: Boolean,
    val areaSqMeters: Double = 0.0,
    val perimeterMeters: Double = 0.0,
    val validationError: PolygonValidationError? = null,
    val surfacePlaneNormal: Vec3 = Vec3(0f, 1f, 0f)
)

data class ScreenPoint(
    val xPx: Float,
    val yPx: Float,
    val isInFrontOfCamera: Boolean
)

data class ProjectedSegmentOverlay(
    val start: ScreenPoint,
    val end: ScreenPoint,
    val mid: ScreenPoint,
    val label: String,
    val isClosingSegment: Boolean = false,
    val isHeightAxis: Boolean = false
)

data class ProjectedFrameOverlay(
    val points: List<Pair<MeasurementPoint, ScreenPoint>> = emptyList(),
    val segments: List<ProjectedSegmentOverlay> = emptyList(),
    val previewStart: ScreenPoint? = null,
    val previewDistanceMeters: Double? = null,
    val previewIsVertical: Boolean = false,
    val crosshairLocked: Boolean = false,
    val crosshairSource: PointSource? = null,
    val crosshairConfidence: ConfidenceLevel? = null,
    val polygonFillPoints: List<ScreenPoint> = emptyList(),
    val viewWidthPx: Int = 0,
    val viewHeightPx: Int = 0
)

enum class TrackingStatusKind {
    INITIALIZING,
    SCANNING_SURFACES,
    SURFACE_LOCKED,
    NO_SURFACE_AT_RETICLE,
    TRACKING_LOST,
    INSUFFICIENT_LIGHT,
    EXCESSIVE_MOTION,
    INSUFFICIENT_FEATURES,
    CAMERA_UNAVAILABLE,
    AR_UNAVAILABLE
}

data class ARFrameStatus(
    val statusKind: TrackingStatusKind = TrackingStatusKind.INITIALIZING,
    val message: String = "Tracking initializing…",
    val isTrackingReady: Boolean = false,
    val horizontalPlaneCount: Int = 0,
    val verticalPlaneCount: Int = 0,
    val depthActive: Boolean = false,
    val depthSupported: Boolean = false,
    val lightLevelEstimate: Float = 1f,
    val pointSourceAtReticle: PointSource? = null,
    val confidenceAtReticle: ConfidenceLevel? = null
) {
    val totalPlanes: Int get() = horizontalPlaneCount + verticalPlaneCount
}

enum class ArSupportState {
    CHECKING,
    SUPPORTED_INSTALLED,
    SUPPORTED_APK_TOO_OLD,
    SUPPORTED_NOT_INSTALLED,
    UNSUPPORTED_DEVICE,
    UNKNOWN_ERROR
}

enum class DepthSupportState {
    UNKNOWN,
    SUPPORTED_AUTOMATIC,
    UNAVAILABLE_FALLBACK_PLANES
}

data class DeviceCapabilities(
    val arSupportState: ArSupportState = ArSupportState.CHECKING,
    val arCoreVersionName: String? = null,
    val cameraPermissionGranted: Boolean = false,
    val depthSupportState: DepthSupportState = DepthSupportState.UNKNOWN,
    val deviceManufacturer: String = "",
    val deviceModel: String = "",
    val androidVersion: String = "",
    val apiLevel: Int = 0,
    val openGlEsVersion: String = "",
    val hasRearCamera: Boolean = false,
    val notes: List<String> = emptyList()
) {
    val canLaunchArSession: Boolean
        get() = arSupportState == ArSupportState.SUPPORTED_INSTALLED &&
            cameraPermissionGranted &&
            hasRearCamera
}
