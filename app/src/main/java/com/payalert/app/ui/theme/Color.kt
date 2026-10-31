package com.payalert.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ==========================================
// PROFESSIONAL DARK FINTECH COLOR PALETTE
// Sleek, high-contrast, executive dark aesthetic
// No emojis, pure high-precision typography & icons
// ==========================================

// Core Brand Accents
val NavyPrimary = Color(0xFF3B82F6) // Vibrant Electric Sapphire
val NavyPrimaryVariant = Color(0xFF2563EB) // Royal Indigo Blue
val NavyDark = Color(0xFF1D4ED8) // Deep Obsidian Blue
val EmeraldAccent = Color(0xFF10B981) // Modern Crisp Emerald
val TealAccent = Color(0xFF14B8A6) // Deep Teal Accent
val CyanLaser = Color(0xFF38BDF8) // Electric Laser Cyan

// Dark Surfaces & Backgrounds
val DarkBackground = Color(0xFF0A0F1D) // Deep obsidian midnight canvas
val SlateBackground = DarkBackground // Alias for seamless compatibility across screens
val CardBackground = Color(0xFF131D33) // Elevated slate dark surface
val CardBorder = Color(0xFF23324E) // Refined crisp card border
val BorderLight = Color(0xFF23324E)
val SurfaceMuted = Color(0xFF17233B) // Subtle container fill
val SurfaceHighlight = Color(0xFF1E2E4E) // Active/hover container fill

// Shimmer & Skeleton Animation Colors for Dark Theme
val ShimmerBase = Color(0xFF17233B)
val ShimmerHighlight = Color(0xFF25375A)

// High-Contrast Text Hierarchy (Guaranteed readability in all lighting)
val TextPrimary = Color(0xFFF8FAFC) // Crisp white for headings & primary text
val TextSecondary = Color(0xFFCBD5E1) // Slate neutral silver for subtitles & body
val TextMuted = Color(0xFF94A3B8) // Subtle metadata & timestamps
val TextPlaceholder = Color(0xFF64748B) // Input field placeholders

// Signature Dark Gradients
val PrimaryButtonGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF2563EB), Color(0xFF3B82F6))
)
val EmeraldGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF059669), Color(0xFF10B981))
)
val HeroCardGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF131D33), Color(0xFF0E1627))
)
val TopBarHeroGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF0A0F1D), Color(0xFF111A2E))
)

// Quick Action Icon Gradients
val ActionScanGradient = Brush.linearGradient(
    listOf(Color(0xFF2563EB), Color(0xFF38BDF8))
)
val ActionUpiGradient = Brush.linearGradient(
    listOf(Color(0xFF059669), Color(0xFF10B981))
)
val ActionInviteGradient = Brush.linearGradient(
    listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))
)
val ActionMembersGradient = Brush.linearGradient(
    listOf(Color(0xFFD97706), Color(0xFFF59E0B))
)

// Payment State Visual Indicators (Harmonious Dark Theme Foreground + Background pairs)
val StatusPendingColor = Color(0xFFF59E0B) // Amber
val StatusPendingBg = Color(0x33F59E0B)

val StatusApprovedColor = Color(0xFF60A5FA) // Electric Blue
val StatusApprovedBg = Color(0x2E3B82F6)

val StatusProofSubmittedColor = Color(0xFF818CF8) // Royal Indigo / Violet
val StatusProofSubmittedBg = Color(0x2E6366F1)

val StatusVerifiedPaidColor = Color(0xFF34D399) // Emerald Mint Green
val StatusVerifiedPaidBg = Color(0x2E10B981)

val StatusRejectedColor = Color(0xFFF87171) // Rose Crimson
val StatusRejectedBg = Color(0x2EEF4444)

val StatusPaymentFailedColor = Color(0xFFEF4444) // Deep Crimson
val StatusPaymentFailedBg = Color(0x2EDC2626)

val StatusExpiredColor = Color(0xFF94A3B8) // Slate Neutral
val StatusExpiredBg = Color(0x2E64748B)

// Dark Theme Standard Tokens
val DarkSurface = Color(0xFF131D33)
val DarkTextPrimary = Color(0xFFF8FAFC)
val DarkTextSecondary = Color(0xFFCBD5E1)
val DarkBorder = Color(0xFF23324E)
