package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LubricantDao {
    @Query("SELECT * FROM lubricant_stock ORDER BY unitName, lubricantName")
    fun getAllStock(): Flow<List<LubricantStock>>

    @Query("SELECT * FROM lubricant_stock WHERE unitName = :unitName AND lubricantName = :lubricantName LIMIT 1")
    suspend fun getStock(unitName: String, lubricantName: String): LubricantStock?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStock(stock: LubricantStock)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStocks(stocks: List<LubricantStock>)

    @Update
    suspend fun updateStock(stock: LubricantStock)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: LubricantTransaction)

    @Query("SELECT * FROM lubricant_transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<LubricantTransaction>>

    @Query("DELETE FROM lubricant_transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("SELECT COUNT(*) FROM lubricant_stock")
    suspend fun getStockCount(): Int
}
