package app.lifepin.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ItemEntity::class, FolderEntity::class, AttachmentEntity::class],
    version = 3,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        /**
         * v1 → v2: เพิ่มโฟลเดอร์และรูปแนบ และแปลง to-do เดิมให้เป็นบรรทัดช่องติ๊ก
         * (ข้อความ to-do เดิม "ซื้อนม" → "- [ ] ซื้อนม" หรือ "- [x] ..." ถ้าเสร็จแล้ว) ข้อมูลเดิมไม่หาย
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `folder` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `created_at` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `attachment` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`item_id` INTEGER NOT NULL, `file` TEXT NOT NULL, `created_at` INTEGER NOT NULL)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachment_item_id` ON `attachment` (`item_id`)")
                db.execSQL(
                    "UPDATE item SET text = '- [' || CASE WHEN done_at IS NOT NULL THEN 'x' ELSE ' ' END || '] ' || text " +
                        "WHERE type = 'TODO'",
                )
            }
        }

        /** v2 → v3: ปกโน้ต และไอคอน/สีของโฟลเดอร์ (เพิ่มคอลัมน์อย่างเดียว ข้อมูลเดิมไม่เปลี่ยน) */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE item ADD COLUMN `cover` TEXT")
                db.execSQL("ALTER TABLE item ADD COLUMN `cover_x` REAL NOT NULL DEFAULT 50")
                db.execSQL("ALTER TABLE item ADD COLUMN `cover_y` REAL NOT NULL DEFAULT 50")
                db.execSQL("ALTER TABLE item ADD COLUMN `cover_scale` REAL NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE folder ADD COLUMN `icon` TEXT")
                db.execSQL("ALTER TABLE folder ADD COLUMN `color` INTEGER")
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "lifepin.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
            }
    }
}
