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
    version = 3,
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

        fun build(context: Context): YigeDatabase =
            Room.databaseBuilder(context, YigeDatabase::class.java, "yige.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build()
    }
}
