package com.billbase

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MembersUiState(
    val members: List<MemberEntity> = emptyList(),
    val allMembers: List<MemberEntity> = emptyList(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val screen: String = "home",
    val editingMember: MemberEntity? = null,
    val error: String? = null
)

class MembersViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = MemberRepository(
        BillBaseDatabase.getInstance(application).memberDao()
    )

    private val _uiState = MutableStateFlow(MembersUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                launch {
                    repository.activeMembers.collect { members ->
                        _uiState.update {
                            it.copy(members = members, loading = false)
                        }
                    }
                }
                launch {
                    repository.allMembers.collect { all ->
                        _uiState.update { it.copy(allMembers = all) }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        error = "Couldn't read saved members. " +
                                "Close and reopen the app to retry."
                    )
                }
            }
        }
    }

    fun openAddMember() {
        if (_uiState.value.saving) return
        _uiState.update {
            it.copy(screen = "add", editingMember = null, error = null)
        }
    }

    fun openEditMember(member: MemberEntity) {
        if (_uiState.value.saving) return
        _uiState.update {
            it.copy(screen = "add", editingMember = member, error = null)
        }
    }

    fun goHome() {
        if (_uiState.value.saving) return
        _uiState.update {
            it.copy(screen = "home", editingMember = null, error = null)
        }
    }

    fun saveMember(name: String, contact: String) {
        if (_uiState.value.saving) return

        if (name.isBlank()) {
            _uiState.update { it.copy(error = "Please enter a member name.") }
            return
        }

        _uiState.update { it.copy(saving = true, error = null) }

        viewModelScope.launch {
            try {
                val editing = _uiState.value.editingMember
                if (editing == null) {
                    repository.addMember(name, contact)
                } else {
                    repository.updateMember(editing.id, name, contact)
                }
                _uiState.update {
                    it.copy(
                        saving = false,
                        screen = "success",
                        editingMember = editing,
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
                        else "Couldn't save the member. Check free storage and retry."
                    )
                }
            }
        }
    }

    fun archiveMember(id: Long) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                repository.archiveMember(id)
                _uiState.update { it.copy(saving = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        error = "Couldn't archive the member. Check free storage."
                    )
                }
            }
        }
    }
}