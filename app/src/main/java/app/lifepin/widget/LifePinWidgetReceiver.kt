package app.lifepin.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/**
 * หน้าเลือก Widget ของ Launcher แสดง 1 ตัวเลือกต่อ 1 receiver จึงมี receiver แยกตามขนาดเริ่มต้น
 * (2×1, 2×2, 4×2, 4×4) ทุกตัวใช้ [LifePinWidget] เดียวกันและปรับขนาดได้อิสระหลังวาง
 * ห้ามเปลี่ยนชื่อคลาส ไม่อย่างนั้น Widget ที่วางไว้แล้วจะหายจากหน้าจอหลัก
 */
class LifePinWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LifePinWidget()
}

class LifePinWidgetReceiver2x2 : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LifePinWidget()
}

class LifePinWidgetReceiver4x2 : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LifePinWidget()
}

class LifePinWidgetReceiver4x4 : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LifePinWidget()
}

/** receiver ทุกขนาด ใช้เช็คว่ามี Widget LifePin อยู่บนหน้าจอหลักหรือไม่ */
val LIFEPIN_WIDGET_RECEIVERS: List<Class<out GlanceAppWidgetReceiver>> = listOf(
    LifePinWidgetReceiver::class.java,
    LifePinWidgetReceiver2x2::class.java,
    LifePinWidgetReceiver4x2::class.java,
    LifePinWidgetReceiver4x4::class.java,
)
