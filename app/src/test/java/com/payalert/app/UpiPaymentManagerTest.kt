package com.payalert.app

import android.app.Activity
import com.payalert.app.data.upi.UpiPaymentManager
import com.payalert.app.data.upi.UpiTransactionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiPaymentManagerTest {

    @Test
    fun testParseUpiSuccessResponse() {
        val raw = "txnId=UPI9876543210&responseCode=00&ApprovalRefNo=987654&Status=SUCCESS&txnRef=REQ12345"
        val result = UpiPaymentManager.parseUpiResponseString(raw, Activity.RESULT_OK)

        assertEquals(UpiTransactionStatus.SUCCESS, result.status)
        assertEquals("UPI9876543210", result.transactionId)
        assertEquals("00", result.responseCode)
        assertEquals("987654", result.approvalRefNo)
        assertEquals("REQ12345", result.transactionRef)
    }

    @Test
    fun testParseUpiFailureResponse() {
        val raw = "txnId=UPI1111111111&responseCode=U16&Status=FAILURE&txnRef=REQ12345"
        val result = UpiPaymentManager.parseUpiResponseString(raw, Activity.RESULT_OK)

        assertEquals(UpiTransactionStatus.FAILURE, result.status)
        assertEquals("UPI1111111111", result.transactionId)
        assertEquals("U16", result.responseCode)
    }

    @Test
    fun testParseUpiSubmittedResponse() {
        val raw = "txnId=UPI2222222222&responseCode=P1&Status=SUBMITTED&txnRef=REQ12345"
        val result = UpiPaymentManager.parseUpiResponseString(raw, Activity.RESULT_OK)

        assertEquals(UpiTransactionStatus.SUBMITTED, result.status)
    }

    @Test
    fun testParseUpiCancelledResponse() {
        val result = UpiPaymentManager.parseUpiResponseString("", Activity.RESULT_CANCELED)

        assertEquals(UpiTransactionStatus.CANCELLED, result.status)
    }

    @Test
    fun testParseUpiWithDirectExtras() {
        val extras = mapOf(
            "Status" to "SUCCESS",
            "txnId" to "TXN_GOOGLE_PAY_123",
            "ApprovalRefNo" to "APPR_456"
        )
        val result = UpiPaymentManager.parseUpiResponseString("", Activity.RESULT_OK, extras)

        assertEquals(UpiTransactionStatus.SUCCESS, result.status)
        assertEquals("TXN_GOOGLE_PAY_123", result.transactionId)
        assertEquals("APPR_456", result.approvalRefNo)
    }

    @Test
    fun testPopularUpiAppsPriority() {
        val phonePe = UpiPaymentManager.POPULAR_UPI_APPS.find { it.packageName == "com.phonepe.app" }
        val gpay = UpiPaymentManager.POPULAR_UPI_APPS.find { it.packageName == "com.google.android.apps.nbu.paisa.user" }
        val paytm = UpiPaymentManager.POPULAR_UPI_APPS.find { it.packageName == "net.one97.paytm" }

        assertNotNull(phonePe)
        assertNotNull(gpay)
        assertNotNull(paytm)

        // Verify Flipkart/Amazon priority order: PhonePe (1) -> GPay (2) -> Paytm (3)
        assertTrue(phonePe!!.priority < gpay!!.priority)
        assertTrue(gpay.priority < paytm!!.priority)
        assertEquals("FASTEST", phonePe.badge)
        assertEquals("RECOMMENDED", gpay.badge)
        assertEquals("POPULAR", paytm.badge)
    }
}
