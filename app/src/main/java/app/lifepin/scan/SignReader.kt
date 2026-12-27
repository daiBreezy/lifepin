package app.lifepin.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/** ข้อความที่อ่านได้จากรูป [lines] เรียงจากตัวใหญ่ไปตัวเล็ก [raw] คือข้อความทั้งหมดตามลำดับบนป้าย */
data class SignText(val lines: List<String>, val raw: String)

/**
 * อ่านตัวอักษรบนรูปด้วย ML Kit Text Recognition (โมเดลอักษรละตินที่ติดมากับแอป ทำงานในเครื่อง ไม่ต้องใช้เน็ต)
 * อ่านตัวเลขและอักษรอังกฤษได้ แต่ไม่อ่านอักษรไทย
 */
class SignReader(context: Context) {
    private val appContext = context.applicationContext
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    /** คืน null ถ้าเปิดรูปไม่ได้หรืออ่านไม่สำเร็จ */
    suspend fun read(uri: Uri): SignText? {
        val bitmap = withContext(Dispatchers.IO) { runCatching { load(uri) }.getOrNull() } ?: return null
        return suspendCancellableCoroutine { cont ->
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { text ->
                    val lines = text.textBlocks
                        .flatMap { it.lines }
                        .sortedByDescending { it.boundingBox?.height() ?: 0 }
                        .map { it.text.trim() }
                        .filter { it.isNotEmpty() }
                    if (cont.isActive) cont.resume(SignText(lines, text.text.trim()))
                }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }
    }

    /** ย่อรูปให้ด้านยาวไม่เกิน [MAX_SIDE] และหมุนตาม EXIF ก่อนส่งให้ตัวอ่าน */
    private fun load(uri: Uri): Bitmap? {
        val resolver = appContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val longSide = maxOf(bounds.outWidth, bounds.outHeight)
        if (longSide <= 0) return null
        var sample = 1
        while (longSide / (sample * 2) >= MAX_SIDE) sample *= 2
        val raw = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val rotation = resolver.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } ?: 0
        if (rotation == 0) return raw
        return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(rotation.toFloat()) }, true)
    }

    private companion object {
        const val MAX_SIDE = 2048
    }
}
