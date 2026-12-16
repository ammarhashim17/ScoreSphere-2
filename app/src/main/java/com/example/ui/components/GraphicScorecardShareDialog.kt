package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.BatterScorecardItem
import com.example.model.BowlerScorecardItem
import com.example.model.CricketMatch
import com.example.ui.theme.*

@Composable
fun GraphicScorecardShareDialog(
    match: CricketMatch,
    battingScorecardInn1: List<BatterScorecardItem>,
    bowlingScorecardInn1: List<BowlerScorecardItem>,
    battingScorecardInn2: List<BatterScorecardItem>,
    bowlingScorecardInn2: List<BowlerScorecardItem>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val topBatter = (battingScorecardInn1 + battingScorecardInn2).maxByOrNull { it.runs }
    val bestBowler = (bowlingScorecardInn1 + bowlingScorecardInn2).filter { it.legalBallsBowled > 0 }
        .maxWithOrNull(compareBy<BowlerScorecardItem> { it.wicketsTaken }.thenBy { -it.runsConceded })

    val resultString = match.resultText.ifBlank { match.winDescription.ifBlank { "Match in progress" } }

    val formattedShareText = buildString {
        appendLine("🏏 *ScoreSphere Match Summary*")
        if (match.tournamentName.isNotBlank()) {
            appendLine("🏆 *${match.tournamentName.trim()}*")
        }
        if (match.venue.isNotBlank()) {
            appendLine("📍 ${match.venue} • 📅 ${match.displayDate}")
        } else {
            appendLine("📅 ${match.displayDate}")
        }
        appendLine()
        appendLine("✨ *RESULT*: $resultString")
        appendLine()
        appendLine("🔹 *${match.teamAName}*: ${match.innings1.totalRuns}/${match.innings1.totalWickets} (${match.innings1.oversString} ov)")
        if (match.currentInningsIndex == 2 || match.innings2.totalRuns > 0 || match.innings2.legalBalls > 0) {
            appendLine("🔹 *${match.teamBName}*: ${match.innings2.totalRuns}/${match.innings2.totalWickets} (${match.innings2.oversString} ov)")
        }
        appendLine()
        if (topBatter != null && topBatter.runs > 0) {
            appendLine("🥇 *Top Scorer*: ${topBatter.name} - ${topBatter.runs} (${topBatter.balls}b, ${topBatter.fours}x4, ${topBatter.sixes}x6)")
        }
        if (bestBowler != null && bestBowler.legalBallsBowled > 0) {
            appendLine("🎯 *Best Bowler*: ${bestBowler.name} - ${bestBowler.wicketsTaken}/${bestBowler.runsConceded} (${bestBowler.oversString} ov)")
        }
        appendLine()
        appendLine("⚡ Scored live with ScoreSphere Cricket App")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .testTag("graphic_scorecard_share_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header with Close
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
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE8F5E9)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = ScoreSphereEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Share Scorecard",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextMedium)
                    }
                }

                // Graphic Scorecard Card Preview
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(3.dp, RoundedCornerShape(16.dp))
                        .testTag("scorecard_graphic_preview"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, SportCardBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Emerald Stadium Header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFF0D4E38), Color(0xFF083626))
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = match.tournamentName.ifBlank { "MATCH RESULT" }.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.sp
                                        ),
                                        color = Color(0xFFA7F3D0),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    Text(
                                        text = match.displayDate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Text(
                                    text = resultString,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = Color.White
                                )

                                if (match.venue.isNotBlank()) {
                                    Text(
                                        text = "📍 ${match.venue}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFC7E2D0)
                                    )
                                }
                            }
                        }

                        // Teams Scores Body
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Team A Row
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
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF165B33)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = match.teamAShort.ifBlank { match.teamAName.take(3).uppercase() },
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Text(
                                        text = match.teamAName,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        color = TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${match.innings1.totalRuns}/${match.innings1.totalWickets}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = TextDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = "${match.innings1.oversString} ov",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            HorizontalDivider(color = SportCardBorder)

                            // Team B Row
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
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF475569)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = match.teamBShort.ifBlank { match.teamBName.take(3).uppercase() },
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Text(
                                        text = match.teamBName,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        color = TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${match.innings2.totalRuns}/${match.innings2.totalWickets}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = TextDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = "${match.innings2.oversString} ov",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Performers highlights
                            if (topBatter != null || bestBowler != null) {
                                HorizontalDivider(color = SportCardBorder)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (topBatter != null && topBatter.runs > 0) {
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFFEF3C7)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text("🏏 TOP SCORER", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309), maxLines = 1, softWrap = false)
                                                Text(topBatter.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${topBatter.runs} (${topBatter.balls}b)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFB45309), maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }

                                    if (bestBowler != null && bestBowler.legalBallsBowled > 0) {
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFEDE9FE)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text("🎯 BEST BOWLER", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7C3AED), maxLines = 1, softWrap = false)
                                                Text(bestBowler.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${bestBowler.wicketsTaken}/${bestBowler.runsConceded} (${bestBowler.oversString} ov)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF7C3AED), maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // WhatsApp Share Action Button
                Button(
                    onClick = {
                        try {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "${match.teamAName} vs ${match.teamBName} - Match Result")
                                putExtra(Intent.EXTRA_TEXT, formattedShareText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Scorecard via WhatsApp / Socials"))
                        } catch (e: Exception) {
                            Toast.makeText(context, "Ready to share!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("share_to_whatsapp_button"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF25D366), // WhatsApp Green
                        contentColor = Color.White
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Share to WhatsApp & Socials",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Copy Text Button
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Scorecard", formattedShareText)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Match scorecard copied to clipboard!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("copy_scorecard_text_button"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SportCardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextDark)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Copy Scorecard Text",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
