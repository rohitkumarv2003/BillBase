package com.billbase

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MemberBackground = Color(0xFFF5F3F9)
private val MemberInk = Color(0xFF1D1A25)
private val MemberPurple = Color(0xFF5738BC)
private val MemberLavender = Color(0xFFEBE5FC)
private val MemberMint = Color(0xFFE1F3E9)
private val MemberMuted = Color(0xFF686179)
private val MemberDanger = Color(0xFFAF3654)
private val MemberGreen = Color(0xFF17653F)

@Composable
fun AddMemberScreen(
    state: MembersUiState,
    onClose: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val editing = state.editingMember
    var name by rememberSaveable(editing?.id) {
        mutableStateOf(editing?.name ?: "")
    }
    var contact by rememberSaveable(editing?.id) {
        mutableStateOf(editing?.contact ?: "")
    }

    BackHandler { if (!state.saving) onClose() }

    Surface(Modifier.fillMaxSize(), color = MemberBackground) {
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
                    .padding(top = 12.dp, bottom = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(enabled = !state.saving, onClick = onClose) {
                    Text("←", fontSize = 24.sp, color = MemberInk)
                }
                Text(
                    "Members",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MemberInk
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
                        "MEMBER INFORMATION",
                        color = MemberPurple,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (editing == null) "Add Member" else "Edit Member",
                        color = MemberInk,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        MemberInput(
                            label = "Name",
                            value = name,
                            placeholder = "Enter member name",
                            enabled = !state.saving,
                            onChange = { name = it }
                        )
                        MemberInput(
                            label = "Contact Number (Optional)",
                            value = contact,
                            placeholder = "Enter contact number",
                            enabled = !state.saving,
                            keyboardType = KeyboardType.Phone,
                            onChange = { contact = it }
                        )
                    }
                }

                state.error?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp
                    )
                }
                Spacer(Modifier.height(12.dp))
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
                        contentColor = MemberInk
                    )
                ) { Text("Close") }

                Button(
                    onClick = { onSave(name, contact) },
                    enabled = !state.saving,
                    modifier = Modifier.weight(2f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MemberInk,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        when {
                            state.saving -> "Saving…"
                            editing == null -> "Add Member"
                            else -> "Save Changes"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MemberInput(
    label: String,
    value: String,
    placeholder: String,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = MemberInk, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = true,
            placeholder = { Text(placeholder, fontSize = 14.sp, color = MemberMuted) },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MemberBackground,
                unfocusedContainerColor = MemberBackground,
                disabledContainerColor = MemberBackground,
                focusedBorderColor = MemberPurple,
                unfocusedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
fun MemberAddedScreen(
    wasEdit: Boolean = false,
    onDone: () -> Unit
) {
    BackHandler(onBack = onDone)
    Surface(Modifier.fillMaxSize(), color = MemberBackground) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(100.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(MemberLavender, RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(64.dp).background(MemberInk, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("✓", color = Color(0xFFE0FFA5), fontSize = 32.sp) }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                if (wasEdit) "Member updated" else "Member added",
                fontSize = 30.sp,
                color = MemberInk,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                if (wasEdit) "The updated member information is saved on this device."
                else "The member has been saved on this device.",
                color = MemberMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MemberInk,
                    contentColor = Color.White
                )
            ) { Text("Done") }
        }
    }
}

@Composable
fun HomeMembersSection(
    members: List<MemberEntity>,
    balances: Map<Long, Long>,
    loading: Boolean,
    error: String?,
    onAddMember: () -> Unit,
    onMemberClick: (Long) -> Unit,
    onSeeAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onAddMember,
                enabled = !loading && error == null,
                modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MemberInk,
                    contentColor = Color.White
                )
            ) { Text("+  Add Member") }

            if (members.size > 5) {
                TextButton(onClick = onSeeAll) {
                    Text("See all ›", color = MemberPurple, fontSize = 12.sp)
                }
            }
        }

        when {
            loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            error != null -> Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            members.isEmpty() -> Surface(color = Color.White, shape = RoundedCornerShape(26.dp)) {
                Text(
                    "No members yet. Tap Add Member to create one.",
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    color = MemberMuted,
                    lineHeight = 21.sp
                )
            }
            else -> Surface(color = Color.White, shape = RoundedCornerShape(26.dp)) {
                Column(Modifier.padding(12.dp)) {
                    members.take(5).forEachIndexed { index, member ->
                        if (index > 0) HorizontalDivider(color = MemberLavender)
                        MemberRow(
                            index = index,
                            member = member,
                            balance = balances[member.id] ?: 0L,
                            hasActivity = member.id in balances,
                            onClick = { onMemberClick(member.id) }
                        )
                    }
                }
            }
        }

        if (members.size > 5) {
            TextButton(
                onClick = onSeeAll,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "See all ${members.size} members ›",
                    color = MemberPurple
                )
            }
        }
    }
}

@Composable
private fun MemberRow(
    index: Int,
    member: MemberEntity,
    balance: Long,
    hasActivity: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .size(38.dp)
                .background(
                    if (index % 2 == 0) MemberLavender else MemberMint,
                    RoundedCornerShape(13.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                (index + 1).toString().padStart(2, '0'),
                color = MemberPurple,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }

        Column(Modifier.weight(1f)) {
            Text(
                member.name,
                color = MemberInk,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                previewContact(member.contact),
                color = MemberMuted,
                fontSize = 12.sp,
                maxLines = 1
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                ExpenseMath.formatAmount(if (balance < 0L) -balance else balance),
                color = MemberInk,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Text(
                when {
                    !hasActivity -> "No activity"
                    balance < 0L -> "Have to pay"
                    balance > 0L -> "Will receive"
                    else -> "Net zero"
                },
                color = when {
                    balance < 0L -> MemberDanger
                    balance > 0L -> MemberGreen
                    else -> MemberMuted
                },
                fontSize = 11.sp
            )
        }

        Text("›", color = MemberMuted, fontSize = 22.sp)
    }
}

private fun previewContact(contact: String): String {
    return when {
        contact.isBlank() -> "No Contact"
        contact.length <= 4 -> "•".repeat(contact.length)
        else -> "•".repeat(contact.length - 4) + contact.takeLast(4)
    }
}