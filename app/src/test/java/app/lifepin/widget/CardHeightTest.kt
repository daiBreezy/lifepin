package app.lifepin.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardHeightTest {
    // ค่าที่ HyperOS รายงานจริง (วัดจากภาพ v0.2.23): ช่อง 2 แถวรายงานสูง ~171dp ทุกความกว้าง
    // การ์ดต้องสูง 164dp เท่านาฬิกา 2×2 ของระบบ ไม่ว่าจะเป็น 2×2, 3×2 หรือ 4×2
    @Test fun twoRowsMatchSystemClockForEveryWidth() {
        assertEquals(164f, cardHeight(171f, hyperOs = true), 0.5f)
    }

    @Test fun sameInsetForTallerWidgets() =
        assertEquals(350f - 7f, cardHeight(350f, hyperOs = true), 0.01f)

    @Test fun neverTallerThanCell() {
        assertTrue(cardHeight(171f, hyperOs = true) <= 171f)
        assertEquals(30f, cardHeight(30f, hyperOs = true), 0.01f) // ช่องเตี้ยมาก ใช้ความสูงช่อง
        assertEquals(40f, cardHeight(45f, hyperOs = true), 0.01f) // ไม่เตี้ยกว่า 40dp
    }

    @Test fun otherLaunchersFillCell() = assertEquals(170f, cardHeight(170f, hyperOs = false), 0.01f)

    @Test fun detectsXiaomiBrands() {
        assertTrue(isHyperOs("Xiaomi", "Redmi"))
        assertTrue(isHyperOs("Xiaomi", "POCO"))
        assertFalse(isHyperOs("Google", "google"))
        assertFalse(isHyperOs("samsung", "samsung"))
    }
}
