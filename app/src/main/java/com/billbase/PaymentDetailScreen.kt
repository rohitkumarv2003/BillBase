package com.billbase

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PdBg = Color(0xFFF5F3F9)
private val PdInk = Color(0xFF1D1A25)
private val PdPurple = Color(0xFF5738BC)
private val PdMuted = Color(0xFF686179)
private val PdDanger = Color(0xFFAF3654)
private val PdDangerBg = Color(0xFFFBEAF0)

@Composable
fun PaymentDetailScreen(
    row: TransactionRow,
    members: List<MemberEntity>,
    eventName: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    fun memberName(id: Long): String =
        members.find { it.id == id }?.name ?: "Member #$id"

    Surface(Modifier.fillMaxSize(), color = PdBg) {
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
                    "Payment Details",
                    color = PdInk,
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
                // Gradient header card
                Surface(
                    color = Color(0xFF231B34),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "PAYMENT RECORD",
                                Modifier.weight(1f),
                                color = Color(0xFFEBE5FC),
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = Color(0xFFE0FFA5),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    if (row.kind == "bill") "Expense" else "Repayment",
                                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    color = PdInk,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Text(
                            ExpenseMath.formatAmount(row.amountPaise),
                            color = Color.White,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            eventName,
                            color = Color(0xFFEBE5FC),
                            fontSize = 12.sp
                        )
                    }
                }

                // Detail card
                Surface(color = Color.White, shape = RoundedCornerShape(22.dp)) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (val typed = row) {
                            is TransactionRow.Bill -> {
                                DetailPair("Paid by", memberName(typed.bill.bill.payerId))
                                DetailPair("Split with",
                                    if (typed.bill.bill.splitWithAll) "All event members"
                                    else "${typed.bill.shares.size} selected members"
                                )
                                typed.bill.shares.sortedBy { it.memberId }.forEach { share ->
                                    DetailPair("  · ${memberName(share.memberId)}",
                                        ExpenseMath.formatAmount(share.amountPaise)
                                    )
                                }
                            }
                            is TransactionRow.Payment -> {
                                DetailPair("Paid by", memberName(typed.payment.fromMemberId))
                                DetailPair("Paid to", memberName(typed.payment.toMemberId))
                            }
                        }

                        HorizontalDivider(color = Color(0xFFE4DDF1))

                        DetailPair("Date", eventDateLabel(row.date))
                        if (row.name.isNotBlank()) DetailPair("Name", row.name)
                        if (row.description.isNotBlank()) {
                            DetailPair("Description", row.description)
                        }
                    }
                }
            }

            // Actions
            Column(
                Modifier.padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PdInk,
                        contentColor = Color.White
                    )
                ) { Text("Edit") }

                Button(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PdDangerBg,
                        contentColor = PdDanger
                    )
                ) { Text("Delete") }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this record?") },
            text = {
                Text(
                    "This will permanently remove the " +
                            "${if (row.kind == "bill") "expense" else "repayment"} " +
                            "from this event. Balances will update."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Delete", color = PdDanger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DetailPair(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(label, Modifier.weight(1f), color = PdMuted, fontSize = 13.sp)
        Text(
            value,
            color = PdInk,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1.5f)
        )
    }
}