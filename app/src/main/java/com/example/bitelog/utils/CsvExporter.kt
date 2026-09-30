package com.example.bitelog.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.bitelog.data.db.entities.AllergyEpisode
import com.example.bitelog.data.db.entities.WellbeingEntry
import com.example.bitelog.data.db.relations.MealLogWithItems
import java.io.File
import java.util.concurrent.TimeUnit

object CsvExporter {

    fun exportAndShare(
        context: Context,
        meals: List<MealLogWithItems>,
        wellbeingEntries: List<WellbeingEntry>,
        allergyEpisodes: List<AllergyEpisode>
    ) {
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }

        val mealsFile = File(cacheDir, "meals.csv")
        val wellbeingFile = File(cacheDir, "wellbeing.csv")
        val allergyFile = File(cacheDir, "allergy.csv")

        writeMealsCsv(mealsFile, meals, context)
        writeWellbeingCsv(wellbeingFile, wellbeingEntries, context)
        writeAllergyCsv(allergyFile, allergyEpisodes, context)

        val authority = "${context.packageName}.fileprovider"
        val mealsUri = FileProvider.getUriForFile(context, authority, mealsFile)
        val wellbeingUri = FileProvider.getUriForFile(context, authority, wellbeingFile)
        val allergyUri = FileProvider.getUriForFile(context, authority, allergyFile)

        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "text/csv"
            putParcelableArrayListExtra(
                Intent.EXTRA_STREAM,
                ArrayList<Uri>().apply {
                    add(mealsUri)
                    add(wellbeingUri)
                    add(allergyUri)
                }
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export BiteLog Data"))
    }

    private fun writeMealsCsv(file: File, meals: List<MealLogWithItems>, context: Context) {
        file.bufferedWriter().use { writer ->
            writer.write("meal_id,timestamp,item_name,type,weight_g,product_name,calories,protein_g,fat_g,carbs_g,fiber_g\n")
            for (mealWithItems in meals) {
                val mealId = mealWithItems.mealLog.id
                val timestamp = DateUtils.formatDateTime(mealWithItems.mealLog.timestamp, context)
                for (itemWithProduct in mealWithItems.items) {
                    val item = itemWithProduct.foodItem
                    val product = itemWithProduct.product
                    val weight = item.weightGrams ?: 0.0
                    val calories = if (product != null && item.weightGrams != null) {
                        (product.caloriesPer100g ?: 0.0) * item.weightGrams / 100.0
                    } else null
                    val protein = if (product != null && item.weightGrams != null) {
                        (product.proteinPer100g ?: 0.0) * item.weightGrams / 100.0
                    } else null
                    val fat = if (product != null && item.weightGrams != null) {
                        (product.fatPer100g ?: 0.0) * item.weightGrams / 100.0
                    } else null
                    val carbs = if (product != null && item.weightGrams != null) {
                        (product.carbsPer100g ?: 0.0) * item.weightGrams / 100.0
                    } else null
                    val fiber = if (product != null && item.weightGrams != null) {
                        (product.fiberPer100g ?: 0.0) * item.weightGrams / 100.0
                    } else null
                    writer.write("$mealId,\"$timestamp\",\"${item.name}\",${item.itemType},${"%.1f".format(weight)},\"${product?.name ?: ""}\",${calories?.let { "%.1f".format(it) } ?: ""},${protein?.let { "%.1f".format(it) } ?: ""},${fat?.let { "%.1f".format(it) } ?: ""},${carbs?.let { "%.1f".format(it) } ?: ""},${fiber?.let { "%.1f".format(it) } ?: ""}\n")
                }
            }
        }
    }

    private fun writeWellbeingCsv(file: File, entries: List<WellbeingEntry>, context: Context) {
        file.bufferedWriter().use { writer ->
            writer.write("timestamp,stress,energy,sleep_quality,mood,general_wellbeing,physical_activity,outdoor_exposure\n")
            for (entry in entries) {
                val timestamp = DateUtils.formatDateTime(entry.timestamp, context)
                writer.write("\"$timestamp\",${entry.stress},${entry.energy},${entry.sleepQuality},${entry.mood},${entry.generalWellbeing},${entry.physicalActivity},${entry.outdoorExposure}\n")
            }
        }
    }

    private fun writeAllergyCsv(file: File, episodes: List<AllergyEpisode>, context: Context) {
        file.bufferedWriter().use { writer ->
            writer.write("start_time,end_time,severity,duration_hours\n")
            for (episode in episodes) {
                val startTime = DateUtils.formatDateTime(episode.startTime, context)
                val endTime = episode.endTime?.let { DateUtils.formatDateTime(it, context) } ?: ""
                val duration = if (episode.endTime != null) {
                    val diffMillis = episode.endTime - episode.startTime
                    "%.2f".format(diffMillis / 3600000.0)
                } else ""
                writer.write("\"$startTime\",\"$endTime\",${episode.severity},$duration\n")
            }
        }
    }
}
