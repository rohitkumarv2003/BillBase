package com.billbase

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF5738BC),
                    background = Color(0xFFF5F3F9),
                    surface = Color.White,
                    onBackground = Color(0xFF1D1A25),
                    onSurface = Color(0xFF1D1A25)
                )
            ) {
                val membersViewModel: MembersViewModel = viewModel()
                val eventsViewModel: EventsViewModel = viewModel()
                val homeViewModel: HomeLedgerViewModel = viewModel()
                val historyViewModel: MemberHistoryViewModel = viewModel()
                val repaymentsViewModel: RepaymentsViewModel = viewModel()
                val expensesViewModel: ExpensesViewModel = viewModel()

                val membersState by membersViewModel.uiState.collectAsStateWithLifecycle()
                val eventsState by eventsViewModel.uiState.collectAsStateWithLifecycle()
                val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
                val historyState by historyViewModel.uiState.collectAsStateWithLifecycle()
                val repaymentsState by repaymentsViewModel.uiState.collectAsStateWithLifecycle()
                val expensesState by expensesViewModel.uiState.collectAsStateWithLifecycle()
                val wallpaper by homeViewModel.wallpaper.collectAsStateWithLifecycle()

                LaunchedEffect(Unit) { historyViewModel.start() }

                var selectedTab by rememberSaveable { mutableStateOf(0) }
                var selectedEventId by rememberSaveable { mutableStateOf<Long?>(null) }
                var showMembersDirectory by rememberSaveable { mutableStateOf(false) }
                var showEventsDirectory by rememberSaveable { mutableStateOf(false) }
                var selectedMemberId by rememberSaveable { mutableStateOf<Long?>(null) }
                var showMemberHistory by rememberSaveable { mutableStateOf(false) }
                var showEventMembersDir by rememberSaveable { mutableStateOf(false) }
                var showAddMemberToEvent by rememberSaveable { mutableStateOf(false) }
                var showSettings by rememberSaveable { mutableStateOf(false) }
                var showGlobalAddPayment by rememberSaveable { mutableStateOf(false) }
                var globalSubmitted by rememberSaveable { mutableStateOf(false) }

                // When either VM flips to "success" while the global form
                // is open, close the global form and route to that event's
                // detail so the shared confirmation screen is shown.
                LaunchedEffect(expensesState.screen, repaymentsState.screen) {
                    if (!showGlobalAddPayment) return@LaunchedEffect
                    val expDone = expensesState.screen == "success"
                    val repDone = repaymentsState.screen == "success"
                    if (expDone || repDone) {
                        val targetEventId =
                            expensesState.eventId.takeIf { expDone && it != 0L }
                                ?: repaymentsState.eventId.takeIf { repDone && it != 0L }
                                ?: 0L
                        showGlobalAddPayment = false
                        globalSubmitted = false
                        if (targetEventId != 0L) {
                            selectedEventId = targetEventId
                        }
                    }
                }

                Box(
                    Modifier
                        .fillMaxSize()
                        .background(wallpaperBrush(wallpaper))
                ) {
                    when {
                        membersState.screen == "add" -> {
                            AddMemberScreen(
                                state = membersState,
                                onClose = membersViewModel::goHome,
                                onSave = membersViewModel::saveMember
                            )
                        }
                        membersState.screen == "success" -> {
                            MemberAddedScreen(
                                wasEdit = membersState.editingMember != null,
                                onDone = membersViewModel::goHome
                            )
                        }
                        eventsState.screen == "add" -> {
                            AddEventScreen(
                                state = eventsState,
                                members = membersState.members,
                                membersLoading = membersState.loading,
                                membersError = membersState.error,
                                onClose = eventsViewModel::goHome,
                                onSave = eventsViewModel::saveEvent
                            )
                        }
                        eventsState.screen == "success" -> {
                            EventAddedScreen(
                                wasEdit = eventsState.editingEvent != null,
                                onDone = eventsViewModel::goHome
                            )
                        }
                        showSettings -> {
                            SettingsScreen(
                                wallpaper = wallpaper,
                                onWallpaperChange = homeViewModel::setWallpaper,
                                onReset = {
                                    homeViewModel.resetAll()
                                    showSettings = false
                                    selectedEventId = null
                                    selectedMemberId = null
                                    showMembersDirectory = false
                                    showEventsDirectory = false
                                    showMemberHistory = false
                                    showEventMembersDir = false
                                    showAddMemberToEvent = false
                                    showGlobalAddPayment = false
                                    selectedTab = 0
                                },
                                onBack = { showSettings = false }
                            )
                        }
                        showGlobalAddPayment -> {
                            val errorMsg = expensesState.saveError
                                ?: repaymentsState.saveError
                            GlobalAddPaymentScreen(
                                events = eventsState.events,
                                memberships = eventsState.memberships,
                                allMembers = membersState.members,
                                saving = expensesState.saving || repaymentsState.saving,
                                error = errorMsg,
                                onClose = { showGlobalAddPayment = false },
                                onSaveExpense = { eventId, payerId, participants,
                                                  amountPaise, name, description, date, splitAll ->
                                    expensesViewModel.observeEvent(eventId)
                                    expensesViewModel.saveExpense(
                                        BillEntity(
                                            eventId = eventId,
                                            payerId = payerId,
                                            amountPaise = amountPaise,
                                            name = name,
                                            description = description,
                                            date = date,
                                            splitWithAll = splitAll
                                        ),
                                        participants
                                    )
                                    globalSubmitted = true
                                },
                                onSaveRepayment = { eventId, fromId, toId,
                                                    amountPaise, name, description, date ->
                                    repaymentsViewModel.observeEvent(eventId)
                                    repaymentsViewModel.saveRepayment(
                                        eventId = eventId,
                                        fromId = fromId,
                                        toId = toId,
                                        amountPaise = amountPaise,
                                        name = name,
                                        description = description,
                                        date = date
                                    )
                                    globalSubmitted = true
                                }
                            )
                        }
                        showAddMemberToEvent && selectedEventId != null -> {
                            val event = eventsState.events.find { it.id == selectedEventId }
                            val ids = eventsState.memberships
                                .filter { it.eventId == selectedEventId && it.active }
                                .map { it.memberId }.toSet()
                            val eventMembers = membersState.members.filter { it.id in ids }
                            AddMemberToEventScreen(
                                event = event,
                                existingMembers = eventMembers,
                                allGlobalMembers = membersState.members,
                                saving = eventsState.saving,
                                onClose = { showAddMemberToEvent = false },
                                onAddExisting = { memberId ->
                                    selectedEventId?.let {
                                        eventsViewModel.addExistingMember(it, memberId)
                                    }
                                    showAddMemberToEvent = false
                                },
                                onSaveNew = { name, contact ->
                                    selectedEventId?.let {
                                        eventsViewModel.addNewMemberToEvent(it, name, contact)
                                    }
                                    showAddMemberToEvent = false
                                }
                            )
                        }
                        showEventMembersDir && selectedEventId != null -> {
                            val event = eventsState.events.find { it.id == selectedEventId }
                            val ids = eventsState.memberships
                                .filter { it.eventId == selectedEventId && it.active }
                                .map { it.memberId }.toSet()
                            val eventMembers = membersState.members.filter { it.id in ids }
                            val balances = if (
                                repaymentsState.eventId == selectedEventId &&
                                !repaymentsState.loading
                            ) repaymentsState.ledger.balances else homeState.balances

                            EventMembersDirectoryScreen(
                                event = event,
                                eventMembers = eventMembers,
                                balances = balances,
                                onBack = { showEventMembersDir = false },
                                onAddMember = {
                                    showEventMembersDir = false
                                    showAddMemberToEvent = true
                                },
                                onRemoveMember = { memberId ->
                                    selectedEventId?.let {
                                        eventsViewModel.removeMemberFromEvent(it, memberId)
                                    }
                                }
                            )
                        }
                        showMemberHistory && selectedMemberId != null -> {
                            val member = membersState.members.find { it.id == selectedMemberId }
                            MemberHistoryScreen(
                                member = member,
                                state = historyState,
                                events = eventsState.events,
                                members = membersState.members,
                                onBack = { showMemberHistory = false },
                                onOpenRow = { row ->
                                    showMemberHistory = false
                                    selectedMemberId = null
                                    selectedEventId = row.eventId
                                }
                            )
                        }
                        selectedMemberId != null -> {
                            val member = membersState.members.find { it.id == selectedMemberId }
                            MemberOverviewScreen(
                                member = member,
                                balance = homeState.balances[selectedMemberId] ?: 0L,
                                hasActivity = selectedMemberId in homeState.balances,
                                events = eventsState.events,
                                bills = emptyList(),
                                payments = emptyList(),
                                memberships = eventsState.memberships,
                                onBack = { selectedMemberId = null },
                                onEdit = {
                                    member?.let { membersViewModel.openEditMember(it) }
                                },
                                onArchive = {
                                    selectedMemberId?.let { membersViewModel.archiveMember(it) }
                                    selectedMemberId = null
                                },
                                onOpenHistory = { showMemberHistory = true },
                                onOpenEvent = { eventId ->
                                    selectedMemberId = null
                                    selectedEventId = eventId
                                }
                            )
                        }
                        showMembersDirectory -> {
                            MembersDirectoryScreen(
                                members = membersState.members,
                                balances = homeState.balances,
                                loading = membersState.loading,
                                error = membersState.error,
                                onBack = { showMembersDirectory = false },
                                onAddMember = {
                                    showMembersDirectory = false
                                    membersViewModel.openAddMember()
                                },
                                onMemberClick = { id ->
                                    showMembersDirectory = false
                                    selectedMemberId = id
                                }
                            )
                        }
                        showEventsDirectory -> {
                            EventsDirectoryScreen(
                                events = eventsState.events,
                                memberships = eventsState.memberships,
                                members = membersState.members,
                                eventSpends = homeState.eventSpends,
                                loading = eventsState.loading,
                                error = eventsState.error,
                                onBack = { showEventsDirectory = false },
                                onOpenEvent = { eventId ->
                                    showEventsDirectory = false
                                    selectedEventId = eventId
                                },
                                onAddEvent = {
                                    showEventsDirectory = false
                                    eventsViewModel.openAddEvent()
                                }
                            )
                        }
                        selectedEventId != null -> {
                            EventDetailScreen(
                                event = eventsState.events.find { it.id == selectedEventId },
                                members = membersState.members,
                                memberships = eventsState.memberships,
                                loading = eventsState.loading || membersState.loading,
                                error = eventsState.error ?: membersState.error,
                                onBack = {
                                    selectedEventId = null
                                    selectedTab = 1
                                },
                                onEditEvent = { eventsViewModel.openEditEvent(it) },
                                onDeleteEvent = { eventsViewModel.deleteEvent(it) },
                                onToggleClosed = { event ->
                                    eventsViewModel.setEventClosed(event.id, !event.closed)
                                },
                                onOpenEventMembers = { showEventMembersDir = true },
                                onOpenAddMember = { showAddMemberToEvent = true },
                                onOpenMember = { selectedMemberId = it }
                            )
                        }
                        else -> {
                            HomeScreen(
                                membersState = membersState,
                                eventsState = eventsState,
                                ledgerState = homeState,
                                selectedTab = selectedTab,
                                onTabSelected = { selectedTab = it },
                                onAddMember = membersViewModel::openAddMember,
                                onAddEvent = eventsViewModel::openAddEvent,
                                onOpenEvent = { selectedEventId = it },
                                onOpenMember = { selectedMemberId = it },
                                onSeeAllMembers = { showMembersDirectory = true },
                                onSeeAllEvents = { showEventsDirectory = true },
                                onOpenSettings = { showSettings = true },
                                onOpenAddPayment = { showGlobalAddPayment = true }
                            )
                        }
                    }
                }
            }
        }
    }
}