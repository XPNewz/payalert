package com.payalert.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ==========================================
// OCEAN BLUE THEME PALETTE
// Primary Brand Color: Ocean Blue (#1E6BFB / #1668F6)
// Deep Ocean: (#0B57D0 / #0C52DF)
// Background: Clean White (#FFFFFF) & Soft Tint (#F8FAFD)
// ==========================================

// Core Brand Theme - Ocean Blue
val OceanBlue = Color(0xFF1E6BFB) // Vibrant Ocean Blue
val OceanBlueDark = Color(0xFF0C52DF) // Deep Ocean
val OceanBlueLight = Color(0xFFEEF4FF) // Soft Ocean Container
val OceanBlueSurface = Color(0xFFF1F5FD) // Card Secondary Surface
val OceanBlueBorder = Color(0xFFE2EDFC) // Subtle Ocean Border

// Original Brand Logo Color
val DiscordBlue = Color(0xFF5865F2) // The iconic Discord Blue for PayAlert logo mark

// Aliases for backwards compatibility
val NavyPrimary = OceanBlue
val NavyPrimaryVariant = OceanBlueDark
val NavyDark = Color(0xFF093EAA)
val EmeraldAccent = Color(0xFF16A34A) // Crisp Green Accent
val TealAccent = Color(0xFF0EA5E9) // Sky Blue
val CyanLaser = OceanBlue

// Backgrounds & Surfaces (White Canvas & Soft Ocean Tints)
val DarkBackground = Color(0xFFFFFFFF) // Pure White Background
val SlateBackground = DarkBackground
val CardBackground = Color(0xFFFFFFFF) // Clean White Surface
val CardBorder = Color(0xFFE8EEF8) // Minimal subtle border
val BorderLight = Color(0xFFE8EEF8)
val SurfaceMuted = Color(0xFFF6F8FC) // Soft light neutral container
val SurfaceHighlight = Color(0xFFEEF4FF) // Soft pressed / hover state

// Shimmer & Skeleton Animation Colors for Light Canvas
val ShimmerBase = Color(0xFFF0F4FC)
val ShimmerHighlight = Color(0xFFE2EDFC)

// High-Contrast Typography Hierarchy on White
val TextPrimary = Color(0xFF0F172A) // Slate 900 (Near Black)
val TextSecondary = Color(0xFF475569) // Slate 600
val TextMuted = Color(0xFF64748B) // Slate 500
val TextPlaceholder = Color(0xFF94A3B8) // Slate 400

// Gradients
val PrimaryButtonGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF1E6BFB), Color(0xFF0C55E8))
)
val OceanGradient = PrimaryButtonGradient
val EmeraldGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF16A34A), Color(0xFF22C55E))
)
val HeroCardGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFFEAF1FE), Color(0xFFFFFFFF))
)
val TopBarHeroGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFFFFF))
)

// Quick Action Icon Gradients
val ActionScanGradient = Brush.linearGradient(
    listOf(OceanBlue, Color(0xFF0C52DF))
)
val ActionUpiGradient = Brush.linearGradient(
    listOf(Color(0xFF16A34A), Color(0xFF22C55E))
)
val ActionInviteGradient = Brush.linearGradient(
    listOf(OceanBlue, Color(0xFF60A5FA))
)
val ActionMembersGradient = Brush.linearGradient(
    listOf(Color(0xFFF59E0B), Color(0xFFFBBF24))
)

// Payment State Visual Indicators (Harmonious Light Theme Badges)
val StatusPendingColor = OceanBlue // Blue Pending
val StatusPendingBg = Color(0xFFEBF2FE)

val StatusApprovedColor = OceanBlue
val StatusApprovedBg = Color(0xFFEBF2FE)

val StatusProofSubmittedColor = Color(0xFF4F46E5)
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
val DarkTextPrimary = Color(0xFF0F172A)
val DarkTextSecondary = Color(0xFF475569)
val DarkBorder = Color(0xFFE8EEF8)
