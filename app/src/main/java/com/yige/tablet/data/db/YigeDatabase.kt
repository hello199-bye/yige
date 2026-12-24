package com.yige.tablet.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ItemEntity::class, OutfitEntity::class, OutfitItemEntity::class, FigureEntity::class],
    version = 4,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class YigeDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao
    abstract fun outfitDao(): OutfitDao
    abstract fun figureDao(): FigureDao

    companion object {
        /** v2：items 增加自定义衣物照片列（可空，旧数据保持矢量图） */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE items ADD COLUMN imagePath TEXT")
            }
        }

        /** v3：日记人物图从旧版插画占位（figures/figure-a..c.png）切换为陈列页同款人体模型图（looks/look-1..9.png） */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "UPDATE outfits SET figureImage = CASE id " +
                        "WHEN 'a' THEN 'looks/look-1.png' " +
                        "WHEN 'b' THEN 'looks/look-3.png' " +
                        "WHEN 'c' THEN 'looks/look-2.png' " +
                        "ELSE figureImage END " +
                        "WHERE figureImage LIKE 'figures/figure-%'"
                )
            }
        }

        /** v4：items 增加价格列；回填预置单品价格并补上环形陈列用到的 18 件衣橱单品 */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE items ADD COLUMN price REAL NOT NULL DEFAULT 0")
                val now = System.currentTimeMillis()
                Seed.items.forEach { s ->
                    db.execSQL("UPDATE items SET price = ? WHERE id = ? AND price = 0", arrayOf<Any?>(s.price, s.id))
                }
                Seed.lookbookExtras.forEachIndexed { index, s ->
                    db.execSQL(
                        "INSERT OR IGNORE INTO items " +
                            "(id, nameZh, nameEn, category, colorName, swatchHex, imageKey, timesWorn, createdAt, imagePath, price) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NULL, ?)",
                        arrayOf<Any?>(
                            s.id, s.nameZh, s.nameEn, s.category, s.colorName, s.hex, s.imageKey,
                            Seed.timesWorn(s.id), now + Seed.baseItems.size + index, s.price,
                        ),
                    )
                }
            }
        }

        fun build(context: Context): YigeDatabase =
            Room.databaseBuilder(context, YigeDatabase::class.java, "yige.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .fallbackToDestructiveMigration()
                .build()
    }
}
