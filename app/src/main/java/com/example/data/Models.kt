package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "lubricant_stock",
    primaryKeys = ["unitName", "lubricantName"]
)
data class LubricantStock(
    val unitName: String,       // e.g., "Unidade A", "Unidade B"
    val lubricantName: String,  // "10w40", "10w", "Sae30", "80w90", "XLC", "SAE60"
    val currentStock: Double,   // in Liters or Units
    val minStockAlert: Double   // alert threshold
)

@Entity(tableName = "lubricant_transactions")
data class LubricantTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val unitName: String,
    val lubricantName: String,
    val type: String,           // "ENTRADA" or "SAÍDA"
    val quantity: Double,
    val operatorName: String,
    val observations: String
)
