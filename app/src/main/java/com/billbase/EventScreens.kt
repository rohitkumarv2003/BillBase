package com.billbase

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val EventBackground = Color(0xFFF5F3F9)
private val EventInk = Color(0xFF1D1A25)
private val EventPurple = Color(0xFF5738BC)
private val EventLavender = Color(0xFFEBE5FC)
private val EventMuted = Color(0xFF686179)

fun eventDateLabel(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay)
        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

@Composable
fun AddEventScreen(
    state: EventsUiState,
    members: List<MemberEntity>,
    membersLoading: Boolean,
    membersError: String?,
    onClose: () -> Unit,
    onSave: (String, String, Long, Long, Set<Long>) -> Unit
) {
    val editing = state.editingEvent
    val editKey = editing?.id
    var name by rememberSaveable(editKey) { mutableStateOf(editing?.name ?: "") }
    var description by rememberSaveable(editKey) { mutableStateOf(editing?.description ?: "") }
    var startDate by rememberSaveable(editKey) {
        mutableStateOf(editing?.startDate ?: LocalDate.now().toEpochDay())
    }
    var endDate by rememberSaveable(editKey) {
        mutableStateOf(editing?.endDate ?: LocalDate.now().toEpochDay())
    }
    var selectedIds by rememberSaveable(editKey) {
        mutableStateOf(
            ArrayList(
                if (editing != null) {
                    state.memberships
                        .filter { it.eventId == editing.id && it.active }
                        .map { it.memberId }
                } else emptyList()
            )
        )
    }

    BackHandler { if (!state.saving) onClose() }

    Surface(Modifier.fillMaxSize(), color = EventBackground) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 22.dp)
        ) {
            Row(
                Modifier.padding(top = 12.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onClose, enabled = !state.saving) {
                    Text("←", color = EventInk, fontSize = 24.sp)
                }
                Text(
                    "Events",
                    color = EventInk,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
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
                        "EVENT SETUP",
                        color = EventPurple,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (editing == null) "Add Event" else "Edit Event",
                        color = EventInk,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        EventTextField(
                            label = "Event name",
                            value = name,
                            enabled = !state.saving,
                            onChange = { name = it }
                        )
                        EventTextField(
                            label = "Description (Optional)",
                            value = description,
                            enabled = !state.saving,
                            multiline = true,
                            onChange = { description = it }
                        )
                        EventDatePickerRow(
                            label = "Start date",
                            epochDay = startDate,
                            enabled = !state.saving,
                            onChange = { selected ->
                                startDate = selected
                                if (endDate < selected) endDate = selected
                            }
                        )
                        EventDatePickerRow(
                            label = "End date",
                            epochDay = endDate,
                            enabled = !state.saving,
                            onChange = { endDate = it }
                        )

                        HorizontalDivider(color = EventLavender)

                        Text(
                            "Members (${selectedIds.size} selected)",
                            color = EventInk,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )

                        when {
                            membersLoading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                            membersError != null -> Text(
                                membersError,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 13.sp
                            )
                            members.isEmpty() -> Text(
                                "No members yet. Create members on Home first.",
                                color = EventMuted,
                                fontSize = 13.sp
                            )
                            else -> members.forEach { member ->
                                Surface(
                                    color = if (member.id in selectedIds) EventLavender
                                    else EventBackground,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = member.id in selectedIds,
                                            enabled = !state.saving,
                                            onCheckedChange = { checked ->
                                                selectedIds = ArrayList(
                                                    if (checked) {
                                                        (selectedIds + member.id).distinct()
                                                    } else {
                                                        selectedIds.filterNot { it == member.id }
                                                    }
                                                )
                                            }
                                        )
                                        Text(
                                            member.name,
                                            color = EventInk,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                state.error?.let { message ->
                    Text(message, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
                Spacer(Modifier.height(12.dp))
            }

            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onClose,
                    enabled = !state.saving,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = EventInk
                    )
                ) { Text("Close") }

                Button(
                    onClick = {
                        onSave(
                            name, description, startDate, endDate,
                            selectedIds.toSet()
                        )
                    },
                    enabled = !state.saving && !membersLoading && membersError == null,
                    modifier = Modifier.weight(2f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EventInk,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        when {
                            state.saving -> "Saving…"
                            editing == null -> "Add Event"
                            else -> "Save Changes"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun EventTextField(
    label: String,
    value: String,
    enabled: Boolean,
    multiline: Boolean = false,
    onChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = EventInk, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            enabled = enabled,
            singleLine = !multiline,
            minLines = if (multiline) 2 else 1,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(label, color = EventMuted, fontSize = 14.sp) },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = EventBackground,
                unfocusedContainerColor = EventBackground,
                disabledContainerColor = EventBackground,
                focusedBorderColor = EventPurple,
                unfocusedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun EventDatePickerRow(
    label: String,
    epochDay: Long,
    enabled: Boolean,
    onChange: (Long) -> Unit
) {
    val context = LocalContext.current
    val date = LocalDate.ofEpochDay(epochDay)

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), color = EventMuted, fontSize = 13.sp)
        TextButton(
            enabled = enabled,
            onClick = {
                DatePickerDialog(
                    context,
                    { _, y, m, d ->
                        onChange(LocalDate.of(y, m + 1, d).toEpochDay())
                    },
                    date.year, date.monthValue - 1, date.dayOfMonth
                ).show()
            }
        ) { Text(eventDateLabel(epochDay), color = EventPurple) }
    }
}

@Composable
fun EventAddedScreen(
    wasEdit: Boolean = false,
    onDone: () -> Unit
) {
    BackHandler(onBack = onDone)
    Surface(Modifier.fillMaxSize(), color = EventBackground) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(100.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFFF4E5FF), EventLavender, Color(0xFFDDF2E8))
                        ),
                        shape = RoundedCornerShape(26.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(64.dp).background(EventInk, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("✓", color = Color(0xFFE0FFA5), fontSize = 32.sp) }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                if (wasEdit) "Event updated" else "Event added",
                color = EventInk,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                if (wasEdit) "Your changes have been saved on this device."
                else "Your event has been saved on this device.",
                color = EventMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EventInk,
                    contentColor = Color.White
                )
            ) { Text("Done") }
        }
    }
}