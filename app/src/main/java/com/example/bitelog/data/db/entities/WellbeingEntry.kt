package com.example.bitelog.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

// Scores are 1–5; null means the dimension was skipped for this entry.
@Entity(tableName = "wellbeing_entries")
data class WellbeingEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val stress: Int?,
    val energy: Int?,
    val sleepQuality: Int?,
    val mood: Int?,
    val generalWellbeing: Int?,
    val physicalActivity: Int?,
    val outdoorExposure: Int?
) {
    val scores: List<Int?>
        get() = listOf(stress, energy, sleepQuality, mood, generalWellbeing, physicalActivity, outdoorExposure)
}
