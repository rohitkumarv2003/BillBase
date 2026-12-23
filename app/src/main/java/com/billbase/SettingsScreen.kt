package com.billbase

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SetBg = Color(0xFFF5F3F9)
private val SetInk = Color(0xFF1D1A25)
private val SetMuted = Color(0xFF686179)
private val SetPurple = Color(0xFF5738BC)
private val SetDanger = Color(0xFFAF3654)
private val SetDangerBg = Color(0xFFFBEAF0)

@Composable
fun SettingsScreen(
    wallpaper: Int,
    onWallpaperChange: (Int) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }
    BackHandler(onBack = onBack)

    Surface(Modifier.fillMaxSize(), color = SetBg) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 22.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) { Text("←", fontSize = 24.sp) }
                Text(
                    "Settings",
                    color = SetInk,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "BACKGROUND",
                    color = SetPurple,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        0 to "Lavender",
                        1 to "Lavender–Mint",
                        2 to "Mint–Lavender"
                    ).forEach { (index, label) ->
                        val selected = wallpaper == index
                        Column(
                            Modifier
                                .weight(1f)
                                .clickable { onWallpaperChange(index) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(70.dp)
                                    .background(
                                        wallpaperBrush(index),
                                        RoundedCornerShape(14.dp)
                                    )
                            )
                            Text(
                                label,
                                color = if (selected) SetInk else SetMuted,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    "DATA",
                    color = SetPurple,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(color = Color.White, shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "BillBase keeps all data on this device only. " +
                                    "There is no cloud backup. Resetting deletes " +
                                    "all events, members, expenses, and repayments " +
                                    "permanently.",
                            color = SetMuted,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { confirmReset = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SetDangerBg,
                                contentColor = SetDanger
                            )
                        ) { Text("Reset all data") }
                    }
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all data?") },
            text = {
                Text(
                    "This will permanently delete every member, event, " +
                            "expense, and repayment stored on this device. " +
                            "There is no undo and no cloud backup."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    onReset()
                }) { Text("Reset", color = SetDanger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            }
        )
    }
}

fun wallpaperBrush(index: Int): Brush = when (index) {
    1 -> Brush.verticalGradient(listOf(Color(0xFFF6F0FF), Color(0xFFEAF5EF)))
    2 -> Brush.verticalGradient(listOf(Color(0xFFF0F7F3), Color(0xFFF7F4FC)))
    else -> Brush.verticalGradient(listOf(Color(0xFFF5F3F9), Color(0xFFF5F3F9)))
}