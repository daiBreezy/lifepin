package app.lifepin.domain

/** การจัดการช่วงรูปแบบตัวอักษรของบรรทัด (ฟังก์ชันล้วน ทดสอบได้) */
object Styles {
    /** ปรับช่วงเดิมตามการแก้ข้อความจาก [old] เป็น [new] และใส่ [typing] ให้ข้อความที่เพิ่งพิมพ์ */
    fun edit(old: String, new: String, spans: List<Span>, typing: Set<String>): List<Span> {
        if (old == new) return spans
        var p = 0
        while (p < old.length && p < new.length && old[p] == new[p]) p++
        var s = 0
        while (s < old.length - p && s < new.length - p && old[old.length - 1 - s] == new[new.length - 1 - s]) s++
        val oldEnd = old.length - s
        val newEnd = new.length - s
        val delta = new.length - old.length
        fun move(i: Int, isEnd: Boolean): Int = when {
            i < p || (i == p && (isEnd || oldEnd > p)) -> i
            i >= oldEnd -> i + delta
            else -> if (isEnd) p else newEnd
        }
        var out = spans.map { Span(move(it.start, false), move(it.end, true), it.style) }.filter { it.start < it.end }
        if (newEnd > p) {
            // ข้อความใหม่ใช้รูปแบบตามปุ่มที่เปิดอยู่เท่านั้น
            (out.map { it.style }.toSet() + typing).forEach { style ->
                out = if (style in typing) add(out, p, newEnd, style) else remove(out, p, newEnd, style)
            }
        }
        return out
    }

    fun covers(spans: List<Span>, start: Int, end: Int, style: String): Boolean =
        spans.any { it.style == style && it.start <= start && it.end >= end }

    /** รูปแบบที่ตัวอักษรก่อนตำแหน่ง [at] ใช้อยู่ */
    fun at(spans: List<Span>, at: Int): Set<String> =
        spans.filter { it.start < at && it.end >= at }.map { it.style }.toSet()

    fun add(spans: List<Span>, start: Int, end: Int, style: String): List<Span> {
        var a = start
        var b = end
        val rest = spans.filter {
            val join = it.style == style && it.start <= b && it.end >= a
            if (join) {
                a = minOf(a, it.start)
                b = maxOf(b, it.end)
            }
            !join
        }
        return rest + Span(a, b, style)
    }

    fun remove(spans: List<Span>, start: Int, end: Int, style: String): List<Span> =
        spans.flatMap {
            if (it.style != style || it.end <= start || it.start >= end) {
                listOf(it)
            } else {
                listOf(it.copy(end = start), it.copy(start = end)).filter { p -> p.start < p.end }
            }
        }

    /** ส่วน [from, to) ของบรรทัด เลื่อนตำแหน่งให้เริ่มที่ 0 */
    fun slice(spans: List<Span>, from: Int, to: Int): List<Span> =
        spans.mapNotNull {
            val a = maxOf(it.start, from)
            val b = minOf(it.end, to)
            if (a < b) Span(a - from, b - from, it.style) else null
        }
}
