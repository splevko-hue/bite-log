package com.example.bitelog.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "allergy_episodes")
data class AllergyEpisode(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,
    val severity: Int,
    val endTime: Long? = null,
    // Comma-separated symptom names, see ALLERGY_SYMPTOMS.
    val symptoms: String? = null,
    val notes: String? = null,
    @ColumnInfo(defaultValue = "0") val tookMedication: Boolean = false
) {
    val symptomList: List<String>
        get() = symptoms?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
}

val ALLERGY_SYMPTOMS = listOf(
    "Itching", "Hives", "Rash", "Swelling", "Flushing",
    "Sneezing", "Runny nose", "Congestion", "Itchy eyes",
    "Headache", "Fatigue", "Nausea", "Stomach pain", "Bloating", "Diarrhea",
    "Breathing difficulty"
)
