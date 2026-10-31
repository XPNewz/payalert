package com.payalert.app

import com.payalert.app.data.model.GroupInvitation
import com.payalert.app.data.model.InvitationStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class GroupInvitationTest {

    @Test
    fun testActiveInvitationValidity() {
        val futureDate = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 7)
        }.time

        val validInvite = GroupInvitation(
            code = "7X8K2M",
            status = InvitationStatus.ACTIVE.name,
            expiresAt = futureDate
        )
        assertTrue(validInvite.isValid())
    }

    @Test
    fun testExpiredInvitationValidity() {
        val pastDate = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }.time

        val expiredInvite = GroupInvitation(
            code = "7X8K2M",
            status = InvitationStatus.ACTIVE.name,
            expiresAt = pastDate
        )
        assertFalse(expiredInvite.isValid())
    }

    @Test
    fun testRevokedInvitationValidity() {
        val futureDate = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 7)
        }.time

        val revokedInvite = GroupInvitation(
            code = "7X8K2M",
            status = InvitationStatus.REVOKED.name,
            expiresAt = futureDate
        )
        assertFalse(revokedInvite.isValid())
    }
}
