package com.project.smsscamdetector.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanDao {
    @Insert
    suspend fun insert(result: ScanResult): Long

    @Query("SELECT * FROM scan_results ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<ScanResult>>

    @Query("SELECT * FROM scan_results WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ScanResult?

    @Query("UPDATE scan_results SET reported = 1 WHERE id = :id")
    suspend fun markReported(id: Long)

    @Query("UPDATE scan_results SET marked_safe = :value WHERE id = :id")
    suspend fun setMarkedSafe(id: Long, value: Boolean)

    @Query("DELETE FROM scan_results WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scan_results")
    suspend fun deleteAll()
}
