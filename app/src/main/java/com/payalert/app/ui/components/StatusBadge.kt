package com.payalert.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.data.model.PaymentRequestStatus
import com.payalert.app.ui.theme.StatusApprovedBg
import com.payalert.app.ui.theme.StatusApprovedColor
import com.payalert.app.ui.theme.StatusExpiredBg
import com.payalert.app.ui.theme.StatusExpiredColor
import com.payalert.app.ui.theme.StatusPaymentFailedBg
import com.payalert.app.ui.theme.StatusPaymentFailedColor
import com.payalert.app.ui.theme.StatusPendingBg
import com.payalert.app.ui.theme.StatusPendingColor
import com.payalert.app.ui.theme.StatusProofSubmittedBg
import com.payalert.app.ui.theme.StatusProofSubmittedColor
import com.payalert.app.ui.theme.StatusRejectedBg
import com.payalert.app.ui.theme.StatusRejectedColor
import com.payalert.app.ui.theme.StatusVerifiedPaidBg
import com.payalert.app.ui.theme.StatusVerifiedPaidColor

@Composable
fun StatusBadge(status: PaymentRequestStatus, modifier: Modifier = Modifier) {
    val (bgColor, fgColor, text, isPulsing) = when (status) {
        PaymentRequestStatus.PENDING -> Quad(
            StatusPendingBg,
            StatusPendingColor,
            "Pending Alert",
            true
        )
        PaymentRequestStatus.APPROVED -> Quad(
            StatusApprovedBg,
            StatusApprovedColor,
            "Approved (Paying)",
            false
        )
        PaymentRequestStatus.REJECTED -> Quad(
            StatusRejectedBg,
            StatusRejectedColor,
            "Rejected",
            false
        )
        PaymentRequestStatus.PROOF_SUBMITTED -> Quad(
            StatusProofSubmittedBg,
            StatusProofSubmittedColor,
            "Proof Submitted",
            false
        )
        PaymentRequestStatus.VERIFIED_PAID -> Quad(
            StatusVerifiedPaidBg,
            StatusVerifiedPaidColor,
            "Verified & Paid",
            false
        )
        PaymentRequestStatus.PAYMENT_FAILED -> Quad(
            StatusPaymentFailedBg,
            StatusPaymentFailedColor,
            "Payment Failed",
            false
        )
        PaymentRequestStatus.EXPIRED -> Quad(
            StatusExpiredBg,
            StatusExpiredColor,
            "Expired",
            false
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(BorderStroke(1.dp, fgColor.copy(alpha = 0.35f)), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        if (isPulsing) {
            PulsingDot(color = fgColor, size = 6.dp)
        } else {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fgColor)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = fgColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.2.sp
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
