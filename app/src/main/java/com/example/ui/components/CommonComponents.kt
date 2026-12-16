package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun StatusBadge(
    text: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = StatusLiveGreen,
    textColor: Color = Color.White,
    showDot: Boolean = true
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(textColor)
            )
        }
        Text(
            text = text,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
fun GlowingLiveBadge(
    modifier: Modifier = Modifier,
    text: String = "LIVE"
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFFEF3C7))
            .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(Color(0xFFEA580C))
        )
        Text(
            text = text,
            color = Color(0xFF9A3412),
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp
            )
        )
    }
}

@Composable
fun BallPill(
    text: String,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val (bg, txtColor, borderColor) = when {
        text == "W" -> Triple(WicketRose, WicketRoseText, WicketRoseBorder)
        text == "4" -> Triple(BoundaryMint, BoundaryMintText, BoundaryMintBorder)
        text == "6" -> Triple(MaximumPeach, MaximumPeachText, MaximumPeachBorder)
        text.contains("w") || text.contains("nb") -> Triple(Color(0xFFFEF3C7), Color(0xFF92400E), Color(0xFFFDE68A))
        text == "•" || text == "0" -> Triple(Color(0xFFF0F4F1), TextSecondary, Color(0xFFE2E8F0))
        else -> Triple(Color(0xFFE5F1E9), ScoreSphereGreen, Color(0xFFC7E2D0))
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(1.2.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = txtColor,
            maxLines = 1,
            softWrap = false,
            fontSize = if (size < 30.dp) 10.sp else 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun TeamInitialsBadge(
    initials: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = ScoreSphereGreen,
    size: Dp = 38.dp
) {
    val gradient = Brush.linearGradient(
        colors = listOf(backgroundColor, backgroundColor.copy(alpha = 0.8f))
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.35f))
            .background(gradient)
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(size * 0.35f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials.take(3),
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (size <= 32.dp) 11.sp else 13.sp
        )
    }
}

@Composable
fun MetricBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = TextPrimary
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = valueColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Single-line safe primary CTA button for compact & standard screens.
 * Expands naturally to fit short action labels ("New League", "Add Player", "Start Scoring")
 * without awkward word breaking or fixed-width squeezing.
 */
@Composable
fun ScoreSphereActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = ScoreSphereEmerald,
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    cornerRadius: Dp = 12.dp,
    horizontalPadding: Dp = 14.dp,
    fontSizeSp: Float = 13f
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 42.dp),
        shape = RoundedCornerShape(cornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 8.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Single-line safe outlined secondary CTA button.
 */
@Composable
fun ScoreSphereOutlinedActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = ScoreSphereEmerald,
    enabled: Boolean = true,
    cornerRadius: Dp = 10.dp,
    horizontalPadding: Dp = 14.dp,
    fontSizeSp: Float = 13f
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(1.dp, accentColor),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 7.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Balanced 5-tab bottom navigation specification used by ScoreSphereBottomNavBar.
 */
data class ScoreSphereNavTabSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selected: Boolean,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Responsive ScoreSphere Bottom Navigation Bar that keeps all 5 navigation labels
 * (including "Tournaments") cleanly on a single line across 320dp–432dp+ viewports
 * without truncation, while honoring Android navigation bar safe insets and 48dp touch targets.
 */
@Composable
fun ScoreSphereBottomNavBar(
    tabs: List<ScoreSphereNavTabSpec>,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White,
        border = BorderStroke(1.dp, SportCardBorder),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("bottom_nav_bar")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            val metrics = computeResponsiveMetrics(maxWidth.value)
            val pillWidth = if (metrics.tier == WidthTier.ULTRA_COMPACT) 48.dp else 56.dp
            val iconSize = if (metrics.tier == WidthTier.ULTRA_COMPACT) 20.dp else 22.dp

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val tabWeight = when {
                        tab.label.length >= 10 -> 1.26f
                        tab.label.length >= 7 -> 1.04f
                        else -> 0.90f
                    }
                    Column(
                        modifier = Modifier
                            .weight(tabWeight)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .selectable(
                                selected = tab.selected,
                                onClick = tab.onClick,
                                role = Role.Tab,
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true)
                            )
                            .padding(horizontal = 1.dp, vertical = 3.dp)
                            .testTag(tab.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(28.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (tab.selected) ScoreSphereEmeraldMint else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (tab.selected) ScoreSphereEmerald else TextMedium,
                                modifier = Modifier.size(iconSize)
                            )
                        }
                        Text(
                            text = tab.label,
                            fontSize = metrics.navLabelFontSp.sp,
                            letterSpacing = metrics.navLetterSpacingSp.sp,
                            lineHeight = (metrics.navLabelFontSp + 3f).sp,
                            fontWeight = if (tab.selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (tab.selected) ScoreSphereEmerald else TextMedium,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

