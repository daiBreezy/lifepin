package app.lifepin.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** ไอคอนเส้นบางชุดเดียวกับ Prototype วาดจาก path (ไม่พึ่งไลบรารีไอคอน) ย้อมสีด้วย tint ของ Icon */
object LpIcons {
    private fun icon(name: String, build: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(build).build()

    private fun ImageVector.Builder.line(d: String, width: Float = 1.8f) {
        addPath(
            PathParser().parsePathString(d).toNodes(),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }

    private fun ImageVector.Builder.solid(d: String) {
        addPath(PathParser().parsePathString(d).toNodes(), fill = SolidColor(Color.Black))
    }

    fun outline(name: String, d: String): ImageVector = icon(name) { line(d) }

    private const val PIN = "M16 9V4h1c.55 0 1-.45 1-1s-.45-1-1-1H7c-.55 0-1 .45-1 1s.45 1 1 1h1v5c0 1.66-1.34 3-3 3v2h5.97v7l1 1 1-1v-7H19v-2c-1.66 0-3-1.34-3-3z"

    // Prototype ย่อหมุดเหลือ 82% รอบกึ่งกลาง
    private fun ImageVector.Builder.scaledPin(draw: ImageVector.Builder.() -> Unit) {
        addGroup(scaleX = .82f, scaleY = .82f, translationX = 2.16f, translationY = 1.75f)
        draw()
        clearGroup()
    }

    val Pin = icon("pin") { scaledPin { solid(PIN) } }
    val PinOutline = icon("pinOutline") { scaledPin { line(PIN, width = 2.2f) } }
    val Archive = icon("archive") {
        line("M4 7l1.4-2.4A1 1 0 0 1 6.3 4h11.4a1 1 0 0 1 .9.6L20 7M4 7h16v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7zM9.5 12h5")
    }
    val Camera = icon("camera") {
        line("M4 8a2 2 0 0 1 2-2h1.6l1.2-2h6.4l1.2 2H18a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V8z")
        line("M15.6 13a3.6 3.6 0 1 1-7.2 0a3.6 3.6 0 0 1 7.2 0z")
    }
    val Image = icon("image") {
        line("M6 4.5h12a2.5 2.5 0 0 1 2.5 2.5v10a2.5 2.5 0 0 1-2.5 2.5H6A2.5 2.5 0 0 1 3.5 17V7A2.5 2.5 0 0 1 6 4.5z")
        solid("M9 8.3a1.7 1.7 0 1 1 0 3.4a1.7 1.7 0 0 1 0-3.4z")
        line("M4 17l5-4.5 3.5 3L15.5 13 20 17")
    }
    val Home = icon("home") { line("M4 11l8-7 8 7v8a1 1 0 0 1-1 1h-4v-6H9v6H5a1 1 0 0 1-1-1v-8z") }
    val Gear = icon("gear") {
        line("M15 12a3 3 0 1 1-6 0a3 3 0 0 1 6 0z")
        line("M12 3v2.5M12 18.5V21M3 12h2.5M18.5 12H21M5.6 5.6l1.8 1.8M16.6 16.6l1.8 1.8M18.4 5.6l-1.8 1.8M7.4 16.6l-1.8 1.8")
    }
    val Folder = icon("folder") {
        line("M3.5 7a2 2 0 0 1 2-2h4l2 2.5h7a2 2 0 0 1 2 2V17a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2V7z")
    }
    val Back = icon("back") { line("M15 5l-7 7 7 7") }
    val Chevron = icon("chevron") { line("M9 5l7 7-7 7") }
    val Tick = icon("tick") { line("M5 12.5l4.5 4.5L19 7.5", width = 3.4f) }
    val CheckboxToggle = icon("checkboxToggle") {
        line("M8.5 4h7A4.5 4.5 0 0 1 20 8.5v7a4.5 4.5 0 0 1-4.5 4.5h-7A4.5 4.5 0 0 1 4 15.5v-7A4.5 4.5 0 0 1 8.5 4z")
        line("M8.5 12.2l2.5 2.5 4.5-5")
    }
    val Mic = icon("mic") {
        solid("M12,14c1.66,0 3,-1.34 3,-3V5c0,-1.66 -1.34,-3 -3,-3S9,3.34 9,5v6c0,1.66 1.34,3 3,3zM17.3,11c0,3 -2.54,5.1 -5.3,5.1S6.7,14 6.7,11H5c0,3.41 2.72,6.23 6,6.72V21h2v-3.28c3.28,-0.48 6,-3.3 6,-6.72h-1.7z")
    }
    val Widgets = icon("widgets") {
        line("M6 4h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM15 4h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM6 13h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2zM15 13h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2z")
    }
    val UpDown = icon("upDown") { line("M8 10l4-4 4 4M8 14l4 4 4-4") }
    val Table = icon("table") { line("M7 4h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3zM4 10h16M4 15h16M12 10v10") }
    val Clip = icon("clip") { line("M20 11.5l-8.2 8.2a5 5 0 0 1-7.1-7.1l8.6-8.6a3.4 3.4 0 0 1 4.8 4.8l-8.4 8.4a1.7 1.7 0 0 1-2.4-2.4l7.7-7.7") }
    val Close = icon("close") { line("M6 6l12 12M18 6L6 18") }
    val Plus = icon("plus") { line("M12 5v14M5 12h14") }
    val Share = icon("share") {
        line("M20.6 5.5a2.6 2.6 0 1 1-5.2 0a2.6 2.6 0 0 1 5.2 0zM8.6 12a2.6 2.6 0 1 1-5.2 0a2.6 2.6 0 0 1 5.2 0zM20.6 18.5a2.6 2.6 0 1 1-5.2 0a2.6 2.6 0 0 1 5.2 0zM8.4 10.8l7.2-4M8.4 13.2l7.2 4")
    }
    val ListView = icon("listView") {
        line("M9 7h11M9 12h11M9 17h11")
        line("M4.5 7h.01M4.5 12h.01M4.5 17h.01", width = 3f)
    }
    val More = icon("more") {
        solid("M13.8 5.5a1.8 1.8 0 1 1-3.6 0a1.8 1.8 0 0 1 3.6 0zM13.8 12a1.8 1.8 0 1 1-3.6 0a1.8 1.8 0 0 1 3.6 0zM13.8 18.5a1.8 1.8 0 1 1-3.6 0a1.8 1.8 0 0 1 3.6 0z")
    }
    val Pencil = icon("pencil") { line("M4 20l1-4.5L16 4.5a2.1 2.1 0 0 1 3 3L8 18.5 4 20zM14 6.5l3 3") }
    val Trash = icon("trash") { line("M4.5 6h15M9.5 6V3.5h5V6M6.3 6l1 14.5h9.4l1-14.5M10 10v7M14 10v7") }
}
