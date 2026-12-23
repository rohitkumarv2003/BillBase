package com.billbase

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MemberHistoryState(
    val loading: Boolean = true,
    val bills: List<BillWithShares> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val error: String? = null
)

class MemberHistoryViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val database = BillBaseDatabase.getInstance(application)
    private val billDao = database.billDao()
    private val paymentDao = database.paymentDao()

    private val _uiState = MutableStateFlow(MemberHistoryState())
    val uiState = _uiState.asStateFlow()

    fun start() {
        viewModelScope.launch {
            try {
                combine(
                    billDao.observeAllBills(),
                    paymentDao.observeAllPayments()
                ) { bills, payments -> bills to payments }
                    .collect { (bills, payments) ->
                        _uiState.update {
                            it.copy(
                                loading = false,
                                bills = bills,
                                payments = payments,
                                error = null
                            )
                        }
                    }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        error = "Couldn't load transaction history."
                    )
                }
            }
        }
    }
}