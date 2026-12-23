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

private val ExpenseBackground = Color(0xFFF5F3F9)
private val ExpenseInk = Color(0xFF1D1A25)
private val ExpenseLavender = Color(0xFFEBE5FC)
private val ExpenseMuted = Color(0xFF686179)

@Composable
fun AddExpenseScreen(
    event: EventEntity,
    members: List<MemberEntity>,
    state: ExpensesUiState,
    onClose: () -> Unit,
    editingBill: BillEntity? = null,
    existingShares: List<BillShareEntity> = emptyList(),
    onSave: (BillEntity, Set<Long>) -> Unit
) {
    val editKey = editingBill?.id
    var name by rememberSaveable(event.id, editKey) {
        mutableStateOf(editingBill?.name ?: "")
    }
    var description by rememberSaveable(event.id, editKey) {
        mutableStateOf(editingBill?.description ?: "")
    }
    var amount by rememberSaveable(event.id, editKey) {
        mutableStateOf(
            editingBill?.let {
                java.math.BigDecimal.valueOf(it.amountPaise, 2).toPlainString()
            } ?: ""
        )
    }
    var payerId by rememberSaveable(event.id, editKey) {
        mutableStateOf(editingBill?.payerId ?: 0L)
    }
    var date by rememberSaveable(event.id, editKey) {
        mutableStateOf(editingBill?.date ?: LocalDate.now().toEpochDay())
    }
    var splitWithAll by rememberSaveable(event.id, editKey) {
        mutableStateOf(editingBill?.splitWithAll ?: true)
    }
    var selectedIds by rememberSaveable(event.id, editKey) {
        mutableStateOf(
            ArrayList(
                existingShares
                    .filter { editingBill != null && !editingBill.splitWithAll }
                    .map { it.memberId }
            )
        )
    }

    var localError by rememberSaveable(event.id) {
        mutableStateOf<String?>(null)
    }

    var payerMenuOpen by remember {
        mutableStateOf(false)
    }

    val context = LocalContext.current

    BackHandler {
        if (!state.saving) onClose()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ExpenseBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 22.dp)
        ) {
            Row(
                modifier = Modifier.padding(
                    top = 12.dp,
                    bottom = 16.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    enabled = !state.saving,
                    onClick = onClose
                ) {
                    Text("←", fontSize = 24.sp)
                }

                Text(
                    text = event.name,
                    color = ExpenseInk,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (editingBill == null) "Add Expense" else "Edit Expense",
                    color = ExpenseInk,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ExpenseInput(
                            label = "Name (Optional)",
                            value = name,
                            enabled = !state.saving,
                            onChange = { name = it }
                        )

                        ExpenseInput(
                            label = "Description (Optional)",
                            value = description,
                            enabled = !state.saving,
                            onChange = { description = it }
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Date",
                                modifier = Modifier.weight(1f),
                                color = ExpenseMuted
                            )

                            TextButton(
                                enabled = !state.saving,
                                onClick = {
                                    val current =
                                        LocalDate.ofEpochDay(date)

                                    DatePickerDialog(
                                        context,
                                        { _, year, month, day ->
                                            date = LocalDate.of(
                                                year,
                                                month + 1,
                                                day
                                            ).toEpochDay()
                                        },
                                        current.year,
                                        current.monthValue - 1,
                                        current.dayOfMonth
                                    ).show()
                                }
                            ) {
                                Text(eventDateLabel(date))
                            }
                        }

                        Text(
                            text = "Paid by",
                            color = ExpenseInk,
                            fontWeight = FontWeight.Medium
                        )

                        Box {
                            OutlinedButton(
                                onClick = { payerMenuOpen = true },
                                enabled = !state.saving,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = members.find {
                                        it.id == payerId
                                    }?.name ?: "Select member",
                                    modifier = Modifier.weight(1f),
                                    color = ExpenseInk
                                )

                                Text("⌄")
                            }

                            DropdownMenu(
                                expanded = payerMenuOpen,
                                onDismissRequest = {
                                    payerMenuOpen = false
                                }
                            ) {
                                members.forEach { member ->
                                    DropdownMenuItem(
                                        text = { Text(member.name) },
                                        onClick = {
                                            payerId = member.id
                                            payerMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        ExpenseInput(
                            label = "Amount in rupees",
                            value = amount,
                            enabled = !state.saving,
                            decimal = true,
                            onChange = {
                                amount = it
                                localError = null
                            }
                        )

                        Text(
                            text = "For example: 900 or 900.50. " +
                                    "Do not enter ₹ or commas.",
                            color = ExpenseMuted,
                            fontSize = 12.sp
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Split with everyone",
                                modifier = Modifier.weight(1f),
                                color = ExpenseInk,
                                fontWeight = FontWeight.Medium
                            )

                            Switch(
                                checked = splitWithAll,
                                enabled = !state.saving,
                                onCheckedChange = {
                                    splitWithAll = it
                                    localError = null
                                }
                            )
                        }

                        if (splitWithAll) {
                            Text(
                                text = "All ${members.size} event members " +
                                        "are included, including the payer.",
                                color = ExpenseMuted,
                                fontSize = 13.sp
                            )
                        } else {
                            Text(
                                text = "Select participants",
                                color = ExpenseInk,
                                fontWeight = FontWeight.Medium
                            )

                            members.forEach { member ->
                                Row(
                                    verticalAlignment =
                                        Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = member.id in selectedIds,
                                        enabled = !state.saving,
                                        onCheckedChange = { checked ->
                                            selectedIds = ArrayList(
                                                if (checked) {
                                                    (
                                                            selectedIds +
                                                                    member.id
                                                            ).distinct()
                                                } else {
                                                    selectedIds.filterNot {
                                                        it == member.id
                                                    }
                                                }
                                            )
                                            localError = null
                                        }
                                    )

                                    Text(
                                        text = member.name,
                                        color = ExpenseInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Text(
                                text = "Include the payer if they should " +
                                        "also have a share of this expense.",
                                color = ExpenseMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                val message = localError ?: state.saveError

                if (message != null) {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp
                    )
                }

                Spacer(Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onClose,
                    enabled = !state.saving,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = ExpenseInk
                    ),
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text("Close")
                }

                Button(
                    onClick = {
                        val paise = ExpenseMath.parseAmount(amount)

                        val participants = if (splitWithAll) {
                            members.map { it.id }.toSet()
                        } else {
                            selectedIds.toSet()
                        }

                        when {
                            payerId == 0L -> {
                                localError = "Select who paid."
                            }

                            paise == null -> {
                                localError = "Enter a positive amount " +
                                        "with no more than two decimal places."
                            }

                            participants.isEmpty() -> {
                                localError = "Select at least one participant."
                            }

                            else -> {
                                localError = null

                                onSave(
                                    BillEntity(
                                        id = editingBill?.id ?: 0L,
                                        eventId = event.id,
                                        payerId = payerId,
                                        amountPaise = paise,
                                        name = name,
                                        description = description,
                                        date = date,
                                        splitWithAll = splitWithAll
                                    ),
                                    participants
                                )
                            }
                        }
                    },
                    enabled = !state.saving && members.isNotEmpty(),
                    modifier = Modifier
                        .weight(2f)
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpenseInk,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        when {
                            state.saving -> "Saving…"
                            editingBill == null -> "Add Expense"
                            else -> "Save Changes"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpenseInput(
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
            keyboardType = if (decimal) {
                KeyboardType.Decimal
            } else {
                KeyboardType.Text
            }
        )
    )
}

@Composable
fun ExpenseSavedScreen(
    bill: BillEntity?,
    onDone: () -> Unit
) {
    BackHandler(onBack = onDone)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ExpenseBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(90.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(
                        ExpenseLavender,
                        RoundedCornerShape(26.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(ExpenseInk, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✓",
                        color = Color(0xFFE0FFA5),
                        fontSize = 32.sp
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = "Expense recorded",
                fontSize = 30.sp,
                color = ExpenseInk,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(12.dp))

            bill?.let {
                Text(
                    text = ExpenseMath.formatAmount(it.amountPaise),
                    fontSize = 38.sp,
                    color = ExpenseInk,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = eventDateLabel(it.date),
                    color = ExpenseMuted
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Saved to this event's spent history.",
                color = ExpenseMuted,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.weight(1f))

            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExpenseInk,
                    contentColor = Color.White
                )
            ) {
                Text("Done")
            }
        }
    }
}