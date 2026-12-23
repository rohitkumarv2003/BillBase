package com.billbase

import androidx.compose.foundation.clickable
import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

private val GpBg = Color(0xFFF5F3F9)
private val GpInk = Color(0xFF1D1A25)
private val GpPurple = Color(0xFF5738BC)
private val GpLav = Color(0xFFEBE5FC)
private val GpMuted = Color(0xFF686179)

@Composable
fun GlobalAddPaymentScreen(
    events: List<EventEntity>,
    memberships: List<EventMemberEntity>,
    allMembers: List<MemberEntity>,
    saving: Boolean,
    error: String?,
    onClose: () -> Unit,
    onSaveExpense: (
        eventId: Long,
        payerId: Long,
        participants: Set<Long>,
        amountPaise: Long,
        name: String,
        description: String,
        date: Long,
        splitWithAll: Boolean
    ) -> Unit,
    onSaveRepayment: (
        eventId: Long,
        fromId: Long,
        toId: Long,
        amountPaise: Long,
        name: String,
        description: String,
        date: Long
    ) -> Unit
) {
    var eventId by rememberSaveable { mutableStateOf(0L) }
    var kind by rememberSaveable { mutableStateOf(0) } // 0=expense, 1=repayment
    var payerId by rememberSaveable { mutableStateOf(0L) }
    var toId by rememberSaveable { mutableStateOf(0L) }
    var amount by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var splitWithAll by rememberSaveable { mutableStateOf(true) }
    var selectedIds by rememberSaveable { mutableStateOf(arrayListOf<Long>()) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    BackHandler { if (!saving) onClose() }

    val eventMemberIds = remember(eventId, memberships) {
        memberships
            .filter { it.eventId == eventId && it.active }
            .map { it.memberId }
            .toSet()
    }
    val eventMembers = allMembers.filter { it.id in eventMemberIds }

    fun memberName(id: Long): String =
        allMembers.find { it.id == id }?.name ?: "Member #$id"

    Surface(Modifier.fillMaxSize(), color = GpBg) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 22.dp)
        ) {
            Row(
                Modifier.padding(top = 12.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(enabled = !saving, onClick = onClose) {
                    Text("←", fontSize = 24.sp)
                }
                Text(
                    "Add Payment",
                    color = GpInk,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column {
                    Text(
                        "PAYMENT RECORD",
                        color = GpPurple,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Add Payment",
                        color = GpInk,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(color = Color.White, shape = RoundedCornerShape(26.dp)) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Type selector
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(GpLav, RoundedCornerShape(100.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("Expense", "Repayment").forEachIndexed { idx, label ->
                                val sel = kind == idx
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .background(
                                            if (sel) GpInk else Color.Transparent,
                                            RoundedCornerShape(100.dp)
                                        )
                                        .clickable(enabled = !saving) { kind = idx }                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        color = if (sel) Color.White else GpInk,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Event selector
                        Text("Event", color = GpInk, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        if (events.isEmpty()) {
                            Text(
                                "No events yet. Close this form and create an event first.",
                                color = GpMuted,
                                fontSize = 13.sp
                            )
                        } else {
                            var eventMenu by remember { mutableStateOf(false) }
                            Box {
                                OutlinedButton(
                                    onClick = { eventMenu = true },
                                    enabled = !saving,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(
                                        events.find { it.id == eventId }?.name
                                            ?: "Select event",
                                        modifier = Modifier.weight(1f),
                                        color = GpInk
                                    )
                                    Text("⌄")
                                }
                                DropdownMenu(
                                    expanded = eventMenu,
                                    onDismissRequest = { eventMenu = false }
                                ) {
                                    events.forEach { event ->
                                        DropdownMenuItem(
                                            text = { Text(event.name) },
                                            onClick = {
                                                eventId = event.id
                                                eventMenu = false
                                                payerId = 0L
                                                toId = 0L
                                                selectedIds = arrayListOf()
                                                localError = null
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Date
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Date", Modifier.weight(1f), color = GpMuted, fontSize = 13.sp)
                            TextButton(
                                enabled = !saving,
                                onClick = {
                                    val cur = LocalDate.ofEpochDay(date)
                                    DatePickerDialog(
                                        context,
                                        { _, y, m, d ->
                                            date = LocalDate.of(y, m + 1, d).toEpochDay()
                                        },
                                        cur.year, cur.monthValue - 1, cur.dayOfMonth
                                    ).show()
                                }
                            ) { Text(eventDateLabel(date), color = GpPurple) }
                        }

                        // Name + description
                        GlobalInput("Name (Optional)", name, !saving) { name = it }
                        GlobalInput("Description (Optional)", description, !saving) {
                            description = it
                        }

                        // Paid by
                        Text("Paid by", color = GpInk, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        if (eventId == 0L) {
                            Text(
                                "Select an event first to see its members.",
                                color = GpMuted,
                                fontSize = 12.sp
                            )
                        } else if (eventMembers.isEmpty()) {
                            Text(
                                "This event has no members yet.",
                                color = GpMuted,
                                fontSize = 12.sp
                            )
                        } else {
                            MemberDropdown(
                                members = eventMembers,
                                selectedId = payerId,
                                enabled = !saving
                            ) { payerId = it }
                        }

                        // Paid to / split with
                        if (kind == 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Split with everyone",
                                    Modifier.weight(1f),
                                    color = GpInk,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                                Switch(
                                    checked = splitWithAll,
                                    enabled = !saving && eventId != 0L,
                                    onCheckedChange = { splitWithAll = it; localError = null }
                                )
                            }
                            if (!splitWithAll && eventMembers.isNotEmpty()) {
                                Text(
                                    "Select participants",
                                    color = GpInk,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                                eventMembers.forEach { m ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = m.id in selectedIds,
                                            enabled = !saving,
                                            onCheckedChange = { checked ->
                                                selectedIds = ArrayList(
                                                    if (checked) (selectedIds + m.id).distinct()
                                                    else selectedIds.filterNot { it == m.id }
                                                )
                                            }
                                        )
                                        Text(m.name, color = GpInk, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            Text("Paid to", color = GpInk, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                            if (eventId == 0L) {
                                Text(
                                    "Select an event first.",
                                    color = GpMuted,
                                    fontSize = 12.sp
                                )
                            } else {
                                MemberDropdown(
                                    members = eventMembers.filter { it.id != payerId },
                                    selectedId = toId,
                                    enabled = !saving
                                ) { toId = it }
                            }
                        }

                        // Amount
                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = it; localError = null },
                            label = { Text("Amount in rupees") },
                            enabled = !saving,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        Text(
                            "For example: 900 or 900.50. No ₹ or commas.",
                            color = GpMuted,
                            fontSize = 12.sp
                        )
                    }
                }

                val message = localError ?: error
                if (message != null) {
                    Text(message, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
                Spacer(Modifier.height(8.dp))
            }

            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onClose,
                    enabled = !saving,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = GpInk
                    )
                ) { Text("Close") }

                Button(
                    onClick = {
                        val paise = ExpenseMath.parseAmount(amount)
                        val participants = if (splitWithAll) eventMemberIds else selectedIds.toSet()

                        when {
                            eventId == 0L -> localError = "Select an event."
                            payerId == 0L -> localError = "Select who paid."
                            paise == null -> localError = "Enter a valid positive amount."
                            kind == 0 && participants.isEmpty() ->
                                localError = "Select at least one participant."
                            kind == 1 && toId == 0L -> localError = "Select who received."
                            kind == 1 && toId == payerId ->
                                localError = "Payer and recipient must differ."
                            else -> {
                                localError = null
                                if (kind == 0) {
                                    onSaveExpense(
                                        eventId, payerId, participants, paise,
                                        name, description, date, splitWithAll
                                    )
                                } else {
                                    onSaveRepayment(
                                        eventId, payerId, toId, paise,
                                        name, description, date
                                    )
                                }
                            }
                        }
                    },
                    enabled = !saving && eventId != 0L,
                    modifier = Modifier.weight(2f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GpInk,
                        contentColor = Color.White
                    )
                ) { Text(if (saving) "Saving…" else "Add Payment") }
            }
        }
    }
}

@Composable
private fun GlobalInput(
    label: String,
    value: String,
    enabled: Boolean,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    )
}

@Composable
private fun MemberDropdown(
    members: List<MemberEntity>,
    selectedId: Long,
    enabled: Boolean,
    onSelect: (Long) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { open = true },
            enabled = enabled && members.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                members.find { it.id == selectedId }?.name ?: "Select member",
                modifier = Modifier.weight(1f),
                color = GpInk
            )
            Text("⌄")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            members.forEach { m ->
                DropdownMenuItem(
                    text = { Text(m.name) },
                    onClick = {
                        onSelect(m.id)
                        open = false
                    }
                )
            }
        }
    }
}
