package com.example.bitelog.data.db.dao

import androidx.room.*
import com.example.bitelog.data.db.entities.Product
import com.example.bitelog.data.db.relations.RecentProduct
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: Product): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(products: List<Product>)

    @Update
    suspend fun update(product: Product)

    @Query("UPDATE products SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("SELECT * FROM products WHERE isArchived = 0 ORDER BY name ASC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE isArchived = 0 AND name LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchProducts(query: String): Flow<List<Product>>

    // SQLite takes bare columns (fi.weightGrams) from the row that produced MAX(), i.e. the latest use.
    @Query("""
        SELECT p.*, fi.weightGrams AS lastWeightGrams, MAX(ml.timestamp) AS lastUsed
        FROM food_items fi
        INNER JOIN products p ON p.id = fi.productId
        INNER JOIN meal_logs ml ON ml.id = fi.mealLogId
        WHERE p.isArchived = 0
        GROUP BY p.id
        ORDER BY lastUsed DESC
        LIMIT :limit
    """)
    fun getRecentProducts(limit: Int): Flow<List<RecentProduct>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Long): Product?

    @Query("SELECT COUNT(*) FROM products WHERE category = :category")
    suspend fun countByCategory(category: String): Int
}
