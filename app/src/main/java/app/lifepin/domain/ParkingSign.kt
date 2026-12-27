package app.lifepin.domain

/** ชั้นและโซนที่อ่านได้จากป้ายที่จอดรถ ค่าใดอ่านไม่ออกเป็น null */
data class ParkingSpot(val floor: String?, val zone: String?) {
    val isEmpty: Boolean get() = floor == null && zone == null
}

/**
 * แยกเลขชั้น/โซนจากข้อความที่อ่านได้บนป้าย เช่น "B2", "P3", "LEVEL 4", "5F", "ZONE C"
 * รับบรรทัดที่เรียงจากตัวใหญ่ไปตัวเล็ก เพราะเลขชั้นบนป้ายมักเป็นตัวที่ใหญ่ที่สุด
 */
object ParkingSign {
    private const val TOKEN = "[BP]?\\d{1,2}[A-Z]?"

    // คำนำหน้าที่บอกว่าเป็นชั้น (ไทย/อังกฤษ)
    private val thaiFloor = Regex("ชั้น\\s*(?:ที่\\s*)?($TOKEN)")
    private val keywordFloor = Regex("\\b(?:LEVEL|LVL|LV|FLOOR|FLR|FL|L)\\s*[-.:#]?\\s*($TOKEN)\\b")
    private val ordinalFloor = Regex("\\b(\\d{1,2})\\s*(?:ST|ND|RD|TH)?\\s*(?:FLOOR|FL)\\b")
    private val basementWord = Regex("\\bBASEMENT\\s*[-.:#]?\\s*(\\d{1,2})\\b")
    private val basement = Regex("\\b([BP])\\s?-?(\\d{1,2})\\b")
    private val floorF = Regex("\\b(\\d{1,2})\\s?F\\b")
    private val ground = Regex("^(?:G|GF|GROUND(?: FLOOR)?)$")
    private val roof = Regex("\\b(?:ROOF(?:TOP)?|RF)\\b")
    private val bareFloor = Regex("^($TOKEN)$")

    private val thaiZone = Regex("โซน\\s*([A-Z]{1,2}\\d{0,2}|\\d{1,2})")
    private val keywordZone = Regex("\\b(?:ZONE|ZN|AREA)\\s*[-.:#]?\\s*([A-Z]{1,2}\\d{0,2}|\\d{1,2})\\b")
    private val floorDashZone = Regex("\\b[BP]\\d{1,2}\\s*[-/]\\s*([A-Z]\\d{0,2})\\b")
    // ตัวอักษรเดี่ยวบนป้าย ไม่นับ P (สัญลักษณ์ที่จอดรถ) และ I/O ที่มักอ่านผิดจากไอคอน
    private val bareZone = Regex("^([A-HJ-NQ-Z])$")

    fun parse(lines: List<String>): ParkingSpot {
        val clean = lines.map(::normalize).filter { it.isNotEmpty() }
        val floor = clean.firstNotNullOfOrNull(::floorIn) ?: floorIn(clean.joinToString(" "))
        val zone = clean.firstNotNullOfOrNull(::zoneIn) ?: zoneIn(clean.joinToString(" "))
            ?: clean.firstNotNullOfOrNull { bareZone.find(it)?.groupValues?.get(1) }
        return ParkingSpot(floor, zone?.takeIf { it != floor })
    }

    private fun floorIn(line: String): String? {
        thaiFloor.find(line)?.let { return it.groupValues[1] }
        keywordFloor.find(line)?.let { return it.groupValues[1] }
        ordinalFloor.find(line)?.let { return it.groupValues[1] }
        basementWord.find(line)?.let { return "B" + it.groupValues[1] }
        basement.find(line)?.let { return it.groupValues[1] + it.groupValues[2] }
        floorF.find(line)?.let { return it.groupValues[1] }
        if (ground.matches(line)) return "G"
        if (roof.containsMatchIn(line)) return "Roof"
        return bareFloor.find(line)?.groupValues?.get(1)
    }

    private fun zoneIn(line: String): String? =
        (thaiZone.find(line) ?: keywordZone.find(line) ?: floorDashZone.find(line))?.groupValues?.get(1)

    /** ตัวพิมพ์ใหญ่ ช่องว่างเดียว และแก้ O ที่ติดตัวเลขให้เป็น 0 (เช่น B0 อ่านเป็น BO) */
    private fun normalize(line: String): String =
        line.uppercase()
            .replace(Regex("\\s+"), " ")
            .replace(Regex("(?<=\\d)O|O(?=\\d)"), "0")
            .trim()
}
