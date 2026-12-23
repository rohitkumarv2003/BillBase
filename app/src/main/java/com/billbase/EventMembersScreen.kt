package com.billbase

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val EmBg = Color(0xFFF5F3F9)
private val EmInk = Color(0xFF1D1A25)
private val EmPurple = Color(0xFF5738BC)
private val EmMuted = Color(0xFF686179)
private val EmDanger = Color(0xFFAF3654)
private val EmDangerBg = Color(0xFFFBEAF0)

@Composable
fun EventMembersDirectoryScreen(
    event: EventEntity?,
    eventMembers: List<MemberEntity>,
    balances: Map<Long, Long>,
    onBack: () -> Unit,
    onAddMember: () -> Unit,
    onRemoveMember: (Long) -> Unit
) {
    var confirmRemoveId by remember { mutableStateOf<Long?>(null) }
    BackHandler(onBack = onBack)

    Surface(Modifier.fillMaxSize(), color = EmBg) {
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
                        "EVENT MEMBERS",
                        color = EmPurple,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        event?.name ?: "Event",
                        color = EmInk,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (eventMembers.isEmpty()) {
                Surface(color = Color.White, shape = RoundedCornerShape(24.dp)) {
                    Text(
                        "No members in this event yet. Tap Add Member to add one.",
                        Modifier.padding(24.dp),
                        color = EmMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(eventMembers, key = { it.id }) { member ->
                        val balance = balances[member.id] ?: 0L
                        Surface(color = Color.White, shape = RoundedCornerShape(22.dp)) {
                            Row(
                                Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(member.name, color = EmInk, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        maskedContactLocal(member.contact),
                                        color = EmMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        ExpenseMath.formatAmount(if (balance < 0L) -balance else balance),
                                        color = EmInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        when {
                                            balance < 0L -> "Have to pay"
                                            balance > 0L -> "Will receive"
                                            else -> "Settled"
                                        },
                                        color = when {
                                            balance < 0L -> EmDanger
                                            balance > 0L -> Color(0xFF17653F)
                                            else -> EmMuted
                                        },
                                        fontSize = 11.sp
                                    )
                                }
                                TextButton(onClick = { confirmRemoveId = member.id }) {
                                    Text("Remove", color = EmDanger, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onAddMember,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmInk,
                    contentColor = Color.White
                )
            ) { Text("+  Add Member to Event") }
        }
    }

    confirmRemoveId?.let { id ->
        AlertDialog(
            onDismissRequest = { confirmRemoveId = null },
            title = { Text("Remove member from event?") },
            text = {
                Text(
                    "The member will stop appearing as an active member of this " +
                            "event. Existing bills and payments remain intact."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmRemoveId = null
                    onRemoveMember(id)
                }) { Text("Remove", color = EmDanger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoveId = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AddMemberToEventScreen(
    event: EventEntity?,
    existingMembers: List<MemberEntity>,
    allGlobalMembers: List<MemberEntity>,
    saving: Boolean,
    onClose: () -> Unit,
    onAddExisting: (Long) -> Unit,
    onSaveNew: (String, String) -> Unit
) {
    var mode by rememberSaveable(event?.id) { mutableStateOf(0) } // 0=existing, 1=new
    var name by rememberSaveable(event?.id) { mutableStateOf("") }
    var contact by rememberSaveable(event?.id) { mutableStateOf("") }

    BackHandler { if (!saving) onClose() }

    val alreadyInIds = existingMembers.map { it.id }.toSet()
    val addable = allGlobalMembers.filter { it.id !in alreadyInIds && !it.archived }

    Surface(Modifier.fillMaxSize(), color = EmBg) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 22.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(enabled = !saving, onClick = onClose) {
                    Text("←", fontSize = 24.sp)
                }
                Text(
                    "Add Member to Event",
                    color = EmInk,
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
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(EmPurple.copy(alpha = 0.08f), RoundedCornerShape(100.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Existing Member", "New Member").forEachIndexed { idx, label ->
                        val sel = mode == idx
                        Box(
                            Modifier
                                .weight(1f)
                                .background(
                                    if (sel) EmInk else Color.Transparent,
                                    RoundedCornerShape(100.dp)
                                )
                                .clickable(enabled = !saving) { mode = idx }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (sel) Color.White else EmInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (mode == 0) {
                    if (addable.isEmpty()) {
                        Surface(color = Color.White, shape = RoundedCornerShape(24.dp)) {
                            Text(
                                "No existing members available to add. " +
                                        "Create a new member instead.",
                                Modifier.padding(24.dp),
                                color = EmMuted
                            )
                        }
                    } else {
                        Surface(color = Color.White, shape = RoundedCornerShape(24.dp)) {
                            Column(Modifier.padding(8.dp)) {
                                addable.forEach { m ->
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !saving) {
                                                onAddExisting(m.id)
                                            }
                                            .padding(vertical = 12.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(m.name, color = EmInk, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                maskedContactLocal(m.contact),
                                                color = EmMuted,
                                                fontSize = 12.sp
                                            )
                                        }
                                        Text("Add →", color = EmPurple, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(color = Color.White, shape = RoundedCornerShape(26.dp)) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Name") },
                                enabled = !saving,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = EmBg,
                                    unfocusedContainerColor = EmBg,
                                    disabledContainerColor = EmBg,
                                    focusedBorderColor = EmPurple,
                                    unfocusedBorderColor = Color.Transparent
                                )
                            )
                            OutlinedTextField(
                                value = contact,
                                onValueChange = { contact = it },
                                label = { Text("Contact Number (Optional)") },
                                enabled = !saving,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = EmBg,
                                    unfocusedContainerColor = EmBg,
                                    disabledContainerColor = EmBg,
                                    focusedBorderColor = EmPurple,
                                    unfocusedBorderColor = Color.Transparent
                                )
                            )
                        }
                    }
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
                    enabled = !saving,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = EmInk
                    )
                ) { Text("Close") }

                if (mode == 1) {
                    Button(
                        onClick = { onSaveNew(name, contact) },
                        enabled = !saving && name.isNotBlank(),
                        modifier = Modifier.weight(2f).heightIn(min = 52.dp),
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmInk,
                            contentColor = Color.White
                        )
                    ) {
                        Text(if (saving) "Saving…" else "Add Member")
                    }
                } else {
                    Button(
                        onClick = onClose,
                        enabled = !saving,
                        modifier = Modifier.weight(2f).heightIn(min = 52.dp),
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmInk,
                            contentColor = Color.White
                        )
                    ) { Text("Done") }
                }
            }
        }
    }
}

private fun maskedContactLocal(contact: String): String {
    return when {
        contact.isBlank() -> "No Contact"
        contact.length <= 4 -> "•".repeat(contact.length)
        else -> "•".repeat(contact.length - 4) + contact.takeLast(4)
    }
}