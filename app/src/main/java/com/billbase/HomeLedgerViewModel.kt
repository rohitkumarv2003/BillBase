package com.billbase

import androidx.room.withTransaction
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeLedgerState(
    val loading: Boolean = true,
    val balances: Map<Long, Long> = emptyMap(),
    val eventSpends: Map<Long, Long> = emptyMap(),
    val totalUnsettled: Long = 0L,
    val error: String? = null
)

class HomeLedgerViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val database = BillBaseDatabase.getInstance(application)
    private val repository = RepaymentRepository(database)

    private val prefs = application.getSharedPreferences(
        "appearance", Application.MODE_PRIVATE
    )

    private val _wallpaper = MutableStateFlow(prefs.getInt("wallpaper", 0))
    val wallpaper = _wallpaper.asStateFlow()

    val uiState = repository.observeAll()
        .flowOn(Dispatchers.Default)
        .catch {
            emit(
                HomeLedgerState(
                    loading = false,
                    error = "Couldn't calculate Home balances. " +
                            "Close and reopen the app to retry."
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeLedgerState()
        )

    fun setWallpaper(index: Int) {
        _wallpaper.value = index
        prefs.edit().putInt("wallpaper", index).apply()
    }

    fun resetAll() {
        viewModelScope.launch {
            try {
                database.withTransaction {
                    database.paymentDao().deleteAll()
                    database.billDao().deleteAllBills()
                    database.eventDao().deleteAll()
                    database.memberDao().deleteAll()
                }
                prefs.edit().clear().apply()
                _wallpaper.value = 0
            } catch (_: Exception) {
                // Swallowed — reset is best-effort; user can retry.
            }
        }
    }
}