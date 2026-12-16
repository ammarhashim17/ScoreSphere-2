package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.CricketMatch
import com.example.util.DlsCalculator
import com.example.util.DlsResult

@Composable
fun DlsCalculatorDialog(
    match: CricketMatch,
    onDismiss: () -> Unit,
    onApplyDls: (revisedOvers: Int, revisedTarget: Int, summary: String) -> Unit
) {
    val originalOvers = match.totalOvers
    val team1Runs = match.innings1.totalRuns
    val team1Wickets = match.innings1.totalWickets
    val team1OversPlayed = match.innings1.totalBalls / 6

    var revisedOversInput by remember {
        mutableStateOf(
            if (match.isDlsApplied && match.dlsRevisedOvers != null) match.dlsRevisedOvers.toString()
            else (originalOvers - 5).coerceAtLeast(5).toString()
        )
    }

    val parsedRevisedOvers = revisedOversInput.toIntOrNull() ?: 10

    val dlsResult: DlsResult = remember(parsedRevisedOvers, team1Runs, originalOvers) {
        DlsCalculator.calculateRevisedTarget(
            originalOvers = originalOvers,
            revisedTeam2Overs = parsedRevisedOvers,
            team1TotalRuns = team1Runs,
            team1OversPlayed = if (match.innings1.isCompleted) originalOvers else team1OversPlayed.coerceAtLeast(1),
            wicketsLostTeam1 = team1Wickets,
            format = match.format
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Thunderstorm,
                                contentDescription = null,
                                tint = Color(0xFF2563EB),
                                modifier = Modifier.padding(6.dp).size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DLS Rain Rule",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Duckworth-Lewis-Stern Target Revision",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF64748B),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // 1st Innings Snapshot Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "1ST INNINGS TOTAL",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${match.team1.shortCode}: $team1Runs/$team1Wickets",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "in $originalOvers ov",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF475569)
                            )
                        }
                    }
                }

                // Overs Reduction Input
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Revised 2nd Innings Overs (Rain Interruption):",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF1E293B)
                    )
                    OutlinedTextField(
                        value = revisedOversInput,
                        onValueChange = { revisedOversInput = it.filter { ch -> ch.isDigit() }.take(2) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dls_revised_overs_input"),
                        singleLine = true,
                        suffix = { Text("overs (min 5)") }
                    )
                }

                // Quick Overs Selection Chips
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(5, 10, 12, 14, 15).forEach { ov ->
                        if (ov < originalOvers) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (parsedRevisedOvers == ov) Color(0xFF2563EB) else Color(0xFFF1F5F9),
                                modifier = Modifier
                                    .clickable { revisedOversInput = ov.toString() }
                            ) {
                                Text(
                                    text = "${ov} ov",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (parsedRevisedOvers == ov) Color.White else Color(0xFF334155),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // Revised Target Card (Highlight Emerald/Blue)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFECFDF5),
                    border = BorderStroke(1.5.dp, Color(0xFF10B981)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "REVISED DLS TARGET",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF065F46)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "${dlsResult.revisedTarget} Runs",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                                    color = Color(0xFF047857)
                                )
                                Text(
                                    text = "Target to win from $parsedRevisedOvers.0 overs",
                                    fontSize = 11.sp,
                                    color = Color(0xFF065F46)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Par: ${dlsResult.parScore}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF047857)
                                )
                                Text(
                                    text = "Req RR: ${String.format("%.2f", dlsResult.requiredRunRate)}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF065F46)
                                )
                            }
                        }

                        Text(
                            text = dlsResult.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF065F46),
                            lineHeight = 16.sp
                        )
                    }
                }

                // Apply button
                Button(
                    onClick = {
                        onApplyDls(parsedRevisedOvers, dlsResult.revisedTarget, dlsResult.summary)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("apply_dls_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text(
                        text = "Apply Revised DLS Target",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
