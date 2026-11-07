package com.payalert.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.R
import com.payalert.app.ui.theme.DiscordBlue
import com.payalert.app.ui.theme.OceanBlue
import com.payalert.app.ui.theme.OceanBlueDark
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary

/**
 * PayAlert Official Brand Lettermark Icon in original Discord Blue (#5865F2)
 */
@Composable
fun PayAlertLogoIcon(
    modifier: Modifier = Modifier,
    tint: Color = DiscordBlue,
    contentDescription: String? = "PayAlert"
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_payalert_logo),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
    )
}

/**
 * PayAlert Logo Badge: Styled container with brand Discord Blue (#5865F2) and white lettermark.
 */
@Composable
fun PayAlertLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    shape: Shape = RoundedCornerShape(12.dp),
    backgroundColor: Color = DiscordBlue,
    iconTint: Color = Color.White,
    elevation: Dp = 0.dp
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .then(if (elevation > 0.dp) Modifier.shadow(elevation, shape) else Modifier)
            .clip(shape)
            .background(backgroundColor)
    ) {
        PayAlertLogoIcon(
            tint = iconTint,
            modifier = Modifier.size(size * 0.65f)
        )
    }
}

/**
 * Top App Bar Header from Design:
 * [Logo Badge] PayAlert                (Profile Icon)
 */
@Composable
fun PayAlertBrandHeader(
    modifier: Modifier = Modifier,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Logo + PayAlert (Brand lettermark directly positioned matching UI design)
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            PayAlertLogoIcon(
                tint = DiscordBlue,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Pay",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A),
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Alert",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = DiscordBlue,
                    letterSpacing = (-0.5).sp
                )
            }
        }

        // Circular profile icon button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color(0xFFE8F0FE))
                .clickable { onProfileClick() }
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "Profile",
                tint = OceanBlue,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * Brand Lockup: Logo Badge + PAYALERT title + optional subtitle.
 */
@Composable
fun PayAlertBrandLockup(
    modifier: Modifier = Modifier,
    badgeSize: Dp = 36.dp,
    showSubtitle: Boolean = false,
    textColor: Color = TextPrimary
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        PayAlertLogoBadge(
            size = badgeSize,
            shape = RoundedCornerShape(10.dp),
            backgroundColor = DiscordBlue
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = "PAYALERT",
                fontSize = if (showSubtitle) 18.sp else 16.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.SansSerif,
                color = textColor,
                letterSpacing = 1.2.sp
            )
            if (showSubtitle) {
                Text(
                    text = "Fast • Secure • Easy",
                    fontSize = 11.sp,
                    color = TextMuted,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
