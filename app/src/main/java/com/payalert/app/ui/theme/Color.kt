package com.payalert.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ==========================================
// 2-COLOR PHILOSOPHY PALETTE
// Primary Theme: Discord Blue (#5865F2)
// Background: Crisp Clean White (#FFFFFF)
// ==========================================

// Core Brand Theme - Discord Blue
val DiscordBlue = Color(0xFF5865F2) // Discord Blurple
val NavyPrimary = DiscordBlue // Primary Theme Color
val NavyPrimaryVariant = Color(0xFF4752C4) // Deep Blurple
val NavyDark = Color(0xFF3C45A5) // Obsidian Blurple
val EmeraldAccent = Color(0xFF23A55A) // Discord Green Accent
val TealAccent = Color(0xFF23A55A)
val CyanLaser = DiscordBlue // Unified Theme Color

// Backgrounds & Surfaces (White Canvas Philosophy)
val DarkBackground = Color(0xFFFFFFFF) // Pure White Background
val SlateBackground = DarkBackground
val CardBackground = Color(0xFFFFFFFF) // Clean White Surface
val CardBorder = Color(0xFFE3E5E8) // Minimal, subtle border
val BorderLight = Color(0xFFE3E5E8)
val SurfaceMuted = Color(0xFFF2F3F5) // Discord-style light neutral container
val SurfaceHighlight = Color(0xFFEBEDEF) // Soft pressed / hover state

// Shimmer & Skeleton Animation Colors for Light Canvas
val ShimmerBase = Color(0xFFF2F3F5)
val ShimmerHighlight = Color(0xFFE3E5E8)

// High-Contrast Typography Hierarchy on White
val TextPrimary = Color(0xFF1E1F22) // Discord Dark Slate (Near Black)
val TextSecondary = Color(0xFF4E5058) // Clean muted charcoal
val TextMuted = Color(0xFF747F8D) // Subtle metadata & timestamps
val TextPlaceholder = Color(0xFF949BA4) // Input field placeholders

// Gradients
val PrimaryButtonGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF5865F2), Color(0xFF4752C4))
)
val EmeraldGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF23A55A), Color(0xFF2ECC71))
)
val HeroCardGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFFFFF), Color(0xFFF8F9FA))
)
val TopBarHeroGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFFFFF))
)

// Quick Action Icon Gradients
val ActionScanGradient = Brush.linearGradient(
    listOf(DiscordBlue, Color(0xFF4752C4))
)
val ActionUpiGradient = Brush.linearGradient(
    listOf(Color(0xFF23A55A), Color(0xFF2ECC71))
)
val ActionInviteGradient = Brush.linearGradient(
    listOf(DiscordBlue, Color(0xFF7983F5))
)
val ActionMembersGradient = Brush.linearGradient(
    listOf(Color(0xFFF0B232), Color(0xFFFEE75C))
)

// Payment State Visual Indicators (Harmonious Light Theme Badges)
val StatusPendingColor = Color(0xFFD97706) // Amber
val StatusPendingBg = Color(0xFFFEF3C7)

val StatusApprovedColor = DiscordBlue // Discord Blue
val StatusApprovedBg = Color(0xFFEEF0FE)

val StatusProofSubmittedColor = Color(0xFF4F46E5) // Indigo
val StatusProofSubmittedBg = Color(0xFFE0E7FF)

val StatusVerifiedPaidColor = Color(0xFF16A34A) // Green
val StatusVerifiedPaidBg = Color(0xFFDCFCE7)

val StatusRejectedColor = Color(0xFFDC2626) // Crimson Red
val StatusRejectedBg = Color(0xFFFEE2E2)

val StatusPaymentFailedColor = Color(0xFFDC2626)
val StatusPaymentFailedBg = Color(0xFFFEE2E2)

val StatusExpiredColor = Color(0xFF64748B) // Slate Neutral
val StatusExpiredBg = Color(0xFFF1F5F9)

// Standard Surface Tokens
val DarkSurface = Color(0xFFFFFFFF)
val DarkTextPrimary = Color(0xFF1E1F22)
val DarkTextSecondary = Color(0xFF4E5058)
val DarkBorder = Color(0xFFE3E5E8)
