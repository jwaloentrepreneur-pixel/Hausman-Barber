package com.example

import com.example.model.CustomerFeedback
import com.example.model.QueueOrder
import com.example.model.ShopSettings
import com.example.model.buildFeedbackUrl
import com.example.model.computeBarberSatisfaction
import com.example.model.formatMoney
import com.example.model.formatQueueCode
import com.example.model.formatReceiptCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun formatCodes_padsSequenceAndNormalizesPrefix() {
        assertEquals("Q001", formatQueueCode("q", 1L))
        assertEquals("HB042", formatQueueCode("hb", 42L))
        assertEquals("Q1234", formatQueueCode("", 1234L))
        assertEquals("HB-0007", formatReceiptCode(7L))
    }

    @Test
    fun formatMoney_formatsCurrencyWithSymbolSpacing() {
        assertEquals("K45.00", formatMoney(45.0, "K"))
        assertEquals("K1,250.50", formatMoney(1250.5, "K"))
        assertEquals("PGK 60.00", formatMoney(60.0, "PGK"))
    }

    @Test
    fun computeBarberSatisfaction_handlesEmptyAndMixedReviews() {
        val emptyStats = computeBarberSatisfaction("b1", emptyList())
        assertEquals(0, emptyStats.reviewCount)
        assertEquals(0.0, emptyStats.avgRating, 0.001)
        assertEquals(0, emptyStats.satisfactionPercent)

        val reviews = listOf(
            CustomerFeedback(id = "r1", barberId = "b1", overallRating = 5L, comment = "Crisp fade!"),
            CustomerFeedback(id = "r2", barberId = "b1", overallRating = 4L, comment = "Great service"),
            CustomerFeedback(id = "r3", barberId = "b1", overallRating = 2L, comment = "Wait was long"),
            CustomerFeedback(id = "r4", barberId = "b2", overallRating = 5L, comment = "Other barber"),
        )
        val stats = computeBarberSatisfaction("b1", reviews)
        assertEquals(3, stats.reviewCount)
        assertEquals(11.0 / 3.0, stats.avgRating, 0.001)
        assertEquals(66, stats.satisfactionPercent)
        assertEquals(2, stats.positiveComments.size)
        assertTrue(stats.positiveComments.all { it.barberId == "b1" && it.overallRating >= 4L })
    }

    @Test
    fun buildFeedbackUrl_supportsDefaultDeepLinkAndCustomBaseUrl() {
        val defaultSettings = ShopSettings(feedbackBaseUrl = "")
        val order = QueueOrder(id = "ord_99", queueNumber = "Q009", feedbackToken = "tok123")

        assertEquals(
            "hausmanbarber://feedback?shop=shop_1&source=shop",
            buildFeedbackUrl(defaultSettings, "shop_1", null),
        )
        assertEquals(
            "hausmanbarber://feedback?shop=shop_1&order=ord_99&token=tok123",
            buildFeedbackUrl(defaultSettings, "shop_1", order),
        )

        val webSettings = ShopSettings(feedbackBaseUrl = "https://feedback.hausmanbarber.com/")
        assertEquals(
            "https://feedback.hausmanbarber.com?shop=shop_1&order=ord_99&token=tok123",
            buildFeedbackUrl(webSettings, "shop_1", order),
        )
    }
}
