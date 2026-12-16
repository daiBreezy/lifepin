package app.lifepin.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** ไอคอนและสีของโฟลเดอร์ ชุดเดียวกับ Prototype */
object FolderIcons {
    private val paths: LinkedHashMap<String, String> = linkedMapOf(
        "folder" to "M3.5 7a2 2 0 0 1 2-2h4l2 2.5h7a2 2 0 0 1 2 2V17a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2V7z",
        "work" to "M4 8h16v11H4zM9 8V5h6v3M4 13h16",
        "home" to "M4 11l8-7 8 7M6 10v10h12V10M10 20v-5h4v5",
        "heart" to "M12 20s-8-5-8-11a4.3 4.3 0 0 1 8-2 4.3 4.3 0 0 1 8 2c0 6-8 11-8 11z",
        "star" to "M12 3.5l2.6 5.4 5.9.8-4.3 4.1 1 5.9-5.2-2.8-5.2 2.8 1-5.9-4.3-4.1 5.9-.8z",
        "bulb" to "M9 18h6M10 21h4M12 3a6 6 0 0 0-3.5 10.9V15h7v-1.1A6 6 0 0 0 12 3z",
        "cart" to "M3 4h2.5l2 11h10.5l2-8H6.5M9.5 19.5h.01M16.5 19.5h.01",
        "book" to "M12 6c-2-1.5-4.5-2-8-2v14c3.5 0 6 .5 8 2 2-1.5 4.5-2 8-2V4c-3.5 0-6 .5-8 2zM12 6v14",
        "plane" to "M3 11l18-7-7 18-3-8z",
        "money" to "M3 7h18v10H3zM12 14.5a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5z",
        "music" to "M9 18V6l10-2v12M9 18a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0zM19 16a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z",
        "flag" to "M6 21V4M6 4h11l-2 4 2 4H6",
        "car" to "M3 16v-4l2-5h14l2 5v4zM3 12h18M6 16v2.5M18 16v2.5",
        "bike" to "M2 16a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M14 16a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M6 16l4-8h5l3 8M9 8h3M10 8l3 8",
        "bus" to "M5 4h14v13H5zM5 11h14M8 17v3M16 17v3",
        "pin" to "M12 21s-7-6.5-7-12a7 7 0 0 1 14 0c0 5.5-7 12-7 12zM9.5 9a2.5 2.5 0 1 0 5.0 0a2.5 2.5 0 1 0 -5.0 0",
        "globe" to "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0M3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18",
        "bag" to "M5 8h14l1 13H4zM9 8V6a3 3 0 0 1 6 0v2",
        "gift" to "M4 10h16v10H4zM3 7h18v3H3zM12 7v13M12 7C9 2 5 6 12 7c7-1 3-5 0 0",
        "card" to "M3 6h18v12H3zM3 10h18M7 15h4",
        "chart" to "M4 20V4M4 20h16M8 17v-5M12 17V8M16 17v-7",
        "calendar" to "M4 6h16v15H4zM4 10h16M8 3v5M16 3v5",
        "clock" to "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0M12 7v5l3.5 2",
        "bell" to "M6 17v-6a6 6 0 0 1 12 0v6l2 2H4zM10 21h4",
        "camera" to "M3 8h4l2-3h6l2 3h4v11H3zM8.5 13a3.5 3.5 0 1 0 7.0 0a3.5 3.5 0 1 0 -7.0 0",
        "image" to "M4 5h16v14H4zM4 17l5-5 4 4 3-3 4 4M14.0 9a1.5 1.5 0 1 0 3.0 0a1.5 1.5 0 1 0 -3.0 0",
        "film" to "M4 5h16v14H4zM8 5v14M16 5v14M4 9.5h4M4 14.5h4M16 9.5h4M16 14.5h4",
        "headphone" to "M4 18v-6a8 8 0 0 1 16 0v6M4 14h4v6H4zM16 14h4v6h-4z",
        "game" to "M7 8h10a5 5 0 0 1 4 8c-1 2-3 1-5-2H8c-2 3-4 4-5 2a5 5 0 0 1 4-8zM8 9.5v3M6.5 11h3M16 11h.01",
        "ball" to "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0M3 12h18M12 3v18M6 5.5c4 3 4 10 0 13M18 5.5c-4 3-4 10 0 13",
        "gym" to "M3 9v6M6 6v12M18 6v12M21 9v6M6 12h12",
        "food" to "M7 3v7a2 2 0 0 0 4 0V3M9 3v18M17 3c-2 0-3 3-3 6s1 4 3 4v8M17 3v10",
        "coffee" to "M5 9h12v6a5 5 0 0 1-5 5h-2a5 5 0 0 1-5-5zM17 11h1a2.5 2.5 0 0 1 0 5h-1M9 3v3M13 3v3",
        "drink" to "M5 4h14l-7 8zM12 12v8M8 20h8",
        "cake" to "M4 20h16v-7H4zM4 16c3 2 5-2 8 0s5-2 8 0M12 13V9M12 4v2",
        "apple" to "M12 8c-2-2-7-2-7 4s4 10 7 8c3 2 7-2 7-8s-5-6-7-4zM12 8c0-3 1-4 3-5",
        "health" to "M9 4h6v5h5v6h-5v5H9v-5H4V9h5z",
        "pill" to "M10.5 20.5a4.95 4.95 0 0 1-7-7l10-10a4.95 4.95 0 0 1 7 7zM8.5 8.5l7 7",
        "school" to "M2 9l10-5 10 5-10 5zM6 11.5V17c3 2.5 9 2.5 12 0v-5.5M22 9v6",
        "pen" to "M4 20l1-4L16 5l3 3L8 19zM13.5 7.5l3 3",
        "doc" to "M6 3h8l5 5v13H6zM14 3v5h5M9 13h7M9 17h7",
        "list" to "M9 6h11M9 12h11M9 18h11M4 6h.01M4 12h.01M4 18h.01",
        "check" to "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0M8 12.5l3 3 5-6",
        "lock" to "M5 11h14v10H5zM8 11V8a4 4 0 0 1 8 0v3M12 15v2",
        "key" to "M3.5 14a4.5 4.5 0 1 0 9.0 0a4.5 4.5 0 1 0 -9.0 0M11.5 11L20 3M16 7l3 3",
        "tool" to "M14 6a5 5 0 0 0-6 6l-5 5 4 4 5-5a5 5 0 0 0 6-6l-3 3-4-4z",
        "gear" to "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0M5 12a7 7 0 1 0 14 0a7 7 0 1 0 -14 0M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M19 5l-2 2M7 17l-2 2",
        "code" to "M8 7l-5 5 5 5M16 7l5 5-5 5M14 4l-4 16",
        "laptop" to "M5 5h14v11H5zM2 19h20",
        "phone" to "M7 3h10v18H7zM11 18h2",
        "mail" to "M3 6h18v12H3zM3 7l9 7 9-7",
        "chat" to "M4 5h16v11H9l-5 4z",
        "people" to "M5.5 8a3.5 3.5 0 1 0 7.0 0a3.5 3.5 0 1 0 -7.0 0M3 20c0-4 3-6 6-6s6 2 6 6M16 5a3 3 0 0 1 0 6M18 14c2 1 3 3 3 6",
        "baby" to "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0M9 10h.01M15 10h.01M8.5 14.5c2 2.5 5 2.5 7 0M12 3c-1 2 0 3 2 3",
        "pet" to "M4 10a2 2 0 1 0 4 0a2 2 0 1 0 -4 0M8 6a2 2 0 1 0 4 0a2 2 0 1 0 -4 0M12 6a2 2 0 1 0 4 0a2 2 0 1 0 -4 0M16 10a2 2 0 1 0 4 0a2 2 0 1 0 -4 0M12 12c-4 0-7 7-3 8 2 .5 4-.5 6 0 4-1 1-8-3-8z",
        "leaf" to "M5 19c-2-9 5-15 15-14 1 10-5 16-13 14M5 19l8-8",
        "sun" to "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M19 5l-2 2M7 17l-2 2",
        "moon" to "M20 14a8 8 0 1 1-10-10 7 7 0 0 0 10 10z",
        "cloud" to "M7 18a4 4 0 0 1 0-8 5.5 5.5 0 0 1 10.5-1A4.5 4.5 0 0 1 17 18z",
        "fire" to "M12 3c1 4 6 6 6 11a6 6 0 0 1-12 0c0-3 2-4 2-6 1 1 2 2 2 3 2-2 2-5 2-8z",
    )

    private val cache = HashMap<String, ImageVector>()

    val keys: List<String> get() = paths.keys.toList()

    fun vector(key: String?): ImageVector {
        val k = if (key != null && key in paths) key else "folder"
        return cache.getOrPut(k) { LpIcons.outline(k, paths.getValue(k)) }
    }

    /** null = สีเน้นของแอป */
    val colors: List<Int?> = listOf(null, 0xFF5AB8FF.toInt(), 0xFFB79CFF.toInt(), 0xFFFFB454.toInt(), 0xFFFF7B74.toInt())

    fun color(value: Int?, accent: Color): Color = value?.let { Color(it) } ?: accent
}
