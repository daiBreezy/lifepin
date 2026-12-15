package app.lifepin

import android.content.Context
import androidx.glance.appwidget.updateAll
import app.lifepin.data.AppDatabase
import app.lifepin.data.AttachmentStore
import app.lifepin.domain.ItemRepository
import app.lifepin.widget.LifePinWidget

/** จุดสร้างตัวกลางที่ทุกส่วน (แอป, Widget, Tile) ใช้ร่วมกัน เขียนแล้วรีเฟรช Widget อัตโนมัติ */
object AppGraph {
    @Volatile private var repository: ItemRepository? = null
    @Volatile private var attachments: AttachmentStore? = null

    fun attachments(context: Context): AttachmentStore =
        attachments ?: synchronized(this) {
            attachments ?: AttachmentStore(context.applicationContext).also { attachments = it }
        }

    fun repository(context: Context): ItemRepository {
        val appContext = context.applicationContext
        return repository ?: synchronized(this) {
            repository ?: ItemRepository(
                dao = AppDatabase.get(appContext).itemDao(),
                onChanged = { LifePinWidget().updateAll(appContext) },
                deleteFile = { name -> attachments(appContext).delete(name) },
            ).also { repository = it }
        }
    }
}
