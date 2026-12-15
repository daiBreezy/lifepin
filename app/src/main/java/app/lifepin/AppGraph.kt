package app.lifepin

import android.content.Context
import app.lifepin.data.AppDatabase
import app.lifepin.domain.ItemRepository
import app.lifepin.widget.LifePinWidget
import androidx.glance.appwidget.updateAll

/** จุดสร้าง repository ตัวเดียวที่ทุกส่วน (แอป, Widget, Tile) ใช้ร่วมกัน เขียนแล้วรีเฟรช Widget อัตโนมัติ */
object AppGraph {
    @Volatile private var repository: ItemRepository? = null

    fun repository(context: Context): ItemRepository {
        val appContext = context.applicationContext
        return repository ?: synchronized(this) {
            repository ?: ItemRepository(
                dao = AppDatabase.get(appContext).itemDao(),
                onChanged = { LifePinWidget().updateAll(appContext) },
            ).also { repository = it }
        }
    }
}
