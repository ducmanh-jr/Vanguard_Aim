package com.dayspace.app

import com.dayspace.app.data.usage.ChatGptImportResult
import com.dayspace.app.data.usage.ChatGptShareImporter
import com.dayspace.app.domain.model.CustomGestureLetter
import com.dayspace.app.domain.model.CustomHomeSpace
import com.dayspace.app.domain.model.CustomHomeSpaceCodec
import com.dayspace.app.domain.model.CustomSpacePurpose
import com.dayspace.app.domain.model.MotivationalQuotes
import com.dayspace.app.ui.components.HomeGestureClassifier
import com.dayspace.app.ui.components.RecognizedHomeGesture
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class HomeSpacesTest {

    @Test
    fun classifiesCircleGestureAsO() {
        val circle = (0..24).map { step ->
            val rad = (step / 24.0) * 2.0 * Math.PI
            (200f + 80f * cos(rad).toFloat()) to (200f + 80f * sin(rad).toFloat())
        }
        assertEquals(RecognizedHomeGesture.CIRCLE_O, HomeGestureClassifier.classify(listOf(circle)))
    }

    @Test
    fun classifiesTwoCrossingDiagonalsAsX() {
        val stroke1 = listOf(100f to 100f, 150f to 150f, 220f to 220f)
        val stroke2 = listOf(220f to 100f, 150f to 150f, 100f to 220f)
        assertEquals(RecognizedHomeGesture.CROSS_X, HomeGestureClassifier.classify(listOf(stroke1, stroke2)))
    }

    @Test
    fun has30MotivationalQuotesAndRotatesDailySlots() {
        assertEquals(30, MotivationalQuotes.quotes.size)
        val q0 = MotivationalQuotes.quoteForSlot(dayOfYear = 1, slotIndex = 0)
        val q1 = MotivationalQuotes.quoteForSlot(dayOfYear = 1, slotIndex = 1)
        val q2 = MotivationalQuotes.quoteForSlot(dayOfYear = 1, slotIndex = 2)
        assertEquals(MotivationalQuotes.quotes[3], q0)
        assertEquals(MotivationalQuotes.quotes[4], q1)
        assertEquals(MotivationalQuotes.quotes[5], q2)
    }

    @Test
    fun extractsAndRejectsInvalidChatGptShareLinksCleanly() = runTest {
        assertEquals(
            "https://chatgpt.com/share/abc-123",
            ChatGptShareImporter.extractShareUrl("Xem bài này: https://chatgpt.com/share/abc-123 nhé")
        )
        assertNull(ChatGptShareImporter.extractShareUrl("https://google.com"))
        val rejected = ChatGptShareImporter.tryImportShareLink("https://google.com")
        assertTrue(rejected is ChatGptImportResult.Rejected)
        assertEquals(
            "https://gemini.google.com/share/xyz789",
            ChatGptShareImporter.extractShareUrl("Link: https://gemini.google.com/share/xyz789")
        )
        assertEquals(
            "https://chatgpt.com/s/t_6b1c3883f0408191aaf032d09dc142d3",
            ChatGptShareImporter.extractShareUrl("https://chatgpt.com/s/t_6b1c3883f0408191aaf032d09dc142d3")
        )
    }

    @Test
    fun classifiesLetterLAndCustomLetterPAndSerializesCustomSpaces() {
        val letterL = listOf(
            100f to 100f, 100f to 160f, 100f to 220f, 100f to 280f,
            160f to 280f, 230f to 280f
        )
        assertEquals(RecognizedHomeGesture.LETTER_L, HomeGestureClassifier.classify(listOf(letterL)))

        val letterP = listOf(
            100f to 280f, 100f to 200f, 100f to 120f, 100f to 100f,
            180f to 100f, 220f to 140f, 180f to 190f, 110f to 190f
        )
        assertEquals(
            RecognizedHomeGesture.CUSTOM_P,
            HomeGestureClassifier.classify(listOf(letterP), enabledCustomLetters = setOf(CustomGestureLetter.P))
        )

        val spaces = listOf(
            CustomHomeSpace(100, "Ý tưởng", CustomSpacePurpose.FEED_ONLY, CustomGestureLetter.P)
        )
        val decoded = CustomHomeSpaceCodec.decode(CustomHomeSpaceCodec.encode(spaces))
        assertEquals(spaces, decoded)
    }
}
