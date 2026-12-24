package app.lifepin.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetSizeTest {
    // ขนาดโดยประมาณของช่อง launcher ทั่วไป: 2 ช่อง ≈ 110dp, 4 ช่อง ≈ 250dp
    @Test fun size2x2_showsOne() = assertEquals(1, widgetItemCount(110f, 110f))
    @Test fun size4x2_showsTwo() = assertEquals(2, widgetItemCount(250f, 110f))
    @Test fun size2x4_showsThree() = assertEquals(3, widgetItemCount(110f, 250f))
    @Test fun size4x4_showsThree() = assertEquals(3, widgetItemCount(250f, 250f))

    // ขนาดจริงที่ Launcher ช่องใหญ่ (เช่น HyperOS) รายงาน หลังผู้ใช้ขยาย Widget ที่วางเป็น 2×1 ไว้
    @Test fun resizedToSquare_isCardNotPill() {
        assertEquals(false, isFlatWidget(170f, 180f))
        assertEquals(1, widgetItemCount(170f, 180f))
    }
    @Test fun resizedToTall_showsThree() = assertEquals(3, widgetItemCount(170f, 380f))
}
