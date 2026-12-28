package com.example.data.serialization

import com.example.core.model.ConfidenceLevel
import com.example.core.model.MeasurementPoint
import com.example.core.model.ObjectDimensions
import com.example.core.model.PointSource
import com.example.core.model.RoomSummary
import com.example.core.model.Vec3
import org.json.JSONArray
import org.json.JSONObject

object MeasurementJsonCodec {

    fun encodePoints(points: List<MeasurementPoint>): String {
        val arr = JSONArray()
        for (p in points) {
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("x", p.position.x.toDouble())
                    put("y", p.position.y.toDouble())
                    put("z", p.position.z.toDouble())
                    put("source", p.source.name)
                    put("confidence", p.confidence.name)
                    put("axisLabel", p.axisLabel)
                    put("timestampMs", p.timestampMs)
                }
            )
        }
        return arr.toString()
    }

    fun decodePoints(json: String): List<MeasurementPoint> = runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    MeasurementPoint(
                        id = obj.optLong("id", i + 1L),
                        position = Vec3(
                            obj.optDouble("x", 0.0).toFloat(),
                            obj.optDouble("y", 0.0).toFloat(),
                            obj.optDouble("z", 0.0).toFloat()
                        ),
                        source = runCatching {
                            PointSource.valueOf(obj.optString("source", PointSource.PLANE.name))
                        }.getOrDefault(PointSource.PLANE),
                        confidence = runCatching {
                            ConfidenceLevel.valueOf(obj.optString("confidence", ConfidenceLevel.MEDIUM.name))
                        }.getOrDefault(ConfidenceLevel.MEDIUM),
                        axisLabel = obj.optString("axisLabel", ""),
                        timestampMs = obj.optLong("timestampMs", 0L)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun encodeObjectDetails(dims: ObjectDimensions): String = JSONObject().apply {
        dims.lengthMeters?.let { put("lengthM", it) }
        dims.widthMeters?.let { put("widthM", it) }
        dims.heightMeters?.let { put("heightM", it) }
        dims.heightDriftMeters?.let { put("heightDriftM", it) }
        dims.footprintSqMeters?.let { put("footprintSqM", it) }
        dims.volumeCubicMeters?.let { put("volumeCubicM", it) }
    }.toString()

    fun encodeRoomDetails(summary: RoomSummary): String = JSONObject().apply {
        put("isClosed", summary.isClosed)
        put("perimeterM", summary.perimeterMeters)
        summary.floorAreaResult?.takeIf { it.isValid }?.let {
            put("floorAreaSqM", it.areaSqMeters)
        }
        summary.wallHeightMeters?.let { put("wallHeightM", it) }
        summary.approximateWallAreaSqMeters?.let { put("wallAreaSqM", it) }
        val wallArr = JSONArray()
        summary.walls.forEach { seg ->
            wallArr.put(
                JSONObject().apply {
                    put("label", seg.label)
                    put("lengthM", seg.distanceMeters)
                }
            )
        }
        put("walls", wallArr)
    }.toString()

    fun encodeSegments(segmentDistances: List<Pair<String, Double>>): String = JSONObject().apply {
        val arr = JSONArray()
        segmentDistances.forEach { (label, meters) ->
            arr.put(
                JSONObject().apply {
                    put("label", label)
                    put("lengthM", meters)
                }
            )
        }
        put("segments", arr)
    }.toString()

    fun decodeKeyValuesMeters(json: String): Map<String, Double> = runCatching {
        val obj = JSONObject(json)
        buildMap {
            obj.keys().forEach { key ->
                val value = obj.opt(key)
                if (value is Number) {
                    put(key, value.toDouble())
                }
            }
        }
    }.getOrDefault(emptyMap())

    fun decodeNamedSegments(json: String): List<Pair<String, Double>> = runCatching {
        val obj = JSONObject(json)
        val arr = obj.optJSONArray("walls") ?: obj.optJSONArray("segments") ?: return@runCatching emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                add(item.optString("label", "S${i + 1}") to item.optDouble("lengthM", 0.0))
            }
        }
    }.getOrDefault(emptyList())
}
