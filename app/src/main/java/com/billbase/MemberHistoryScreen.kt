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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HistBg = Color(0xFFF5F3F9)
private val HistInk = Color(0xFF1D1A25)
private val HistPurple = Color(0xFF5738BC)
private val HistMuted = Color(0xFF686179)

@Composable
fun MemberHistoryScreen(
    member: MemberEntity?,
    state: MemberHistoryState,
    events: List<EventEntity>,
    members: List<MemberEntity>,
    onBack: () -> Unit,
    onOpenRow: (TransactionRow) -> Unit
) {
    BackHandler(onBack = onBack)

    fun memberName(id: Long): String =
        members.find { it.id == id }?.name ?: "Member #$id"
    fun eventName(id: Long): String =
        events.find { it.id == id }?.name ?: "Event #$id"

    val rows = remember(state.bills, state.payments, member?.id) {
        if (member == null) emptyList() else {
            val list = mutableListOf<TransactionRow>()
            state.bills
                .filter { rec ->
                    rec.bill.payerId == member.id ||
                            rec.shares.any { it.memberId == member.id }
                }
                .forEach { list += TransactionRow.Bill(it) }
            state.payments
                .filter { it.fromMemberId == member.id || it.toMemberId == member.id }
                .forEach { list += TransactionRow.Payment(it) }
            list.sortedWith(
                compareByDescending<TransactionRow> { it.date }
                    .thenByDescending { it.id }
                    .thenBy { it.kind }
            )
        }
    }

    Surface(Modifier.fillMaxSize(), color = HistBg) {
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
                        color = HistPurple,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        member?.name ?: "Member",
                        color = HistInk,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            when {
                member == null -> Text(
                    "Member not available.",
                    color = HistMuted,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
                state.loading -> LinearProgressIndicator(
                    Modifier.fillMaxWidth().padding(top = 24.dp)
                )
                state.error != null -> Text(
                    state.error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
                rows.isEmpty() -> Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text(
                        "No transactions for this member yet.",
                        Modifier.padding(24.dp),
                        color = HistMuted
                    )
                }
                else -> LazyColumn(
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
                                        color = HistInk,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        when (val typed = row) {
                                            is TransactionRow.Bill ->
                                                "Paid by ${memberName(typed.bill.bill.payerId)} " +
                                                        "· ${eventName(typed.bill.bill.eventId)}"
                                            is TransactionRow.Payment ->
                                                "${memberName(typed.payment.fromMemberId)} → " +
                                                        "${memberName(typed.payment.toMemberId)} " +
                                                        "· ${eventName(typed.payment.eventId)}"
                                        },
                                        color = HistMuted,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        eventDateLabel(row.date),
                                        color = HistPurple,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    ExpenseMath.formatAmount(row.amountPaise),
                                    color = if (row.kind == "payment") Color(0xFF17653F)
                                    else HistInk,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("›", color = HistMuted, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}