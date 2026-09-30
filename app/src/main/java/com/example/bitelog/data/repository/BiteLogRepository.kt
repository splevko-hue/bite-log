package com.example.bitelog.data.repository

import com.example.bitelog.data.db.dao.*
import com.example.bitelog.data.db.entities.*
import com.example.bitelog.data.db.relations.MealLogWithItems
import com.example.bitelog.data.db.relations.RecentProduct
import kotlinx.coroutines.flow.Flow

class BiteLogRepository(
    private val productDao: ProductDao,
    private val mealLogDao: MealLogDao,
    private val foodItemDao: FoodItemDao,
    private val wellbeingDao: WellbeingDao,
    private val allergyDao: AllergyDao
) {
    // Products
    fun getAllProducts(): Flow<List<Product>> = productDao.getAllProducts()
    fun searchProducts(query: String): Flow<List<Product>> = productDao.searchProducts(query)
    suspend fun getProductById(id: Long): Product? = productDao.getProductById(id)
    suspend fun insertProduct(product: Product): Long = productDao.insert(product)
    suspend fun updateProduct(product: Product) = productDao.update(product)
    fun getRecentProducts(limit: Int): Flow<List<RecentProduct>> = productDao.getRecentProducts(limit)
    suspend fun archiveProduct(id: Long) = productDao.setArchived(id, true)
    suspend fun restoreProduct(id: Long) = productDao.setArchived(id, false)

    // MealLogs
    fun getAllMealLogs(): Flow<List<MealLog>> = mealLogDao.getAllMealLogs()
    fun getAllMealLogsWithItems(): Flow<List<MealLogWithItems>> = mealLogDao.getAllMealLogsWithItems()
    fun getRecentMealLogsWithItems(limit: Int): Flow<List<MealLogWithItems>> =
        mealLogDao.getRecentMealLogsWithItems(limit)
    suspend fun getMealLogWithItems(id: Long): MealLogWithItems? = mealLogDao.getMealLogWithItems(id)
    suspend fun getMealLogsWithItemsInRange(startTime: Long, endTime: Long): List<MealLogWithItems> =
        mealLogDao.getMealLogsWithItemsInRange(startTime, endTime)
    fun getMealLogsWithItemsInRangeFlow(startTime: Long, endTime: Long): Flow<List<MealLogWithItems>> =
        mealLogDao.getMealLogsWithItemsInRangeFlow(startTime, endTime)
    suspend fun countMealsSince(since: Long): Int = mealLogDao.countSince(since)
    suspend fun countWellbeingSince(since: Long): Int = wellbeingDao.countSince(since)
    suspend fun insertMealLog(mealLog: MealLog): Long = mealLogDao.insert(mealLog)
    suspend fun updateMealLog(mealLog: MealLog) = mealLogDao.update(mealLog)
    suspend fun deleteMealLog(mealLog: MealLog) = mealLogDao.delete(mealLog)

    // FoodItems
    suspend fun insertFoodItem(foodItem: FoodItem): Long = foodItemDao.insert(foodItem)
    suspend fun updateFoodItem(foodItem: FoodItem) = foodItemDao.update(foodItem)
    suspend fun deleteFoodItem(foodItem: FoodItem) = foodItemDao.delete(foodItem)
    suspend fun getItemsForMealLog(mealLogId: Long) = foodItemDao.getItemsForMealLog(mealLogId)
    suspend fun getItemsInRange(startTime: Long, endTime: Long) = foodItemDao.getItemsInRange(startTime, endTime)

    // Wellbeing
    fun getAllWellbeingEntries(): Flow<List<WellbeingEntry>> = wellbeingDao.getAllEntries()
    suspend fun getWellbeingEntriesInRange(startTime: Long, endTime: Long): List<WellbeingEntry> =
        wellbeingDao.getEntriesInRange(startTime, endTime)
    suspend fun getWellbeingEntryById(id: Long): WellbeingEntry? = wellbeingDao.getEntryById(id)
    suspend fun insertWellbeingEntry(entry: WellbeingEntry): Long = wellbeingDao.insert(entry)
    suspend fun updateWellbeingEntry(entry: WellbeingEntry) = wellbeingDao.update(entry)
    suspend fun deleteWellbeingEntry(entry: WellbeingEntry) = wellbeingDao.delete(entry)

    // Allergy
    fun getAllAllergyEpisodes(): Flow<List<AllergyEpisode>> = allergyDao.getAllEpisodes()
    fun getOpenEpisodeFlow(): Flow<AllergyEpisode?> = allergyDao.getOpenEpisodeFlow()
    suspend fun getOpenEpisode(): AllergyEpisode? = allergyDao.getOpenEpisode()
    suspend fun getEpisodesInRange(startTime: Long, endTime: Long): List<AllergyEpisode> =
        allergyDao.getEpisodesInRange(startTime, endTime)
    suspend fun getEpisodeById(id: Long): AllergyEpisode? = allergyDao.getEpisodeById(id)
    suspend fun insertAllergyEpisode(episode: AllergyEpisode): Long = allergyDao.insert(episode)
    suspend fun updateAllergyEpisode(episode: AllergyEpisode) = allergyDao.update(episode)
    suspend fun deleteAllergyEpisode(episode: AllergyEpisode) = allergyDao.delete(episode)
}
