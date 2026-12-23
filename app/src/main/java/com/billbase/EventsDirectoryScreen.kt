package com.billbase

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val EdBg = Color(0xFFF5F3F9)
private val EdInk = Color(0xFF1D1A25)
private val EdPurple = Color(0xFF5738BC)
private val EdMuted = Color(0xFF686179)

@Composable
fun EventsDirectoryScreen(
    events: List<EventEntity>,
    memberships: List<EventMemberEntity>,
    members: List<MemberEntity>,
    eventSpends: Map<Long, Long>,
    loading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onOpenEvent: (Long) -> Unit,
    onAddEvent: () -> Unit
) {
    BackHandler(onBack = onBack)

    Surface(Modifier.fillMaxSize(), color = EdBg) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 22.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) { Text("←", fontSize = 24.sp) }
                Column(Modifier.weight(1f)) {
                    Text(
                        "EVENT DIRECTORY",
                        color = EdPurple,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Events",
                        color = EdInk,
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
                    events.isEmpty() -> item {
                        Surface(color = Color.White, shape = RoundedCornerShape(26.dp)) {
                            Text(
                                "No events yet. Tap Add Event to create one.",
                                Modifier.padding(24.dp),
                                color = EdMuted
                            )
                        }
                    }
                    else -> items(events, key = { it.id }) { event ->
                        val ids = memberships
                            .filter { it.eventId == event.id && it.active }
                            .map { it.memberId }.toSet()
                        val names = members.filter { it.id in ids }.map { it.name }
                        val preview = when {
                            names.isEmpty() -> "No members"
                            names.size <= 3 -> names.joinToString(", ")
                            else -> names.take(3).joinToString(", ") +
                                    " +${names.size - 3} more"
                        }
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenEvent(event.id) }
                        ) {
                            Row(
                                Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        event.name,
                                        color = EdInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(preview, color = EdMuted, fontSize = 12.sp)
                                    Text(
                                        "${eventDateLabel(event.startDate)} – " +
                                                eventDateLabel(event.endDate),
                                        color = EdPurple,
                                        fontSize = 11.sp
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        ExpenseMath.formatAmount(
                                            eventSpends[event.id] ?: 0L
                                        ),
                                        color = EdInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("Total Spend", color = EdMuted, fontSize = 10.sp)
                                }
                                Text("›", color = EdMuted, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onAddEvent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EdInk,
                    contentColor = Color.White
                )
            ) { Text("+  Add Event") }
        }
    }
}