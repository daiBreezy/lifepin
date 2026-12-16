package app.lifepin.domain

/**
 * บรรทัดหนึ่งของโน้ต [checked] = null คือข้อความธรรมดา, true/false คือช่องติ๊ก (เสร็จ/ยังไม่เสร็จ)
 * เก็บลง DB เป็นข้อความเดียว บรรทัดช่องติ๊กขึ้นต้นด้วย "- [ ] " หรือ "- [x] "
 */
data class NoteLine(
    val text: String,
    val checked: Boolean? = null,
    val bullet: Boolean = false,
    /** ชื่อไฟล์รูป ถ้าบรรทัดนี้เป็นรูป */
    val image: String? = null,
)

object NoteText {
    private const val OPEN = "- [ ] "
    private const val DONE = "- [x] "
    private const val BULLET = "• "
    private val IMAGE = Regex("^!\\[]\\(([A-Za-z0-9._-]+)\\)$")

    fun parse(raw: String): List<NoteLine> =
        if (raw.isEmpty()) {
            emptyList()
        } else {
            raw.split('\n').map { line ->
                when {
                    line.startsWith(OPEN) -> NoteLine(line.removePrefix(OPEN), false)
                    line.startsWith(DONE) -> NoteLine(line.removePrefix(DONE), true)
                    line.startsWith(BULLET) -> NoteLine(line.removePrefix(BULLET), bullet = true)
                    else -> IMAGE.find(line)?.let { NoteLine("", image = it.groupValues[1]) } ?: NoteLine(line)
                }
            }
        }

    fun serialize(lines: List<NoteLine>): String =
        lines.joinToString("\n") { l ->
            when {
                l.image != null -> "![](${l.image})"
                l.checked == false -> OPEN + l.text
                l.checked == true -> DONE + l.text
                l.bullet -> BULLET + l.text
                else -> l.text
            }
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

    fun isBlank(raw: String): Boolean = parse(raw).none { it.text.isNotBlank() }

    /** (ติ๊กแล้ว, ทั้งหมด) ถ้ามีช่องติ๊กตั้งแต่ 2 ช่อง ไม่งั้น null */
    fun progress(raw: String): Pair<Int, Int>? {
        val checks = parse(raw).filter { it.checked != null }
        return if (checks.size >= 2) checks.count { it.checked == true } to checks.size else null
    }

    /** ข้อความสำหรับแชร์ออกนอกแอป ช่องติ๊กเป็น ☐ / ☑ */
    fun share(raw: String): String =
        parse(raw).filter { it.image == null }.joinToString("\n") { l ->
            when {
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
