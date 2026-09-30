package com.example.bitelog.data.db.dao

import androidx.room.*
import com.example.bitelog.data.db.entities.WellbeingEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface WellbeingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: WellbeingEntry): Long

    @Update
    suspend fun update(entry: WellbeingEntry)

    @Delete
    suspend fun delete(entry: WellbeingEntry)

    @Query("SELECT * FROM wellbeing_entries ORDER BY timestamp DESC")
    fun getAllEntries(): Flow<List<WellbeingEntry>>

    @Query("SELECT * FROM wellbeing_entries WHERE timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    suspend fun getEntriesInRange(startTime: Long, endTime: Long): List<WellbeingEntry>

    @Query("SELECT COUNT(*) FROM wellbeing_entries WHERE timestamp >= :since")
    suspend fun countSince(since: Long): Int

    @Query("SELECT * FROM wellbeing_entries WHERE id = :id")
    suspend fun getEntryById(id: Long): WellbeingEntry?
}
