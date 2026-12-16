package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MatchMilestones
import com.example.model.Partnership
import com.example.ui.theme.*

@Composable
fun MatchMilestonesSummaryView(
    milestones: MatchMilestones,
    modifier: Modifier = Modifier,
    isLive: Boolean = true
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("match_milestones_summary_view"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAF8),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row: Badge & Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE8F5E9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Insights,
                            contentDescription = null,
                            tint = ScoreSphereEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "KEY MILESTONES & STANDINGS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,
                            fontSize = 10.sp
                        ),
                        color = Color(0xFF0F472A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Boundaries Pill
                if (milestones.totalBoundaries > 0 || milestones.totalSixes > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFE0F2FE),
                        border = BorderStroke(0.5.dp, Color(0xFFBAE6FD))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("⚡", fontSize = 9.sp)
                            Text(
                                text = "${milestones.totalBoundaries}x4 • ${milestones.totalSixes}x6",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = Color(0xFF0284C7),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFF1F5F9)
                    ) {
                        Text(
                            text = if (isLive) "LIVE TRACKER" else "MATCH RECAP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            ),
                            color = TextMedium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Milestone Tiles: 1. Partnership, 2. Top Scorer, 3. Highest Wicket-Taker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Partnership Tile
                val partnership = if (isLive) {
                    milestones.currentPartnership ?: milestones.highestPartnership ?: Partnership()
                } else {
                    milestones.highestPartnership ?: milestones.currentPartnership ?: Partnership()
                }
                val partLabel = if (isLive) "PARTNERSHIP" else "BEST STAND"
                val partValue = if (partnership.runs > 0 || partnership.balls > 0) {
                    "${partnership.runs} (${partnership.balls}b)"
                } else {
                    "0 (0b)"
                }
                val partSubtext = if (partnership.batterAName.isNotBlank() && partnership.batterBName.isNotBlank()) {
                    "${partnership.batterAName.take(8)} ${partnership.batterARuns} • ${partnership.batterBName.take(8)} ${partnership.batterBRuns}"
                } else if (partnership.batterAName.isNotBlank()) {
                    "${partnership.batterAName.take(10)} ${partnership.batterARuns}"
                } else {
                    "Crease stand"
                }

                MilestoneTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.People,
                    iconBg = Color(0xFFECFDF5),
                    iconTint = Color(0xFF059669),
                    category = partLabel,
                    primaryValue = partValue,
                    secondaryValue = partSubtext,
                    testTag = "milestone_tile_partnership"
                )

                // 2. Top Scorer Tile
                val topScorer = milestones.topScorer
                val scorerName = topScorer?.name?.takeIf { it.isNotBlank() } ?: "None yet"
                val scorerStats = if (topScorer != null && (topScorer.runs > 0 || topScorer.balls > 0)) {
                    "${topScorer.runs} runs (${topScorer.balls}b)"
                } else {
                    "0 runs"
                }
                val scorerSub = if (topScorer != null && (topScorer.fours > 0 || topScorer.sixes > 0)) {
                    "${topScorer.fours}x4 • ${topScorer.sixes}x6"
                } else {
                    "SR ${String.format(java.util.Locale.US, "%.0f", topScorer?.strikeRate ?: 0.0)}"
                }

                MilestoneTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.SportsCricket,
                    iconBg = Color(0xFFEFF6FF),
                    iconTint = Color(0xFF2563EB),
                    category = "TOP SCORER",
                    primaryValue = scorerName,
                    secondaryValue = scorerStats,
                    tertiaryValue = scorerSub,
                    testTag = "milestone_tile_top_scorer"
                )

                // 3. Highest Wicket-Taker Tile
                val bowler = milestones.highestWicketTaker
                val bowlerName = bowler?.name?.takeIf { it.isNotBlank() } ?: "None yet"
                val bowlerStats = if (bowler != null && bowler.wicketsTaken > 0) {
                    "${bowler.wicketsTaken}/${bowler.runsConceded}"
                } else if (bowler != null && bowler.legalBallsBowled > 0) {
                    "0/${bowler.runsConceded}"
                } else {
                    "0 wkts"
                }
                val bowlerSub = if (bowler != null && bowler.legalBallsBowled > 0) {
                    "${bowler.oversString} ov • Econ ${String.format(java.util.Locale.US, "%.1f", bowler.economyRate)}"
                } else {
                    "0.0 ov"
                }

                MilestoneTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Adjust,
                    iconBg = Color(0xFFFFFBEB),
                    iconTint = Color(0xFFD97706),
                    category = "TOP BOWLER",
                    primaryValue = bowlerName,
                    secondaryValue = bowlerStats,
                    tertiaryValue = bowlerSub,
                    testTag = "milestone_tile_top_bowler"
                )
            }
        }
    }
}

@Composable
private fun MilestoneTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    category: String,
    primaryValue: String,
    secondaryValue: String,
    tertiaryValue: String? = null,
    testTag: String
) {
    Surface(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Icon & Category
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(11.dp)
                    )
                }
                Text(
                    text = category,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        letterSpacing = 0.3.sp
                    ),
                    color = TextMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Primary Highlight Value
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp
                ),
                color = TextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Secondary Value (Stats / Figures)
            Text(
                text = secondaryValue,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.5.sp
                ),
                color = TextMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Tertiary Value (e.g. SR / Econ / 4s)
            if (tertiaryValue != null) {
                Text(
                    text = tertiaryValue,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 8.5.sp
                    ),
                    color = Color(0xFF64748B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
