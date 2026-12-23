package com.billbase

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EventsUiState(
    val events: List<EventEntity> = emptyList(),
    val memberships: List<EventMemberEntity> = emptyList(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val screen: String = "home",
    val editingEvent: EventEntity? = null,
    val error: String? = null
)

class EventsViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = EventRepository(
        BillBaseDatabase.getInstance(application)
    )

    private val _uiState = MutableStateFlow(EventsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                combine(
                    repository.events,
                    repository.memberships
                ) { events, memberships -> events to memberships }
                    .collect { (events, memberships) ->
                        _uiState.update {
                            it.copy(
                                events = events,
                                memberships = memberships,
                                loading = false
                            )
                        }
                    }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        error = "Couldn't read saved events. " +
                                "Close and reopen the app to retry."
                    )
                }
            }
        }
    }

    fun openAddEvent() {
        if (_uiState.value.saving) return
        _uiState.update {
            it.copy(screen = "add", editingEvent = null, error = null)
        }
    }

    fun openEditEvent(event: EventEntity) {
        if (_uiState.value.saving) return
        _uiState.update {
            it.copy(screen = "add", editingEvent = event, error = null)
        }
    }

    fun goHome() {
        if (_uiState.value.saving) return
        _uiState.update {
            it.copy(screen = "home", editingEvent = null, error = null)
        }
    }

    fun saveEvent(
        name: String,
        description: String,
        startDate: Long,
        endDate: Long,
        memberIds: Set<Long>
    ) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true, error = null) }

        viewModelScope.launch {
            try {
                val editing = _uiState.value.editingEvent
                if (editing == null) {
                    repository.createEvent(name, description, startDate, endDate, memberIds)
                } else {
                    repository.updateEvent(
                        editing.id, name, description, startDate, endDate, memberIds
                    )
                }
                _uiState.update {
                    it.copy(
                        saving = false,
                        screen = "success",
                        editingEvent = editing,
                        error = null
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        error = if (e is IllegalArgumentException) e.message
                        else "Couldn't save the event. Check free storage and retry."
                    )
                }
            }
        }
    }

    fun deleteEvent(id: Long) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                repository.deleteEvent(id)
                _uiState.update { it.copy(saving = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        error = "Couldn't delete the event. Check free storage."
                    )
                }
            }
        }
    }

    fun addExistingMember(eventId: Long, memberId: Long) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                repository.addExistingMember(eventId, memberId)
                _uiState.update { it.copy(saving = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        error = if (e is IllegalArgumentException) e.message
                        else "Couldn't add member. Check free storage."
                    )
                }
            }
        }
    }

    fun removeMemberFromEvent(eventId: Long, memberId: Long) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                repository.removeMemberFromEvent(eventId, memberId)
                _uiState.update { it.copy(saving = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        error = "Couldn't remove member. Check free storage."
                    )
                }
            }
        }
    }

    fun addNewMemberToEvent(eventId: Long, name: String, contact: String) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                repository.saveNewMemberAndAddToEvent(eventId, name, contact)
                _uiState.update { it.copy(saving = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        error = if (e is IllegalArgumentException) e.message
                        else "Couldn't add the member. Check free storage."
                    )
                }
            }
        }
    }

    fun setEventClosed(id: Long, closed: Boolean) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                repository.setEventClosed(id, closed)
                _uiState.update { it.copy(saving = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        error = "Couldn't update event status. Check free storage."
                    )
                }
            }
        }
    }
}