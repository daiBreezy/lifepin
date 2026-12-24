package app.lifepin.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardHeightTest {
    // ความสูงที่ HyperOS รายงานเท่ากับ Widget ระบบอยู่แล้ว จึงใช้ตรงๆ ทุกขนาด (2×2, 3×2, 4×2 ได้ค่าเดียวกัน)
    @Test fun cardUsesReportedHeight() = assertEquals(164f, cardHeight(164f), 0.01f)

    // HyperOS เผื่อใต้การ์ด 3dp ให้ตำแหน่งตรงกับนาฬิกา ส่วน Launcher อื่นไม่เผื่อ
    @Test fun slotAddsLiftOnHyperOsOnly() {
        assertEquals(164f + HYPEROS_CARD_LIFT_DP, cardSlotHeight(164f, hyperOs = true), 0.01f)
        assertEquals(164f, cardSlotHeight(164f, hyperOs = false), 0.01f)
    }

    @Test fun detectsXiaomiBrands() {
        assertTrue(isHyperOs("Xiaomi", "Redmi"))
        assertTrue(isHyperOs("Xiaomi", "POCO"))
        assertFalse(isHyperOs("Google", "google"))
        assertFalse(isHyperOs("samsung", "samsung"))
    }
}
