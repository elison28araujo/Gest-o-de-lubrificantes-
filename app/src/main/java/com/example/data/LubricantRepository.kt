package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class LubricantRepository(private val lubricantDao: LubricantDao) {
    val allStock: Flow<List<LubricantStock>> = lubricantDao.getAllStock()
    val allTransactions: Flow<List<LubricantTransaction>> = lubricantDao.getAllTransactions()

    suspend fun checkAndSeedDatabase() = withContext(Dispatchers.IO) {
        if (lubricantDao.getStockCount() == 0) {
            val units = listOf("Unidade A", "Unidade B")
            val lubs = listOf("10w40", "10w", "Sae30", "80w90", "XLC", "SAE60")
            val initialStocks = mutableListOf<LubricantStock>()
            for (unit in units) {
                for (lub in lubs) {
                    initialStocks.add(
                        LubricantStock(
                            unitName = unit,
                            lubricantName = lub,
                            currentStock = 150.0, // Initial default stock (Liters)
                            minStockAlert = 30.0  // Default low stock threshold
                        )
                    )
                }
            }
            lubricantDao.insertStocks(initialStocks)
        }
    }

    suspend fun registerTransaction(
        unitName: String,
        lubricantName: String,
        type: String, // "ENTRADA" or "SAÍDA"
        quantity: Double,
        operatorName: String,
        observations: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val currentStockItem = lubricantDao.getStock(unitName, lubricantName)
        val currentQty = currentStockItem?.currentStock ?: 0.0
        val alertLimit = currentStockItem?.minStockAlert ?: 30.0

        val newQty = if (type == "ENTRADA") {
            currentQty + quantity
        } else {
            if (currentQty < quantity) {
                return@withContext Result.failure(
                    Exception("Estoque insuficiente na $unitName para o lubrificante $lubricantName. Disponível: $currentQty L.")
                )
            }
            currentQty - quantity
        }

        // 1. Insert transaction record
        val tx = LubricantTransaction(
            timestamp = System.currentTimeMillis(),
            unitName = unitName,
            lubricantName = lubricantName,
            type = type,
            quantity = quantity,
            operatorName = operatorName,
            observations = observations
        )
        lubricantDao.insertTransaction(tx)

        // 2. Update current stock table
        val updatedStock = LubricantStock(
            unitName = unitName,
            lubricantName = lubricantName,
            currentStock = newQty,
            minStockAlert = alertLimit
        )
        lubricantDao.insertStock(updatedStock)

        Result.success(Unit)
    }

    suspend fun reverseAndDeleteTransaction(transaction: LubricantTransaction): Result<Unit> = withContext(Dispatchers.IO) {
        val stockItem = lubricantDao.getStock(transaction.unitName, transaction.lubricantName)
        if (stockItem != null) {
            val currentQty = stockItem.currentStock
            val restoredQty = if (transaction.type == "ENTRADA") {
                // Was an input, so deleting it decreases stock. Check if it goes below 0.
                if (currentQty < transaction.quantity) {
                    return@withContext Result.failure(
                        Exception("Impossível estornar entrada: o estoque atual ($currentQty L) ficaria negativo.")
                    )
                }
                currentQty - transaction.quantity
            } else {
                // Was an output, so deleting it restores (increases) stock
                currentQty + transaction.quantity
            }

            lubricantDao.insertStock(
                stockItem.copy(currentStock = restoredQty)
            )
        }
        
        lubricantDao.deleteTransactionById(transaction.id)
        Result.success(Unit)
    }

    suspend fun updateAlertLimit(unitName: String, lubricantName: String, newLimit: Double) = withContext(Dispatchers.IO) {
        val stockItem = lubricantDao.getStock(unitName, lubricantName)
        if (stockItem != null) {
            lubricantDao.insertStock(stockItem.copy(minStockAlert = newLimit))
        }
    }
}
