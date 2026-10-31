package com.payalert.app

import com.payalert.app.data.model.PaymentRequestStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentRequestStateTest {

    @Test
    fun testValidTransitions() {
        // PENDING -> APPROVED
        assertTrue(PaymentRequestStatus.PENDING.canTransitionTo(PaymentRequestStatus.APPROVED))
        // PENDING -> REJECTED
        assertTrue(PaymentRequestStatus.PENDING.canTransitionTo(PaymentRequestStatus.REJECTED))
        // PENDING -> EXPIRED
        assertTrue(PaymentRequestStatus.PENDING.canTransitionTo(PaymentRequestStatus.EXPIRED))

        // APPROVED -> PROOF_SUBMITTED
        assertTrue(PaymentRequestStatus.APPROVED.canTransitionTo(PaymentRequestStatus.PROOF_SUBMITTED))
        // APPROVED -> PAYMENT_FAILED
        assertTrue(PaymentRequestStatus.APPROVED.canTransitionTo(PaymentRequestStatus.PAYMENT_FAILED))

        // PROOF_SUBMITTED -> VERIFIED_PAID
        assertTrue(PaymentRequestStatus.PROOF_SUBMITTED.canTransitionTo(PaymentRequestStatus.VERIFIED_PAID))
        // PROOF_SUBMITTED -> PAYMENT_FAILED
        assertTrue(PaymentRequestStatus.PROOF_SUBMITTED.canTransitionTo(PaymentRequestStatus.PAYMENT_FAILED))
    }

    @Test
    fun testInvalidTransitions() {
        // Cannot jump directly from PENDING to VERIFIED_PAID
        assertFalse(PaymentRequestStatus.PENDING.canTransitionTo(PaymentRequestStatus.VERIFIED_PAID))

        // Terminal states cannot transition to anything else
        assertFalse(PaymentRequestStatus.REJECTED.canTransitionTo(PaymentRequestStatus.APPROVED))
        assertFalse(PaymentRequestStatus.VERIFIED_PAID.canTransitionTo(PaymentRequestStatus.REJECTED))
        assertFalse(PaymentRequestStatus.EXPIRED.canTransitionTo(PaymentRequestStatus.APPROVED))
        assertFalse(PaymentRequestStatus.PAYMENT_FAILED.canTransitionTo(PaymentRequestStatus.VERIFIED_PAID))
    }

    @Test
    fun testTerminalStates() {
        assertTrue(PaymentRequestStatus.VERIFIED_PAID.isTerminal())
        assertTrue(PaymentRequestStatus.REJECTED.isTerminal())
        assertTrue(PaymentRequestStatus.EXPIRED.isTerminal())
        assertTrue(PaymentRequestStatus.PAYMENT_FAILED.isTerminal())

        assertFalse(PaymentRequestStatus.PENDING.isTerminal())
        assertFalse(PaymentRequestStatus.APPROVED.isTerminal())
        assertFalse(PaymentRequestStatus.PROOF_SUBMITTED.isTerminal())
    }
}
