package app.squadup.mobile

import app.squadup.mobile.ui.components.AvailabilitySlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testAvailabilitySlotModel() {
        val slot1 = AvailabilitySlot(day = 0, slot = 1)
        val slot2 = AvailabilitySlot(day = 0, slot = 1)

        assertEquals(0, slot1.day)
        assertEquals(1, slot1.slot)
        assertEquals(slot1, slot2)
    }

    @Test
    fun testDeepLinkUriParsing() {
        val uri = "squadup://join/ABC12345"
        val code = uri.substringAfter("join/")

        assertEquals("ABC12345", code)
        assertTrue(code.length == 8)
    }
}
