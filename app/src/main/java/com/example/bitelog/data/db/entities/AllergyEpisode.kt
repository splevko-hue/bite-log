package com.example.bitelog.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "allergy_episodes")
data class AllergyEpisode(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,
    val severity: Int,
    val endTime: Long? = null
)
