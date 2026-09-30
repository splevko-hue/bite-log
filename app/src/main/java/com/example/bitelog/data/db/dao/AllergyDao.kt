package com.example.bitelog.data.db.dao

import androidx.room.*
import com.example.bitelog.data.db.entities.AllergyEpisode
import kotlinx.coroutines.flow.Flow

@Dao
interface AllergyDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(episode: AllergyEpisode): Long

    @Update
    suspend fun update(episode: AllergyEpisode)

    @Delete
    suspend fun delete(episode: AllergyEpisode)

    @Query("SELECT * FROM allergy_episodes ORDER BY startTime DESC")
    fun getAllEpisodes(): Flow<List<AllergyEpisode>>

    @Query("SELECT * FROM allergy_episodes WHERE endTime IS NULL LIMIT 1")
    suspend fun getOpenEpisode(): AllergyEpisode?

    @Query("SELECT * FROM allergy_episodes WHERE endTime IS NULL LIMIT 1")
    fun getOpenEpisodeFlow(): Flow<AllergyEpisode?>

    @Query("SELECT * FROM allergy_episodes WHERE startTime BETWEEN :startTime AND :endTime ORDER BY startTime DESC")
    suspend fun getEpisodesInRange(startTime: Long, endTime: Long): List<AllergyEpisode>

    @Query("SELECT * FROM allergy_episodes WHERE id = :id")
    suspend fun getEpisodeById(id: Long): AllergyEpisode?
}
