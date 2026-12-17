package app.lifepin.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlatWidgetTest {
    @Test fun flatStripsArePill() {
        assertTrue(isFlatWidget(160f, 40f))   // 2×1 บน Pixel
        assertTrue(isFlatWidget(165f, 70f))   // 2×1 บนช่องกลาง
        assertTrue(isFlatWidget(300f, 120f))  // แถบแบนบน Launcher ที่ช่องสูง
    }

    @Test fun squareAndTallAreNot() {
        assertFalse(isFlatWidget(160f, 160f)) // 2×2
        assertFalse(isFlatWidget(110f, 250f)) // 2×4
        assertFalse(isFlatWidget(320f, 320f)) // 4×4
        assertFalse(isFlatWidget(320f, 200f)) // 4×2 สูง
    }

    @Test fun pillHeightFollowsRatioButNeverExceedsCell() {
        assertEquals(181.6f, flatPillHeight(385f, 200f), 1f)  // ช่องสูง → ใช้ความกว้าง ÷ 2.12
        assertEquals(40f, flatPillHeight(300f, 40f), 0.01f) // ช่องเตี้ยอยู่แล้ว → ใช้ความสูงช่อง
    }
}
