package com.example.core.math

import com.example.core.model.AreaUnit
import com.example.core.model.LinearUnit
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Exact NIST international conversion factors and sensible precision formatting.
 * Precision is intentionally capped so the app never implies unrealistic sub-mm accuracy.
 */
object UnitConversionManager {

    fun convertLinear(value: Double, from: LinearUnit, to: LinearUnit): Double {
        if (!value.isFinite()) return 0.0
        val meters = value * from.metersPerUnit
        return meters / to.metersPerUnit
    }

    fun convertArea(value: Double, from: AreaUnit, to: AreaUnit): Double {
        if (!value.isFinite()) return 0.0
        val sqMeters = value * from.sqMetersPerUnit
        return sqMeters / to.sqMetersPerUnit
    }

    fun metersToUnit(meters: Double, unit: LinearUnit): Double =
        convertLinear(meters, LinearUnit.METERS, unit)

    fun sqMetersToUnit(sqMeters: Double, unit: AreaUnit): Double =
        convertArea(sqMeters, AreaUnit.SQ_METERS, unit)

    fun formatLinear(meters: Double, unit: LinearUnit): String {
        if (!meters.isFinite() || meters < 0.0) return "—"
        val converted = metersToUnit(meters, unit)
        return when (unit) {
            LinearUnit.METERS -> String.format(Locale.US, "%.2f m", converted)
            LinearUnit.CENTIMETERS -> String.format(Locale.US, "%.1f cm", converted)
            LinearUnit.MILLIMETERS -> String.format(Locale.US, "%.0f mm", converted)
            LinearUnit.INCHES -> String.format(Locale.US, "%.1f in", converted)
            LinearUnit.FEET -> String.format(Locale.US, "%.2f ft", converted)
            LinearUnit.YARDS -> String.format(Locale.US, "%.2f yd", converted)
        }
    }

    fun formatFeetInches(meters: Double): String {
        if (!meters.isFinite() || meters < 0.0) return "—"
        val totalInches = meters / LinearUnit.INCHES.metersPerUnit
        val feet = floor(totalInches / 12.0).toInt()
        val inches = (totalInches - feet * 12.0).roundToInt()
        return if (inches == 12) {
            "${feet + 1}' 0\""
        } else {
            "$feet' $inches\""
        }
    }

    fun formatArea(sqMeters: Double, unit: AreaUnit): String {
        if (!sqMeters.isFinite() || sqMeters < 0.0) return "—"
        val converted = sqMetersToUnit(sqMeters, unit)
        return when (unit) {
            AreaUnit.SQ_METERS -> String.format(Locale.US, "%.2f m²", converted)
            AreaUnit.SQ_FEET -> String.format(Locale.US, "%.2f ft²", converted)
            AreaUnit.SQ_CENTIMETERS -> String.format(Locale.US, "%.0f cm²", converted)
        }
    }

    fun formatVolume(cubicMeters: Double): String {
        if (!cubicMeters.isFinite() || cubicMeters < 0.0) return "—"
        return if (cubicMeters < 0.01) {
            String.format(Locale.US, "%.0f L", cubicMeters * 1000.0)
        } else {
            String.format(Locale.US, "%.2f m³", cubicMeters)
        }
    }

    fun formatConverterNumber(value: Double): String {
        if (!value.isFinite()) return "0"
        val absVal = kotlin.math.abs(value)
        return when {
            absVal == 0.0 -> "0"
            absVal >= 1000.0 -> String.format(Locale.US, "%.1f", value)
            absVal >= 10.0 -> String.format(Locale.US, "%.2f", value)
            absVal >= 1.0 -> String.format(Locale.US, "%.3f", value)
            else -> String.format(Locale.US, "%.4f", value)
        }
    }
}
