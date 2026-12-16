package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ScoreSphere Screenshot Palette: Deep Emerald Green + Pure White Cards + Light Gray Canvas
val ScoreSphereEmerald = Color(0xFF0D4E38)
val ScoreSphereEmeraldDark = Color(0xFF083626)
val ScoreSphereEmeraldDeep = Color(0xFF062D1F)
val ScoreSphereEmeraldLight = Color(0xFF15803D)
val ScoreSphereEmeraldMint = Color(0xFFE8F5E9)
val ScoreSphereEmeraldMintText = Color(0xFF166534)

// Canvas & Card Colors
val SportCanvasBg = Color(0xFFF4F6FA)
val SportCardBg = Color(0xFFFFFFFF)
val SportCardBorder = Color(0xFFE5E7EB)
val SportCardBorderLight = Color(0xFFF3F4F6)
val SportSurfaceElevated = Color(0xFFF9FAFB)

// Keypad Button Colors (Matching Screenshot 2)
val KeypadBoundaryBg = Color(0xFF0D4E38)
val KeypadBoundaryText = Color(0xFFFFFFFF)
val KeypadBoundarySubtext = Color(0xFFA7F3D0)

val KeypadMaximumBg = Color(0xFF581C87) // Vibrant Royal Purple
val KeypadMaximumText = Color(0xFFFFFFFF)
val KeypadMaximumSubtext = Color(0xFFE9D5FF)

val KeypadWicketBg = Color(0xFFB91C1C) // Crimson Red
val KeypadWicketText = Color(0xFFFFFFFF)

val KeypadNormalBg = Color(0xFFFFFFFF)
val KeypadNormalBorder = Color(0xFFE5E7EB)
val KeypadNormalText = Color(0xFF111827)

val KeypadExtraBg = Color(0xFFFFEDD5) // Peach / Warm Cream
val KeypadExtraText = Color(0xFF9A3412)
val KeypadExtraBorder = Color(0xFFFED7AA)

val KeypadControlBg = Color(0xFFEFF6FF) // Light Blue
val KeypadControlText = Color(0xFF1D4ED8)

// Status and Badge Colors
val StatusLiveBg = Color(0xFFFFF7ED)
val StatusLiveText = Color(0xFFC2410C)
val StatusLiveDot = Color(0xFFEA580C)

val StatusSyncedBg = Color(0xFFE8F5E9)
val StatusSyncedText = Color(0xFF15803D)
val StatusSyncedDot = Color(0xFF2E7D32)

val StatusOfflineBg = Color(0xFFFEF3C7)
val StatusOfflineText = Color(0xFFB45309)

val TargetPillBg = Color(0xFFE0F2FE)
val TargetPillText = Color(0xFF0369A1)

// Text Colors
val TextDark = Color(0xFF111827)
val TextMedium = Color(0xFF4B5563)
val TextLight = Color(0xFF9CA3AF)

// Gradients
val StadiumHeroGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF0D4E38), Color(0xFF083626))
)

val StadiumDarkHeroGradient = StadiumHeroGradient
val ScoreboardHeroGradient = StadiumHeroGradient
val BoundaryGlowGradient = StadiumHeroGradient

// Legacy Aliases for Full Compatibility
val CricketBg = SportCanvasBg
val CricketCardBg = SportCardBg
val CricketCardBorder = SportCardBorder
val CricketSurfaceVariant = SportSurfaceElevated

val ScoreSphereGreen = ScoreSphereEmerald
val ScoreSphereGreenLight = ScoreSphereEmeraldLight
val ScoreSphereGreenDark = ScoreSphereEmeraldDark
val ScoreSphereGreenDeep = ScoreSphereEmeraldDeep

val ElectricMint = Color(0xFF10B981)
val ElectricMintDark = Color(0xFF059669)
val ElectricMintSubtle = Color(0xFFE8F5E9)
val ElectricMintText = ScoreSphereEmeraldMintText

val FlareAmber = Color(0xFFF59E0B)
val FlareAmberDark = Color(0xFFD97706)
val VividCrimson = Color(0xFFEF4444)

val BoundaryMint = KeypadBoundaryBg
val BoundaryMintBorder = ScoreSphereEmerald
val BoundaryMintText = Color.White
val MaximumPeach = KeypadMaximumBg
val MaximumPeachBorder = KeypadMaximumBg
val MaximumPeachText = Color.White
val WicketRose = KeypadWicketBg
val WicketRoseBorder = KeypadWicketBg
val WicketRoseText = Color.White

val StadiumDarkBg = SportCanvasBg
val StadiumDarkSurface = SportSurfaceElevated
val StadiumDarkCard = SportCardBg
val StadiumDarkCardElevated = SportCardBg
val StadiumDarkBorder = SportCardBorder
val StadiumDarkBorderLight = SportCardBorderLight

val StadiumNightBg = SportCanvasBg
val StadiumNightCard = SportCardBg
val StadiumNightBorder = SportCardBorder

val StatusLiveGreen = StatusSyncedText
val StatusOfflineAmber = StatusOfflineBg
val StatusOfflineAmberText = StatusOfflineText
val StatusSyncedBlue = TargetPillBg
val StatusSyncedBlueText = TargetPillText

val TextPrimary = TextDark
val TextSecondary = TextMedium
val TextDarkPrimary = TextDark
val TextDarkSecondary = TextMedium
val TextDarkMuted = TextLight
val TextWhitePrimary = Color(0xFFFFFFFF)
val TextWhiteSecondary = Color(0xFFD1FAE5)

