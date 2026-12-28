package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "measurements")
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    /** MeasurementMode.id: QUICK, OBJECT, HEIGHT, ROOM, AREA */
    val type: String,
    /** Primary distance/height/perimeter in metres, or area in square metres */
    val primaryValue: Double,
    /** Optional secondary value (e.g. perimeter for Room/Area, or footprint area for Object) */
    val secondaryValue: Double? = null,
    /** Unit code used when saved (m, cm, mm, in, ft, yd, m2, ft2, cm2) */
    val unitCode: String,
    /** True when primaryValue is stored in square metres */
    val isAreaMeasurement: Boolean = false,
    /** Serialized structured details (segments, object L/W/H, room walls, etc.) */
    val detailsJson: String = "{}",
    /** Serialized AR world-space points (metres) */
    val pointsJson: String = "[]",
    /** HIGH, MEDIUM, LOW */
    val confidence: String = "MEDIUM",
    /** Surface, Depth, or Mixed */
    val pointSource: String = "Surface",
    val notes: String = "",
    val screenshotPath: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)
