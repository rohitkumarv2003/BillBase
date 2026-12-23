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

data class RepaymentsUiState(
    val eventId: Long = 0L,
    val ledger: EventLedger = EventLedger(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val screen: String = "detail",
    val readError: String? = null,
    val saveError: String? = null,
    val savedPayment: PaymentEntity? = null
)

class RepaymentsViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = RepaymentRepository(
        BillBaseDatabase.getInstance(application)
    )

    private val _uiState = MutableStateFlow(RepaymentsUiState())
    val uiState = _uiState.asStateFlow()

    private var observedEventId: Long? = null
    private var observation: Job? = null

    fun observeEvent(eventId: Long) {
        if (observedEventId == eventId) return
        observation?.cancel()
        observedEventId = eventId
        _uiState.value = RepaymentsUiState(eventId = eventId)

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
                        readError = "Couldn't read event data. Close and reopen."
                    )
                }
            }
        }
    }

    fun openAddRepayment() {
        val s = _uiState.value
        if (s.saving || s.loading || s.readError != null) return
        _uiState.update {
            it.copy(screen = "add", saveError = null, savedPayment = null)
        }
    }

    fun showDetail() {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(screen = "detail", saveError = null) }
    }

    fun saveRepayment(
        eventId: Long,
        fromId: Long,
        toId: Long,
        amountPaise: Long,
        name: String,
        description: String,
        date: Long
    ) {
        if (_uiState.value.saving) return
        if (eventId != _uiState.value.eventId) {
            _uiState.update {
                it.copy(saveError = "Event changed. Close and try again.")
            }
            return
        }

        _uiState.update { it.copy(saving = true, saveError = null) }

        viewModelScope.launch {
            try {
                val payment = PaymentEntity(
                    eventId = eventId,
                    fromMemberId = fromId,
                    toMemberId = toId,
                    amountPaise = amountPaise,
                    name = name,
                    description = description,
                    date = date
                )
                val id = repository.addRepayment(payment)
                _uiState.update {
                    it.copy(
                        saving = false,
                        screen = "success",
                        savedPayment = payment.copy(id = id),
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
                        else "Couldn't save repayment. Check free storage."
                    )
                }
            }
        }
    }
    fun saveRepaymentEdit(
        id: Long,
        eventId: Long,
        fromId: Long,
        toId: Long,
        amount: Long,
        name: String,
        description: String,
        date: Long
    ) {
        if (_uiState.value.saving) return
        if (eventId != _uiState.value.eventId) {
            _uiState.update {
                it.copy(saveError = "Event changed. Close and try again.")
            }
            return
        }
        _uiState.update { it.copy(saving = true, saveError = null) }

        viewModelScope.launch {
            try {
                val payment = PaymentEntity(
                    id = id,
                    eventId = eventId,
                    fromMemberId = fromId,
                    toMemberId = toId,
                    amountPaise = amount,
                    name = name,
                    description = description,
                    date = date
                )
                repository.updateRepayment(payment)
                _uiState.update { it.copy(saving = false, saveError = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        saveError = if (e is IllegalArgumentException) e.message
                        else "Couldn't update repayment. Check free storage."
                    )
                }
            }
        }
    }

    fun deleteRepayment(id: Long) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true, saveError = null) }
        viewModelScope.launch {
            try {
                repository.deleteRepayment(id)
                _uiState.update { it.copy(saving = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        saveError = "Couldn't delete the repayment. Check free storage."
                    )
                }
            }
        }
    }
}