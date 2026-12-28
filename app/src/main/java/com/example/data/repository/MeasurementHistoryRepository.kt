package com.example.data.repository

import com.example.data.local.MeasurementDao
import com.example.data.local.MeasurementEntity
import kotlinx.coroutines.flow.Flow

class MeasurementHistoryRepository(
    private val dao: MeasurementDao
) {
    val allMeasurements: Flow<List<MeasurementEntity>> = dao.observeAll()

    fun observeById(id: Long): Flow<MeasurementEntity?> = dao.observeById(id)

    suspend fun getById(id: Long): MeasurementEntity? = dao.getById(id)

    fun search(query: String, typeFilter: String?): Flow<List<MeasurementEntity>> =
        dao.search(query.trim(), typeFilter)

    suspend fun save(entity: MeasurementEntity): Long = dao.insert(entity)

    suspend fun updateMeta(id: Long, name: String, notes: String): Boolean {
        val existing = dao.getById(id) ?: return false
        dao.update(
            existing.copy(
                name = name.trim().ifEmpty { existing.name },
                notes = notes.trim(),
                updatedAtMs = System.currentTimeMillis()
            )
        )
        return true
    }

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun deleteAll() = dao.deleteAll()
}
