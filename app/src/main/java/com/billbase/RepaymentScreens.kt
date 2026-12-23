package com.billbase

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

private val RepayBg = Color(0xFFF5F3F9)
private val RepayInk = Color(0xFF1D1A25)
private val RepayLav = Color(0xFFEBE5FC)
private val RepayMuted = Color(0xFF686179)

@Composable
fun AddRepaymentScreen(
    event: EventEntity,
    members: List<MemberEntity>,
    state: RepaymentsUiState,
    onClose: () -> Unit,
    editingPayment: PaymentEntity? = null,
    onSave: (
        eventId: Long,
        fromId: Long,
        toId: Long,
        amountPaise: Long,
        name: String,
        description: String,
        date: Long
    ) -> Unit
) {
    var fromId by rememberSaveable(event.id, editingPayment?.id) {
        mutableStateOf(editingPayment?.fromMemberId ?: 0L)
    }
    var toId by rememberSaveable(event.id, editingPayment?.id) {
        mutableStateOf(editingPayment?.toMemberId ?: 0L)
    }
    var amount by rememberSaveable(event.id, editingPayment?.id) {
        mutableStateOf(
            editingPayment?.let {
                java.math.BigDecimal.valueOf(it.amountPaise, 2)
                    .toPlainString()
            } ?: ""
        )
    }
    var name by rememberSaveable(event.id, editingPayment?.id) {
        mutableStateOf(editingPayment?.name ?: "")
    }
    var description by rememberSaveable(event.id, editingPayment?.id) {
        mutableStateOf(editingPayment?.description ?: "")
    }
    var date by rememberSaveable(event.id, editingPayment?.id) {
        mutableStateOf(editingPayment?.date ?: LocalDate.now().toEpochDay())
    }
    var localError by rememberSaveable(event.id) { mutableStateOf<String?>(null) }

    val context = LocalContext.current

    BackHandler { if (!state.saving) onClose() }

    Surface(Modifier.fillMaxSize(), color = RepayBg) {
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
                TextButton(enabled = !state.saving, onClick = onClose) {
                    Text("←", fontSize = 24.sp)
                }
                Text(
                    event.name,
                    color = RepayInk,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column {
                    Text(
                        "REPAYMENT",
                        color = Color(0xFF5738BC),
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (editingPayment == null) "Add Repayment" else "Edit Repayment",
                        color = RepayInk,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(color = Color.White, shape = RoundedCornerShape(26.dp)) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        RepayInput("Name (Optional)", name, !state.saving) { name = it }
                        RepayInput("Description (Optional)", description, !state.saving) {
                            description = it
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Date", Modifier.weight(1f), color = RepayMuted)
                            TextButton(
                                enabled = !state.saving,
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
                            ) { Text(eventDateLabel(date)) }
                        }

                        Text("Paid by", color = RepayInk, fontWeight = FontWeight.Medium)
                        MemberPicker(members, fromId, !state.saving) { fromId = it }

                        Text("Paid to", color = RepayInk, fontWeight = FontWeight.Medium)
                        MemberPicker(members, toId, !state.saving) { toId = it }

                        RepayInput(
                            "Amount in rupees",
                            amount,
                            !state.saving,
                            decimal = true
                        ) {
                            amount = it
                            localError = null
                        }
                        Text(
                            "For example: 300 or 300.50. No ₹ or commas.",
                            color = RepayMuted,
                            fontSize = 12.sp
                        )
                    }
                }

                val msg = localError ?: state.saveError
                if (msg != null) {
                    Text(msg, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
                Spacer(Modifier.height(8.dp))
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onClose,
                    enabled = !state.saving,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = RepayInk
                    )
                ) { Text("Close") }

                Button(
                    onClick = {
                        val paise = ExpenseMath.parseAmount(amount)
                        when {
                            fromId == 0L || toId == 0L ->
                                localError = "Select both members."
                            fromId == toId ->
                                localError = "Payer and recipient must differ."
                            paise == null ->
                                localError = "Enter a valid positive amount."
                            else -> {
                                localError = null
                                onSave(
                                    event.id,
                                    fromId,
                                    toId,
                                    paise,
                                    name,
                                    description,
                                    date
                                )
                            }
                        }
                    },
                    enabled = !state.saving && members.size >= 2,
                    modifier = Modifier.weight(2f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RepayInk,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        when {
                            state.saving -> "Saving…"
                            editingPayment == null -> "Add Repayment"
                            else -> "Save Changes"
                        }
                    )                }
            }
        }
    }
}

@Composable
private fun RepayInput(
    label: String,
    value: String,
    enabled: Boolean,
    decimal: Boolean = false,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Text
        )
    )
}

@Composable
private fun MemberPicker(
    members: List<MemberEntity>,
    selectedId: Long,
    enabled: Boolean,
    onSelect: (Long) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { open = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = members.find { it.id == selectedId }?.name ?: "Select member",
                modifier = Modifier.weight(1f),
                color = RepayInk
            )
            Text("⌄")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            members.forEach { member ->
                DropdownMenuItem(
                    text = { Text(member.name) },
                    onClick = {
                        onSelect(member.id)
                        open = false
                    }
                )
            }
        }
    }
}

@Composable
fun RepaymentSavedScreen(
    payment: PaymentEntity?,
    members: List<MemberEntity>,
    onDone: () -> Unit
) {
    BackHandler(onBack = onDone)

    fun name(id: Long) =
        members.find { it.id == id }?.name ?: "Member #$id"

    Surface(Modifier.fillMaxSize(), color = RepayBg) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(90.dp))

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(RepayLav, RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(64.dp).background(RepayInk, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("✓", color = Color(0xFFE0FFA5), fontSize = 32.sp) }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                "Repayment recorded",
                fontSize = 30.sp,
                color = RepayInk,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))

            if (payment != null) {
                Text(
                    ExpenseMath.formatAmount(payment.amountPaise),
                    fontSize = 38.sp,
                    color = RepayInk,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetailRow("Paid by", name(payment.fromMemberId))
                        DetailRow("Paid to", name(payment.toMemberId))
                        DetailRow("Date", eventDateLabel(payment.date))
                        if (payment.name.isNotBlank()) {
                            DetailRow("Name", payment.name)
                        }
                        if (payment.description.isNotBlank()) {
                            DetailRow("Description", payment.description)
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RepayInk,
                    contentColor = Color.White
                )
            ) { Text("Done") }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, Modifier.weight(1f), color = RepayMuted, fontSize = 13.sp)
        Text(value, color = RepayInk, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}