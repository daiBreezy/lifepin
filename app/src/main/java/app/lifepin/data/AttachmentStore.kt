package app.lifepin.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * จัดการไฟล์รูปแนบในพื้นที่ส่วนตัวของแอป ย่อรูปให้ด้านยาวไม่เกิน [MAX_SIDE] พิกเซลแล้วเก็บเป็น JPEG
 * ถ่ายรูปผ่านไฟล์ชั่วคราวใน cache ไม่ต้องขอสิทธิ์กล้อง
 */
class AttachmentStore(context: Context) {
    private val appContext = context.applicationContext
    private val dir = File(appContext.filesDir, "attachments").apply { mkdirs() }
    private val cameraDir = File(appContext.cacheDir, "camera").apply { mkdirs() }

    fun file(name: String): File = File(dir, name)

    fun delete(name: String) {
        file(name).delete()
    }

    /** ไฟล์ชั่วคราวสำหรับกล้อง คืน Uri ที่ส่งให้กล้องเขียนได้ */
    fun newCameraUri(): Uri = newCameraTarget().second

    /** ไฟล์ชั่วคราวสำหรับกล้องในแอป คืนทั้งไฟล์ (ให้ CameraX เขียน) และ Uri ของไฟล์นั้น */
    fun newCameraTarget(): Pair<File, Uri> {
        val f = File(cameraDir, "${UUID.randomUUID()}.jpg")
        return f to FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", f)
    }

    /** นำรูปจาก [source] (แกลเลอรีหรือกล้อง) มาย่อและเก็บ คืนชื่อไฟล์ หรือ null ถ้าอ่านรูปไม่ได้ */
    suspend fun import(source: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = appContext.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0) return@runCatching null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize(maxOf(bounds.outWidth, bounds.outHeight))
            }
            val raw = resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return@runCatching null
            val rotation = resolver.openInputStream(source)?.use { exifRotation(it) } ?: 0
            val scale = MAX_SIDE.toFloat() / maxOf(raw.width, raw.height)
            val matrix = Matrix().apply {
                if (scale < 1f) postScale(scale, scale)
                if (rotation != 0) postRotate(rotation.toFloat())
            }
            val out = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            val name = "${UUID.randomUUID()}.jpg"
            file(name).outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 82, it) }
            cleanCamera(source)
            name
        }.getOrNull()
    }

    /** คัดลอกไฟล์ทั่วไปมาเก็บ ชื่อที่เก็บขึ้นต้นด้วย "file-" เพื่อแยกจากรูป คืน (ชื่อที่เก็บ, ขนาด, ชื่อเดิม) */
    suspend fun importFile(source: Uri): Triple<String, Long, String>? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = appContext.contentResolver
            var name = "file"
            resolver.query(source, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) name = it.getString(0) ?: name
            }
            val ext = name.substringAfterLast('.', "").filter { it.isLetterOrDigit() }.take(8)
            val stored = "file-${UUID.randomUUID()}" + if (ext.isEmpty()) "" else ".$ext"
            resolver.openInputStream(source)!!.use { input -> file(stored).outputStream().use { input.copyTo(it) } }
            Triple(stored, file(stored).length(), name)
        }.getOrNull()
    }

    /** Uri ให้แอปอื่นเปิดไฟล์แนบได้ */
    fun shareUri(name: String): Uri =
        FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file(name))

    /** ลบไฟล์ชั่วคราวของกล้องที่ไม่ได้ใช้ */
    fun discardCamera(source: Uri) = cleanCamera(source)

    private fun cleanCamera(source: Uri) {
        val last = source.lastPathSegment ?: return
        File(cameraDir, last.substringAfterLast('/')).delete()
    }

    private fun exifRotation(stream: java.io.InputStream): Int =
        when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }

    private fun sampleSize(longSide: Int): Int {
        var s = 1
        while (longSide / (s * 2) >= MAX_SIDE) s *= 2
        return s
    }

    companion object {
        const val MAX_SIDE = 1280
    }
}
