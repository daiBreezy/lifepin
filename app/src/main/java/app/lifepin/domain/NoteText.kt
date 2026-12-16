package app.lifepin.domain

/** ช่วงตัวอักษรที่จัดรูปแบบ [style] = b, i, u, s หรือ c1..c5 (สีลำดับที่) */
data class Span(val start: Int, val end: Int, val style: String)

/**
 * บรรทัดหนึ่งของโน้ต [checked] = null คือข้อความธรรมดา, true/false คือช่องติ๊ก (เสร็จ/ยังไม่เสร็จ)
 * เก็บลง DB เป็นข้อความเดียว บรรทัดช่องติ๊กขึ้นต้นด้วย "- [ ] " หรือ "- [x] "
 * รูปแบบตัวอักษรและขนาดต่อท้ายบรรทัดหลังอักขระคั่น U+0002, ตารางขึ้นต้นด้วย U+0003, ไฟล์แนบด้วย U+0004
 */
data class NoteLine(
    val text: String,
    val checked: Boolean? = null,
    val bullet: Boolean = false,
    /** ชื่อไฟล์รูป ถ้าบรรทัดนี้เป็นรูป */
    val image: String? = null,
    val spans: List<Span> = emptyList(),
    /** ขนาด s / n / l / h ว่าง = ค่าเริ่มต้นตามตำแหน่ง */
    val size: Char? = null,
    val table: List<List<String>>? = null,
    val file: FileRef? = null,
) {
    /** บรรทัดที่เป็นก้อน (รูป ตาราง ไฟล์) ไม่ใช่ข้อความ */
    val isBlock: Boolean get() = image != null || table != null || file != null
}

data class FileRef(val stored: String, val size: Long, val name: String)

object NoteText {
    private const val OPEN = "- [ ] "
    private const val DONE = "- [x] "
    private const val BULLET = "• "
    private val IMAGE = Regex("^!\\[]\\(([A-Za-z0-9._-]+)\\)$")

    fun parse(raw: String): List<NoteLine> =
        if (raw.isEmpty()) {
            emptyList()
        } else {
            raw.split('\n').map(::parseLine)
        }

    private const val STYLE = '\u0002'
    private const val TABLE = '\u0003'
    private const val FILE = '\u0004'
    private const val ROW = "\u001e"
    private const val CELL = "\u001f"

    private fun parseLine(full: String): NoteLine {
        if (full.startsWith(TABLE)) {
            return NoteLine("", table = full.drop(1).split(ROW).map { it.split(CELL) })
        }
        if (full.startsWith(FILE)) {
            val part = full.drop(1).split('|', limit = 3)
            if (part.size == 3) return NoteLine("", file = FileRef(part[0], part[1].toLongOrNull() ?: 0, part[2]))
        }
        val line = full.substringBefore(STYLE)
        val meta = full.substringAfter(STYLE, "")
        var size: Char? = null
        val spans = mutableListOf<Span>()
        meta.split(',').filter { it.isNotEmpty() }.forEach { m ->
            if (m.startsWith("z=")) {
                size = m.last()
            } else {
                val style = m.substringBefore(':')
                val range = m.substringAfter(':').split('-').mapNotNull { it.toIntOrNull() }
                if (range.size == 2) spans += Span(range[0], range[1], style)
            }
        }
        return body(line).copy(spans = spans, size = size)
    }

    private fun body(line: String): NoteLine =
                when {
                    line.startsWith(OPEN) -> NoteLine(line.removePrefix(OPEN), false)
                    line.startsWith(DONE) -> NoteLine(line.removePrefix(DONE), true)
                    line.startsWith(BULLET) -> NoteLine(line.removePrefix(BULLET), bullet = true)
                    else -> IMAGE.find(line)?.let { NoteLine("", image = it.groupValues[1]) } ?: NoteLine(line)
                }

    fun serialize(lines: List<NoteLine>): String =
        lines.joinToString("\n") { l ->
            val meta = (listOfNotNull(l.size?.let { "z=$it" }) + l.spans.map { "${it.style}:${it.start}-${it.end}" })
                .joinToString(",")
            val body = when {
                l.table != null -> TABLE + l.table.joinToString(ROW) { row -> row.joinToString(CELL) { it.replace('\n', ' ') } }
                l.file != null -> "$FILE${l.file.stored}|${l.file.size}|${l.file.name.replace('\n', ' ')}"
                l.image != null -> "![](${l.image})"
                l.checked == false -> OPEN + l.text
                l.checked == true -> DONE + l.text
                l.bullet -> BULLET + l.text
                else -> l.text
            }
            if (meta.isEmpty() || l.isBlock) body else "$body$STYLE$meta"
        }

    /** ตัดบรรทัดว่างท้ายโน้ตออก เพื่อให้เก็บเฉพาะเนื้อหาจริง */
    fun normalize(raw: String): String {
        val lines = parse(raw).toMutableList()
        while (lines.isNotEmpty() && lines.last() == NoteLine(lines.last().text) && lines.last().text.isBlank()) {
            lines.removeAt(lines.lastIndex)
        }
        return serialize(lines)
    }

    /** หัวข้อ = ข้อความของบรรทัดแรกที่ไม่ว่าง */
    fun title(raw: String): String =
        parse(raw).firstOrNull { it.text.isNotBlank() }?.text?.trim().orEmpty()

    /** เป็น to-do เมื่อบรรทัดแรกเป็นช่องติ๊ก */
    fun isTodo(raw: String): Boolean = parse(raw).firstOrNull()?.checked != null

    fun isDone(raw: String): Boolean = parse(raw).firstOrNull()?.checked == true

    fun isBlank(raw: String): Boolean = parse(raw).none { l ->
        l.text.isNotBlank() || l.file != null || l.table?.any { row -> row.any { it.isNotBlank() } } == true
    }

    /** (ติ๊กแล้ว, ทั้งหมด) ถ้ามีช่องติ๊กตั้งแต่ 2 ช่อง ไม่งั้น null */
    fun progress(raw: String): Pair<Int, Int>? {
        val checks = parse(raw).filter { it.checked != null }
        return if (checks.size >= 2) checks.count { it.checked == true } to checks.size else null
    }

    /** ข้อความสำหรับแชร์ออกนอกแอป ช่องติ๊กเป็น ☐ / ☑ */
    fun share(raw: String): String =
        parse(raw).filter { it.image == null && it.file == null }.joinToString("\n") { l ->
            when {
                l.table != null -> l.table.filter { row -> row.any { it.isNotBlank() } }.joinToString("\n") { it.joinToString(" | ") }
                l.checked == false -> "☐ " + l.text
                l.checked == true -> "☑ " + l.text
                l.bullet -> BULLET + l.text
                else -> l.text
            }
        }.trim()

    /** สลับการติ๊กของบรรทัดแรก (ถ้าบรรทัดแรกเป็นช่องติ๊ก) */
    fun toggleFirst(raw: String): String {
        val lines = parse(raw).toMutableList()
        val first = lines.firstOrNull() ?: return raw
        val checked = first.checked ?: return raw
        lines[0] = first.copy(checked = !checked)
        return serialize(lines)
    }
}
