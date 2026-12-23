package com.billbase

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MdBg = Color(0xFFF5F3F9)
private val MdInk = Color(0xFF1D1A25)
private val MdPurple = Color(0xFF5738BC)
private val MdLav = Color(0xFFEBE5FC)
private val MdMint = Color(0xFFE1F3E9)
private val MdMuted = Color(0xFF686179)
private val MdDanger = Color(0xFFAF3654)
private val MdDangerBg = Color(0xFFFBEAF0)

@Composable
fun MembersDirectoryScreen(
    members: List<MemberEntity>,
    balances: Map<Long, Long>,
    loading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onAddMember: () -> Unit,
    onMemberClick: (Long) -> Unit
) {
    BackHandler(onBack = onBack)
    Surface(Modifier.fillMaxSize(), color = MdBg) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 22.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) { Text("←", fontSize = 24.sp) }
                Column(Modifier.weight(1f)) {
                    Text(
                        "MEMBERS DIRECTORY",
                        color = MdPurple,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Members",
                        color = MdInk,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                when {
                    loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                    error != null -> item {
                        Text(error, color = MaterialTheme.colorScheme.error)
                    }
                    members.isEmpty() -> item {
                        Surface(color = Color.White, shape = RoundedCornerShape(26.dp)) {
                            Text(
                                "No members yet. Tap Add Member to create one.",
                                modifier = Modifier.padding(24.dp),
                                color = MdMuted
                            )
                        }
                    }
                    else -> items(members, key = { it.id }) { member ->
                        val balance = balances[member.id] ?: 0L
                        val hasActivity = member.id in balances
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onMemberClick(member.id) }
                        ) {
                            Row(
                                Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        member.name,
                                        color = MdInk,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        maskedContact(member.contact),
                                        color = MdMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        ExpenseMath.formatAmount(
                                            if (balance < 0L) -balance else balance
                                        ),
                                        color = MdInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        when {
                                            !hasActivity -> "No activity"
                                            balance < 0L -> "Have to pay"
                                            balance > 0L -> "Will receive"
                                            else -> "Net zero"
                                        },
                                        color = when {
                                            balance < 0L -> MdDanger
                                            balance > 0L -> Color(0xFF17653F)
                                            else -> MdMuted
                                        },
                                        fontSize = 11.sp
                                    )
                                }
                                Text("›", color = MdMuted, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onAddMember,
                enabled = !loading && error == null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MdInk,
                    contentColor = Color.White
                )
            ) { Text("+  Add Member") }
        }
    }
}

@Composable
fun MemberOverviewScreen(
    member: MemberEntity?,
    balance: Long,
    hasActivity: Boolean,
    events: List<EventEntity>,
    bills: List<BillWithShares>,
    payments: List<PaymentEntity>,
    memberships: List<EventMemberEntity>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenEvent: (Long) -> Unit
) {
    var confirmArchive by remember { mutableStateOf(false) }
    BackHandler(onBack = onBack)

    if (member == null) {
        Surface(Modifier.fillMaxSize(), color = MdBg) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().padding(22.dp)
            ) {
                Row(Modifier.fillMaxWidth()) {
                    TextButton(onClick = onBack) { Text("←", fontSize = 24.sp) }
                }
                Text(
                    "This member is no longer available.",
                    color = MdMuted,
                    modifier = Modifier.padding(top = 24.dp)
                )
            }
        }
        return
    }

    val memberEvents = events.filter { event ->
        memberships.any { it.eventId == event.id && it.memberId == member.id }
    }
    val memberActivityCount =
        bills.count { bill ->
            bill.bill.payerId == member.id ||
                    bill.shares.any { it.memberId == member.id }
        } + payments.count {
            it.fromMemberId == member.id || it.toMemberId == member.id
        }

    Surface(Modifier.fillMaxSize(), color = MdBg) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 22.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) { Text("←", fontSize = 24.sp) }
                Text(
                    "Member Overview",
                    color = MdInk,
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
                // Gradient balance card
                Surface(
                    color = Color(0xFF231B34),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "MEMBER BALANCE",
                                Modifier.weight(1f),
                                color = MdLav,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = Color(0xFFE0FFA5),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    when {
                                        !hasActivity -> "No activity"
                                        balance < 0L -> "Have to pay"
                                        balance > 0L -> "Will receive"
                                        else -> "Net zero"
                                    },
                                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    color = MdInk,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Text(
                            ExpenseMath.formatAmount(if (balance < 0L) -balance else balance),
                            color = Color.White,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            member.name +
                                    if (member.contact.isNotBlank()) " · " + member.contact else "",
                            color = MdLav,
                            fontSize = 13.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onEdit,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = MdInk
                        )
                    ) { Text("Edit") }

                    Button(
                        onClick = onOpenHistory,
                        enabled = false,
                        modifier = Modifier.weight(1.4f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MdInk,
                            contentColor = Color.White
                        )
                    ) { Text("View Transaction History") }
                }

                if (memberEvents.isNotEmpty()) {
                    Text(
                        "Events (${memberEvents.size})",
                        color = MdInk,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    memberEvents.forEach { event ->
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenEvent(event.id) }
                        ) {
                            Row(
                                Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(event.name, color = MdInk, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${eventDateLabel(event.startDate)} – " +
                                                eventDateLabel(event.endDate),
                                        color = MdMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                Text("›", color = MdMuted, fontSize = 22.sp)
                            }
                        }
                    }
                }

                Text(
                    "Activity: $memberActivityCount transaction(s) across events.",
                    color = MdMuted,
                    fontSize = 12.sp
                )

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = { confirmArchive = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MdDangerBg,
                        contentColor = MdDanger
                    )
                ) { Text("Archive Member") }

                Text(
                    "Archived members are hidden from active lists but kept in " +
                            "historical bills and payments so balances stay accurate.",
                    color = MdMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }

    if (confirmArchive) {
        AlertDialog(
            onDismissRequest = { confirmArchive = false },
            title = { Text("Archive this member?") },
            text = {
                Text(
                    "${member.name} will disappear from active member lists. " +
                            "Existing bills and payments will still reference them."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmArchive = false
                    onArchive()
                }) { Text("Archive", color = MdDanger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmArchive = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun MemberTransactionHistoryScreen(
    member: MemberEntity?,
    events: List<EventEntity>,
    bills: List<BillWithShares>,
    payments: List<PaymentEntity>,
    members: List<MemberEntity>,
    onBack: () -> Unit,
    onOpenRow: (TransactionRow) -> Unit
) {
    BackHandler(onBack = onBack)
    val rows = remember(bills, payments, member?.id) {
        if (member == null) emptyList() else {
            val list = mutableListOf<TransactionRow>()
            bills.filter { bill ->
                bill.bill.payerId == member.id ||
                        bill.shares.any { it.memberId == member.id }
            }.forEach { list += TransactionRow.Bill(it) }
            payments.filter {
                it.fromMemberId == member.id || it.toMemberId == member.id
            }.forEach { list += TransactionRow.Payment(it) }
            list.sortedWith(
                compareByDescending<TransactionRow> { it.date }
                    .thenByDescending { it.id }
                    .thenBy { it.kind }
            )
        }
    }

    fun name(id: Long): String =
        members.find { it.id == id }?.name ?: "Member #$id"
    fun eventName(id: Long): String =
        events.find { it.id == id }?.name ?: "Event #$id"

    Surface(Modifier.fillMaxSize(), color = MdBg) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 22.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) { Text("←", fontSize = 24.sp) }
                Column(Modifier.weight(1f)) {
                    Text(
                        "TRANSACTION HISTORY",
                        color = MdPurple,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        member?.name ?: "Member",
                        color = MdInk,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (member == null) {
                Text(
                    "Member not available.",
                    color = MdMuted,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else if (rows.isEmpty()) {
                Surface(color = Color.White, shape = RoundedCornerShape(24.dp)) {
                    Text(
                        "No transactions for this member yet.",
                        modifier = Modifier.padding(24.dp),
                        color = MdMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(rows, key = { "${it.kind}-${it.id}" }) { row ->
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenRow(row) }
                        ) {
                            Row(
                                Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        row.name,
                                        color = MdInk,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        when (val typed = row) {
                                            is TransactionRow.Bill ->
                                                "Paid by ${name(typed.bill.bill.payerId)} " +
                                                        "· ${eventName(typed.bill.bill.eventId)}"
                                            is TransactionRow.Payment ->
                                                "${name(typed.payment.fromMemberId)} → " +
                                                        "${name(typed.payment.toMemberId)} " +
                                                        "· ${eventName(typed.payment.eventId)}"
                                        },
                                        color = MdMuted,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        eventDateLabel(row.date),
                                        color = MdPurple,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    ExpenseMath.formatAmount(row.amountPaise),
                                    color = if (row.kind == "payment") Color(0xFF17653F) else MdInk,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("›", color = MdMuted, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun maskedContact(contact: String): String {
    return when {
        contact.isBlank() -> "No Contact"
        contact.length <= 4 -> "•".repeat(contact.length)
        else -> "•".repeat(contact.length - 4) + contact.takeLast(4)
    }
}