package com.billbase

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HomeBg = Color(0xFFF5F3F9)
private val HomeInk = Color(0xFF1D1A25)
private val HomePurple = Color(0xFF5738BC)
private val HomeLav = Color(0xFFEBE5FC)
private val HomeMuted = Color(0xFF686179)

@Composable
fun HomeScreen(
    membersState: MembersUiState,
    eventsState: EventsUiState,
    ledgerState: HomeLedgerState,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onAddMember: () -> Unit,
    onAddEvent: () -> Unit,
    onOpenEvent: (Long) -> Unit,
    onOpenMember: (Long) -> Unit,
    onSeeAllMembers: () -> Unit,
    onSeeAllEvents: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAddPayment: () -> Unit
) {
    val loading = membersState.loading || eventsState.loading || ledgerState.loading
    val error = membersState.error ?: eventsState.error ?: ledgerState.error

    Surface(Modifier.fillMaxSize(), color = HomeBg) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 22.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("BillBase", color = HomeInk, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("Shared bills. Simple balances.", color = HomeMuted, fontSize = 13.sp)
                }
                TextButton(onClick = onOpenSettings) {
                    Text("⚙", fontSize = 22.sp, color = HomeInk)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                item {
                    HomeTotalsCard(
                        amount = when {
                            error != null -> "Unavailable"
                            loading -> "Loading…"
                            else -> ExpenseMath.formatAmount(ledgerState.totalUnsettled)
                        },
                        memberCount = membersState.members.size,
                        eventCount = eventsState.events.size
                    )
                }

                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(100.dp))
                            .background(HomeLav)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Members", "Events").forEachIndexed { index, label ->
                            val sel = selectedTab == index
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(if (sel) HomeInk else Color.Transparent)
                                    .clickable { onTabSelected(index) }
                                    .padding(vertical = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    color = if (sel) Color.White else HomeInk,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (selectedTab == 0) "Members" else "Events",
                            modifier = Modifier.weight(1f),
                            color = HomeInk,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(shape = RoundedCornerShape(50.dp), color = HomeLav) {
                            Text(
                                "${if (selectedTab == 0) membersState.members.size else eventsState.events.size} total",
                                Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                color = HomePurple,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (selectedTab == 0) {
                    item {
                        HomeMembersSection(
                            members = membersState.members,
                            balances = ledgerState.balances,
                            loading = membersState.loading,
                            error = membersState.error,
                            onAddMember = onAddMember,
                            onMemberClick = onOpenMember,
                            onSeeAll = onSeeAllMembers
                        )
                    }
                } else {
                    item {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onAddEvent,
                                enabled = !loading && error == null,
                                modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HomeInk,
                                    contentColor = Color.White
                                )
                            ) { Text("+  Add Event") }
                            if (eventsState.events.isNotEmpty()) {
                                TextButton(onClick = onSeeAllEvents) {
                                    Text("See all ›", color = HomePurple, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    when {
                        error != null -> item {
                            Text(error, color = MaterialTheme.colorScheme.error)
                        }
                        loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                        eventsState.events.isEmpty() -> item {
                            Surface(color = Color.White, shape = RoundedCornerShape(24.dp)) {
                                Text(
                                    "No events yet. Tap Add Event to create one.",
                                    Modifier.padding(24.dp),
                                    color = HomeMuted
                                )
                            }
                        }
                        else -> items(eventsState.events, key = { it.id }) { event ->
                            val ids = eventsState.memberships
                                .filter { it.eventId == event.id && it.active }
                                .map { it.memberId }.toSet()
                            val names = membersState.members
                                .filter { it.id in ids }
                                .map { it.name }
                            val preview = when {
                                names.isEmpty() -> "No members"
                                names.size <= 3 -> names.joinToString(", ")
                                else -> names.take(3).joinToString(", ") +
                                        " +${names.size - 3} more"
                            }
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { onOpenEvent(event.id) }
                            ) {
                                Column(
                                    Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            event.name,
                                            modifier = Modifier.weight(1f),
                                            color = HomeInk,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text("›", color = HomePurple, fontSize = 24.sp)
                                    }
                                    Text(preview, color = HomeMuted, fontSize = 12.sp)
                                    Text(
                                        "${eventDateLabel(event.startDate)} – " +
                                                eventDateLabel(event.endDate),
                                        color = HomePurple,
                                        fontSize = 12.sp
                                    )
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Total spend", color = HomeMuted, fontSize = 13.sp)
                                        Text(
                                            ExpenseMath.formatAmount(
                                                ledgerState.eventSpends[event.id] ?: 0L
                                            ),
                                            color = HomeInk,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(
                Modifier.padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenAddPayment,
                    enabled = eventsState.events.isNotEmpty() &&
                            membersState.members.isNotEmpty() &&
                            !loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HomeInk,
                        contentColor = Color.White
                    )
                ) { Text("+  Add Payment") }
            }
        }
    }
}

@Composable
private fun HomeTotalsCard(amount: String, memberCount: Int, eventCount: Int) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFF231B34), Color(0xFF7055AA)))
            )
    ) {
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(size.width * 0.9f, size.height * 0.8f)
            repeat(12) { index ->
                val w = (36 + index * 18).dp.toPx()
                val h = w * 0.74f
                drawOval(
                    color = Color.White.copy(alpha = 0.12f),
                    topLeft = Offset(center.x - w / 2, center.y - h / 2),
                    size = Size(w, h),
                    style = Stroke(1.dp.toPx())
                )
            }
        }
        Column(
            Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "TOTAL UNSETTLED",
                color = HomeLav,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Bold
            )
            Text(amount, color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            Text("$memberCount members · $eventCount events", color = HomeLav, fontSize = 12.sp)
        }
    }
}