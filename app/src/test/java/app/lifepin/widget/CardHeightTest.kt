package app.lifepin.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardHeightTest {
    // HyperOS: 2×2 ที่รายงาน ~142dp กว้าง แสดงจริง ~171dp → การ์ดจัตุรัส 171dp เท่านาฬิกาของระบบ (ไม่ยืดลงไปที่ชื่อ)
    @Test fun hyperOsSquareMatchesClock() =
        assertEquals(142f * HYPEROS_WIDTH_SCALE, cardHeight(142f, 160f, hyperOs = true), 0.5f)

    @Test fun hyperOsWideIsHalfHeight() =
        assertEquals(300f * HYPEROS_WIDTH_SCALE / 2f, cardHeight(300f, 175f, hyperOs = true), 0.5f)

    @Test fun hyperOsTallIsDoubleHeight() =
        assertEquals(142f * HYPEROS_WIDTH_SCALE * 2f, cardHeight(142f, 330f, hyperOs = true), 0.5f)

    @Test fun neverTallerThanCell() =
        assertEquals(120f * HYPEROS_WIDTH_SCALE, cardHeight(142f, 120f, hyperOs = true), 0.5f)

    @Test fun otherLaunchersFillCell() = assertEquals(170f, cardHeight(150f, 170f, hyperOs = false), 0.01f)

    @Test fun detectsXiaomiBrands() {
        assertTrue(isHyperOs("Xiaomi", "Redmi"))
        assertTrue(isHyperOs("Xiaomi", "POCO"))
        assertFalse(isHyperOs("Google", "google"))
        assertFalse(isHyperOs("samsung", "samsung"))
    }
}
