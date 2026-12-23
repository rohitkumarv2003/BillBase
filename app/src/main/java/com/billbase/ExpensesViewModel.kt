package com.billbase

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExpensesUiState(
    val eventId: Long = 0L,
    val ledger: EventExpenseLedger = EventExpenseLedger(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val screen: String = "detail",
    val readError: String? = null,
    val saveError: String? = null,
    val savedExpense: BillEntity? = null
)

class ExpensesViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = ExpenseRepository(
        BillBaseDatabase.getInstance(application)
    )

    private val _uiState = MutableStateFlow(ExpensesUiState())
    val uiState = _uiState.asStateFlow()

    private var observedEventId: Long? = null
    private var observation: Job? = null

    fun observeEvent(eventId: Long) {
        if (observedEventId == eventId) return
        observation?.cancel()
        observedEventId = eventId
        _uiState.value = ExpensesUiState(eventId = eventId)

        observation = viewModelScope.launch {
            try {
                repository.observeEvent(eventId).collect { ledger ->
                    _uiState.update {
                        it.copy(ledger = ledger, loading = false, readError = null)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        readError = "Couldn't read this event's expenses. " +
                                "Close and reopen the app to retry."
                    )
                }
            }
        }
    }

    fun openAddExpense() {
        val s = _uiState.value
        if (s.saving || s.loading || s.readError != null) return
        _uiState.update {
            it.copy(screen = "add", saveError = null, savedExpense = null)
        }
    }

    fun showDetail() {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(screen = "detail", saveError = null) }
    }

    fun saveExpense(bill: BillEntity, participants: Set<Long>) {
        if (_uiState.value.saving) return
        if (bill.eventId != _uiState.value.eventId) {
            _uiState.update {
                it.copy(saveError = "The selected event changed. Close and try again.")
            }
            return
        }
        _uiState.update { it.copy(saving = true, saveError = null) }

        viewModelScope.launch {
            try {
                val id = if (bill.id == 0L) {
                    repository.addExpense(bill, participants)
                } else {
                    repository.updateExpense(bill, participants)
                    bill.id
                }
                _uiState.update {
                    it.copy(
                        saving = false,
                        screen = "success",
                        savedExpense = bill.copy(id = id),
                        saveError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        saveError = if (e is IllegalArgumentException) e.message
                        else "Couldn't save the expense. Check free storage and retry."
                    )
                }
            }
        }
    }

    fun deleteExpense(id: Long) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true, saveError = null) }
        viewModelScope.launch {
            try {
                repository.deleteExpense(id)
                _uiState.update { it.copy(saving = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        saveError = "Couldn't delete the expense. Check free storage and retry."
                    )
                }
            }
        }
    }
}