package com.billbase

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private val Dbg = Color(0xFFF5F3F9)
private val Dink = Color(0xFF1D1A25)
private val Dpurple = Color(0xFF5738BC)
private val Dlav = Color(0xFFEBE5FC)
private val Dmuted = Color(0xFF686179)
private val Ddanger = Color(0xFFAF3654)
private val DdangerBg = Color(0xFFFBEAF0)

@Composable
fun EventDetailScreen(
    event: EventEntity?,
    members: List<MemberEntity>,
    memberships: List<EventMemberEntity>,
    loading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onEditEvent: (EventEntity) -> Unit,
    onDeleteEvent: (Long) -> Unit,
    onToggleClosed: (EventEntity) -> Unit,
    onOpenEventMembers: () -> Unit,
    onOpenAddMember: () -> Unit,
    onOpenMember: (Long) -> Unit
) {
    val repayVm: RepaymentsViewModel = viewModel()
    val expenseVm: ExpensesViewModel = viewModel()
    val repayState by repayVm.uiState.collectAsStateWithLifecycle()
    val expenseState by expenseVm.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(event?.id) {
        event?.let {
            repayVm.observeEvent(it.id)
            expenseVm.observeEvent(it.id)
        }
    }

    var selectedTab by rememberSaveable(event?.id) { mutableStateOf(0) }
    var detailRow by remember { mutableStateOf<TransactionRow?>(null) }
    var editBill by remember { mutableStateOf<BillWithShares?>(null) }
    var editPayment by remember { mutableStateOf<PaymentEntity?>(null) }
    var confirmDeleteEvent by remember { mutableStateOf(false) }

    val activeIds = memberships
        .filter { it.eventId == event?.id && it.active }
        .map { it.memberId }.toSet()
    val activeMembers = members.filter { it.id in activeIds }
    val stateMatches = event != null && repayState.eventId == event.id

    if (detailRow != null) {
        val row = detailRow!!
        PaymentDetailScreen(
            row = row,
            members = members,
            eventName = event?.name ?: "",
            onBack = { detailRow = null },
            onEdit = {
                detailRow = null
                when (row) {
                    is TransactionRow.Bill -> editBill = row.bill
                    is TransactionRow.Payment -> editPayment = row.payment
                }
            },
            onDelete = {
                detailRow = null
                when (row) {
                    is TransactionRow.Bill -> expenseVm.deleteExpense(row.id)
                    is TransactionRow.Payment -> repayVm.deleteRepayment(row.id)
                }
            }
        )
        return
    }

    if (editBill != null && event != null) {
        val bill = editBill!!.bill
        AddExpenseScreen(
            event = event,
            members = activeMembers,
            state = expenseState,
            editingBill = bill,
            existingShares = editBill!!.shares,
            onClose = { editBill = null },
            onSave = { savedBill, participants ->
                expenseVm.saveExpense(savedBill, participants)
                editBill = null
            }
        )
        return
    }

    if (editPayment != null && event != null) {
        val payment = editPayment!!
        AddRepaymentScreen(
            event = event,
            members = activeMembers,
            state = repayState,
            editingPayment = payment,
            onClose = { editPayment = null },
            onSave = { eventId, fromId, toId, amount, name, desc, date ->
                repayVm.saveRepaymentEdit(
                    id = payment.id, eventId = eventId, fromId = fromId,
                    toId = toId, amount = amount, name = name,
                    description = desc, date = date
                )
                editPayment = null
            }
        )
        return
    }

    if (stateMatches && event != null) {
        when (repayState.screen) {
            "add" -> {
                AddRepaymentScreen(
                    event = event,
                    members = activeMembers,
                    state = repayState,
                    onClose = repayVm::showDetail,
                    onSave = repayVm::saveRepayment
                )
                return
            }
            "success" -> {
                RepaymentSavedScreen(
                    payment = repayState.savedPayment,
                    members = activeMembers,
                    onDone = { selectedTab = 2; repayVm.showDetail() }
                )
                return
            }
        }
    }

    if (event != null && expenseState.eventId == event.id) {
        when (expenseState.screen) {
            "add" -> {
                AddExpenseScreen(
                    event = event,
                    members = activeMembers,
                    state = expenseState,
                    onClose = expenseVm::showDetail,
                    onSave = expenseVm::saveExpense
                )
                return
            }
            "success" -> {
                ExpenseSavedScreen(
                    bill = expenseState.savedExpense,
                    onDone = { selectedTab = 2; expenseVm.showDetail() }
                )
                return
            }
        }
    }

    BackHandler(onBack = onBack)

    val waiting = loading || !stateMatches || repayState.loading
    val screenError = error ?: repayState.readError
    val ledger = if (stateMatches) repayState.ledger else EventLedger()
    val displayIds = (activeMembers.map { it.id } + ledger.balances.keys)
        .distinct().sorted()

    fun name(id: Long): String =
        members.find { it.id == id }?.name ?: "Member #$id"

    Surface(Modifier.fillMaxSize(), color = Dbg) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 22.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) { Text("←", fontSize = 24.sp) }
                Text(
                    event?.name ?: "Event",
                    color = Dink,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (event != null) {
                    TextButton(onClick = { onEditEvent(event) }) {
                        Text("Edit", color = Dpurple, fontSize = 13.sp)
                    }
                }
            }

            if (event != null) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (event.closed) {
                        Surface(
                            color = Dlav,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                "Closed",
                                Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                color = Dmuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { onToggleClosed(event) }) {
                        Text(
                            if (event.closed) "Reopen" else "Close event",
                            color = Dpurple,
                            fontSize = 12.sp
                        )
                    }
                    TextButton(onClick = { confirmDeleteEvent = true }) {
                        Text("Delete Event", color = Ddanger, fontSize = 12.sp)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                when {
                    screenError != null -> item {
                        DMessageCard("Couldn't load event", screenError)
                    }
                    event == null && !loading -> item {
                        DMessageCard("Event unavailable", "Go back and try again.")
                    }
                    waiting -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                    event != null -> {
                        item { EventSpendCard(event, ledger.totalSpendPaise) }
                        if (event.description.isNotBlank()) item {
                            DMessageCard("About this event", event.description)
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Members", "Settlements", "Spent History")
                                    .forEachIndexed { idx, label ->
                                        val sel = selectedTab == idx
                                        Button(
                                            onClick = { selectedTab = idx },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(100.dp),
                                            contentPadding = PaddingValues(
                                                horizontal = 4.dp, vertical = 12.dp
                                            ),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (sel) Dink else Dlav,
                                                contentColor = if (sel) Color.White else Dink
                                            )
                                        ) { Text(label, fontSize = 11.sp) }
                                    }
                            }
                        }

                        when (selectedTab) {
                            0 -> {
                                item {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = onOpenAddMember,
                                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                            shape = RoundedCornerShape(100.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Dink,
                                                contentColor = Color.White
                                            )
                                        ) { Text("+ Add Member") }
                                        Button(
                                            onClick = onOpenEventMembers,
                                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                            shape = RoundedCornerShape(100.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color.White,
                                                contentColor = Dink
                                            )
                                        ) { Text("See all members") }
                                    }
                                }

                                if (displayIds.isEmpty()) item {
                                    DMessageCard(
                                        "No members in this event",
                                        "Tap Add Member to include people."
                                    )
                                }
                                items(displayIds, key = { it }) { memberId ->
                                    val balance = ledger.balances[memberId] ?: 0L
                                    val status = when {
                                        balance < 0L -> "Have to pay"
                                        balance > 0L -> "Will receive"
                                        else -> "Settled"
                                    }
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenMember(memberId) }
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                name(memberId),
                                                Modifier.weight(1f),
                                                color = Dink,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    ExpenseMath.formatAmount(
                                                        if (balance < 0L) -balance else balance
                                                    ),
                                                    color = Dink,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    status,
                                                    color = when {
                                                        balance < 0L -> Ddanger
                                                        balance > 0L -> Color(0xFF17653F)
                                                        else -> Dmuted
                                                    },
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Text("›", color = Dmuted, fontSize = 22.sp)
                                        }
                                    }
                                }
                            }

                            1 -> {
                                val settlements = ledger.settlements
                                if (settlements.isEmpty()) item {
                                    DMessageCard(
                                        "No settlements suggested",
                                        "All members are settled, or there are no bills yet."
                                    )
                                } else {
                                    item {
                                        Text(
                                            "Suggested payments (${settlements.size})",
                                            color = Dink,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }
                                    items(settlements, key = { "${it.from}-${it.to}-${it.amountPaise}" }) { s ->
                                        Surface(
                                            color = Color.White,
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                Modifier.fillMaxWidth().padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        "${name(s.from)} → ${name(s.to)}",
                                                        color = Dink,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        "Pays ${name(s.to)}",
                                                        color = Dmuted,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                                Text(
                                                    ExpenseMath.formatAmount(s.amountPaise),
                                                    color = Dink,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    item {
                                        Text(
                                            "This is a minimal suggestion — tap " +
                                                    "Repay at the bottom to record the " +
                                                    "actual payment.",
                                            color = Dmuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            else -> {
                                val rows = ledger.asRows()
                                if (rows.isEmpty()) item {
                                    DMessageCard(
                                        "No history yet",
                                        "Tap Add Expense or Repay to start."
                                    )
                                }
                                items(rows, key = { "${it.kind}-${it.id}" }) { row ->
                                    TransactionListRow(
                                        row = row,
                                        memberName = { name(it) },
                                        onClick = { detailRow = row }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (event != null && !waiting && screenError == null) {
                Row(
                    Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = expenseVm::openAddExpense,
                        enabled = activeMembers.isNotEmpty(),
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Dink,
                            contentColor = Color.White
                        )
                    ) { Text("+ Add Expense") }
                    Button(
                        onClick = repayVm::openAddRepayment,
                        enabled = activeMembers.size >= 2,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Dink
                        )
                    ) { Text("Repay") }
                }
            }
        }
    }

    if (confirmDeleteEvent && event != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteEvent = false },
            title = { Text("Delete this event?") },
            text = {
                Text(
                    "This permanently removes the event, its members' " +
                            "participation, and all its bills, shares, " +
                            "and payments. There is no undo and no cloud backup."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteEvent = false
                    onDeleteEvent(event.id)
                }) { Text("Delete", color = Ddanger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteEvent = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TransactionListRow(
    row: TransactionRow,
    memberName: (Long) -> String,
    onClick: () -> Unit
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(row.name, color = Dink, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    when (val r = row) {
                        is TransactionRow.Bill ->
                            "Paid by ${memberName(r.bill.bill.payerId)} · " +
                                    "${r.bill.shares.size} share" +
                                    (if (r.bill.shares.size == 1) "" else "s")
                        is TransactionRow.Payment ->
                            "${memberName(r.payment.fromMemberId)} → " +
                                    memberName(r.payment.toMemberId)
                    },
                    color = Dmuted,
                    fontSize = 12.sp,
                    maxLines = 1
                )
                Text(eventDateLabel(row.date), color = Dpurple, fontSize = 11.sp)
            }
            Text(
                ExpenseMath.formatAmount(row.amountPaise),
                color = if (row.kind == "payment") Color(0xFF17653F) else Dink,
                fontWeight = FontWeight.Bold
            )
            Text("›", color = Dmuted, fontSize = 22.sp)
        }
    }
}

@Composable
private fun EventSpendCard(event: EventEntity, totalPaise: Long) {
    Box(
        Modifier.fillMaxWidth().background(
            brush = Brush.linearGradient(listOf(Color(0xFF231B34), Color(0xFF7055AA))),
            shape = RoundedCornerShape(28.dp)
        )
    ) {
        Column(
            Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "TOTAL SPEND",
                    Modifier.weight(1f),
                    color = Dlav,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(color = Color(0xFFE0FFA5), shape = RoundedCornerShape(50.dp)) {
                    Text(
                        if (event.closed) "Event closed" else "Event active",
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        color = Dink,
                        fontSize = 11.sp
                    )
                }
            }
            Text(
                ExpenseMath.formatAmount(totalPaise),
                color = Color.White,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "${eventDateLabel(event.startDate)} – ${eventDateLabel(event.endDate)}",
                color = Color.White,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun DMessageCard(title: String, message: String) {
    Surface(
        Modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, color = Dink, fontWeight = FontWeight.Bold)
            Text(message, color = Dmuted, fontSize = 13.sp, lineHeight = 20.sp)
        }
    }
}