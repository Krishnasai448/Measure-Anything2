package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MeasurementDao {

    @Query("SELECT * FROM measurements ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<MeasurementEntity>>

    @Query("SELECT * FROM measurements WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<MeasurementEntity?>

    @Query("SELECT * FROM measurements WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MeasurementEntity?

    @Query(
        """
        SELECT * FROM measurements
        WHERE (:typeFilter IS NULL OR type = :typeFilter)
          AND (
              name LIKE '%' || :query || '%'
              OR notes LIKE '%' || :query || '%'
              OR type LIKE '%' || :query || '%'
          )
        ORDER BY createdAtMs DESC
        """
    )
    fun search(query: String, typeFilter: String?): Flow<List<MeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MeasurementEntity): Long

    @Update
    suspend fun update(entity: MeasurementEntity)

    @Delete
    suspend fun delete(entity: MeasurementEntity)

    @Query("DELETE FROM measurements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM measurements")
    suspend fun deleteAll()
}
