package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.LubricantRepository
import com.example.data.LubricantStock
import com.example.data.LubricantTransaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LubricantViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: LubricantRepository

    val allStock: StateFlow<List<LubricantStock>>
    val allTransactions: StateFlow<List<LubricantTransaction>>

    private val _postResult = MutableStateFlow<PostResult?>(null)
    val postResult: StateFlow<PostResult?> = _postResult.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = LubricantRepository(database.lubricantDao())

        allStock = repository.allStock.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allTransactions = repository.allTransactions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Seed data on startup if database is empty
        viewModelScope.launch {
            repository.checkAndSeedDatabase()
        }
    }

    fun registerTransaction(
        unitName: String,
        lubricantName: String,
        type: String,
        quantity: Double,
        operatorName: String,
        observations: String
    ) {
        viewModelScope.launch {
            if (unitName.isBlank() || lubricantName.isBlank() || operatorName.isBlank() || quantity <= 0) {
                _postResult.value = PostResult.Error("Por favor, preencha todos os campos obrigatórios com valores válidos.")
                return@launch
            }

            val result = repository.registerTransaction(
                unitName = unitName,
                lubricantName = lubricantName,
                type = type,
                quantity = quantity,
                operatorName = operatorName,
                observations = observations
            )

            result.fold(
                onSuccess = {
                    _postResult.value = PostResult.Success("Lançamento de $type registrado com sucesso para $lubricantName!")
                },
                onFailure = { error ->
                    _postResult.value = PostResult.Error(error.message ?: "Erro desconhecido ao registrar lançamento.")
                }
            )
        }
    }

    fun clearPostResult() {
        _postResult.value = null
    }

    fun deleteTransaction(transaction: LubricantTransaction) {
        viewModelScope.launch {
            val result = repository.reverseAndDeleteTransaction(transaction)
            result.fold(
                onSuccess = {
                    _postResult.value = PostResult.Success("Estorno de lançamento efetuado com sucesso!")
                },
                onFailure = { error ->
                    _postResult.value = PostResult.Error(error.message ?: "Erro ao estornar lançamento.")
                }
            )
        }
    }

    fun updateAlertLimit(unitName: String, lubricantName: String, newLimit: Double) {
        viewModelScope.launch {
            repository.updateAlertLimit(unitName, lubricantName, newLimit)
        }
    }

    sealed interface PostResult {
        data class Success(val message: String) : PostResult
        data class Error(val message: String) : PostResult
    }
}

class LubricantViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LubricantViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LubricantViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
