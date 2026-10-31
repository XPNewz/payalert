package com.payalert.app

import com.payalert.app.data.upi.UpiUriParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiUriParserTest {

    @Test
    fun testValidUpiIdFormat() {
        assertTrue(UpiUriParser.isValidUpiId("merchant@upi"))
        assertTrue(UpiUriParser.isValidUpiId("john.doe@okaxis"))
        assertTrue(UpiUriParser.isValidUpiId("store_123@okhdfcbank"))
        assertTrue(UpiUriParser.isValidUpiId("payee-99@paytm"))
        assertTrue(UpiUriParser.isValidUpiId("  merchant@upi  "))
        assertTrue(UpiUriParser.isValidUpiId("merchant%40upi"))

        assertFalse(UpiUriParser.isValidUpiId(""))
        assertFalse(UpiUriParser.isValidUpiId("invalid_upi_without_at"))
        assertFalse(UpiUriParser.isValidUpiId("@okhdfcbank"))
        assertFalse(UpiUriParser.isValidUpiId("user@"))
        assertFalse(UpiUriParser.isValidUpiId("user@bank!invalid"))
    }

    @Test
    fun testParseStandardUpiUri() {
        val rawUri = "upi://pay?pa=cornerstore@upi&pn=Corner%20Store&am=350.50&cu=INR&tn=Snacks"
        val result = UpiUriParser.parse(rawUri)

        assertTrue(result.isSuccess)
        val data = result.getOrThrow()
        assertEquals("cornerstore@upi", data.payeeVpa)
        assertEquals("Corner Store", data.payeeName)
        assertEquals(350.50, data.amount!!, 0.001)
        assertEquals("INR", data.currency)
        assertEquals("Snacks", data.transactionNote)
    }

    @Test
    fun testParseBareUpiId() {
        val raw = "merchant123@paytm"
        val result = UpiUriParser.parse(raw)

        assertTrue(result.isSuccess)
        val data = result.getOrThrow()
        assertEquals("merchant123@paytm", data.payeeVpa)
    }

    @Test
    fun testBuildUpiUriWithAmount() {
        val uri = UpiUriParser.buildUpiUri(
            payeeVpa = "merchant@upi",
            payeeName = "ABC Store",
            amount = 500.0,
            currency = "INR",
            transactionNote = "Stationery"
        )

        assertTrue(uri.startsWith("upi://pay?"))
        // Crucial: NPCI spec requires raw @
        assertTrue(uri.contains("pa=merchant@upi"))
        assertTrue(uri.contains("pn=ABC%20Store"))
        assertTrue(uri.contains("am=500.00"))
        assertTrue(uri.contains("cu=INR"))
        // Note must be removed completely: no message in UPI app
        assertFalse(uri.contains("tn="))
        assertFalse(uri.contains("Stationery"))
        // Extra merchant/ref tags must be stripped
        assertFalse(uri.contains("mc="))
        assertFalse(uri.contains("tr="))
    }

    @Test
    fun testSanitizeUriStripsNoteAndMerchantTags() {
        val dirtyUri = "upi://pay?pa=shop%40oksbi&pn=My%20Shop&mc=5499&tr=REF123&mode=02&tn=Lunch&am=10.00&cu=INR"
        val clean = UpiUriParser.sanitizeUri(dirtyUri)

        assertTrue(clean.startsWith("upi://pay?"))
        assertTrue(clean.contains("pa=shop@oksbi"))
        assertTrue(clean.contains("am=10.00"))
        assertTrue(clean.contains("cu=INR"))
        assertFalse(clean.contains("tn="))
        assertFalse(clean.contains("Lunch"))
        assertFalse(clean.contains("mc="))
        assertFalse(clean.contains("tr="))
        assertFalse(clean.contains("mode="))
    }
}
