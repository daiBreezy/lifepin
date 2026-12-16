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

    val Pin = icon("pin") { solid(PIN) }
    val PinOutline = icon("pinOutline") { line(PIN) }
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
    val Tick = icon("tick") { line("M5 12.5l4.5 4.5L19 7.5", width = 3.2f) }
    val CheckboxToggle = icon("checkboxToggle") {
        line("M8.5 4h7A4.5 4.5 0 0 1 20 8.5v7a4.5 4.5 0 0 1-4.5 4.5h-7A4.5 4.5 0 0 1 4 15.5v-7A4.5 4.5 0 0 1 8.5 4z")
        line("M8.5 12.2l2.5 2.5 4.5-5")
    }
    val Mic = icon("mic") {
        line("M12 3a3 3 0 0 0-3 3v6a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM6 11a6 6 0 0 0 12 0M12 17v4M9 21h6")
    }
    val Widgets = icon("widgets") {
        line("M5 4h5v5H5zM14 4h5v5h-5zM5 13h5v5H5zM14 13h5v5h-5z")
    }
    val UpDown = icon("upDown") { line("M8 9.5l4-4 4 4M8 14.5l4 4 4-4") }
    val Table = icon("table") { line("M5 5h14a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1zM4 10h16M4 14.5h16M12 5v14") }
    val Clip = icon("clip") { line("M19 11.5l-7.2 7.2a4.5 4.5 0 0 1-6.4-6.4l7.6-7.6a3 3 0 0 1 4.3 4.3l-7.6 7.6a1.5 1.5 0 0 1-2.2-2.1l7-7") }
    val Close = icon("close") { line("M6 6l12 12M18 6L6 18") }
    val Plus = icon("plus") { line("M12 5v14M5 12h14") }
    val Share = icon("share") {
        line("M20 5.5a2.5 2.5 0 1 1-5 0a2.5 2.5 0 0 1 5 0zM9 12a2.5 2.5 0 1 1-5 0a2.5 2.5 0 0 1 5 0zM20 18.5a2.5 2.5 0 1 1-5 0a2.5 2.5 0 0 1 5 0zM8.7 10.8l6.6-4M8.7 13.2l6.6 4")
    }
    val ListView = icon("listView") { line("M9 7h11M9 12h11M9 17h11M4.5 7h.01M4.5 12h.01M4.5 17h.01") }
    val More = icon("more") { line("M12 5.5h.01M12 12h.01M12 18.5h.01", width = 3.2f) }
    val Pencil = icon("pencil") { line("M4 20l1-4.5L16 4.5a2.1 2.1 0 0 1 3 3L8 18.5 4 20zM14 6.5l3 3") }
    val Trash = icon("trash") { line("M4.5 6h15M9.5 6V3.5h5V6M6.3 6l1 14.5h9.4l1-14.5M10 10v7M14 10v7") }
}
