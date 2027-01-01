package com.teago.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.teago.data.local.dao.MediaAssetDao
import com.teago.data.local.dao.TastingSessionDao
import com.teago.data.local.dao.TeaItemDao
import com.teago.data.local.entity.MediaAssetEntity
import com.teago.data.local.entity.TastingSessionEntity
import com.teago.data.local.entity.TeaItemEntity

/**
 * TeaGo 本地 Room 数据库（v6：v1->v2 包装标签；v2->v3 图鉴绑定；v3->v4 审评形态；v4->v5 五因子评审选项 JSON；v5->v6 渠道/工艺特征/双模式/功夫泡参数）。
 */
@Database(
    entities = [
        TeaItemEntity::class,
        TastingSessionEntity::class,
        MediaAssetEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class TeaGoDatabase : RoomDatabase() {
    abstract fun teaItemDao(): TeaItemDao
    abstract fun tastingSessionDao(): TastingSessionDao
    abstract fun mediaAssetDao(): MediaAssetDao

    companion object {
        @Volatile
        private var instance: TeaGoDatabase? = null

        /** v1 -> v2 增量迁移：为 `tea_items` 追加包装图数组与 8 项包装标签字段，保留全部历史茶卡与评测数据。 */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tea_items ADD COLUMN packaging_photos_json TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE tea_items ADD COLUMN ingredients TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tea_items ADD COLUMN production_license TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tea_items ADD COLUMN manufacturer TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tea_items ADD COLUMN manufacturer_address TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tea_items ADD COLUMN raw_material_date TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tea_items ADD COLUMN production_date TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tea_items ADD COLUMN shelf_life TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tea_items ADD COLUMN storage_condition TEXT NOT NULL DEFAULT ''")
            }
        }

        /** v2 -> v3 增量迁移：为 `tea_items` 追加图鉴词条绑定 ID 与名称，保留历史数据。 */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tea_items ADD COLUMN codex_entry_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tea_items ADD COLUMN codex_entry_name TEXT NOT NULL DEFAULT ''")
            }
        }

        /** v3 -> v4 增量迁移：为 `tasting_sessions` 追加国标审评形态 `gb_eval_profile`，保留历史数据。 */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasting_sessions ADD COLUMN gb_eval_profile TEXT NOT NULL DEFAULT ''")
            }
        }

        /** v4 -> v5 增量迁移：为 `tasting_sessions` 追加国标五因子评审选项 JSON `gb_factor_selections_json`。 */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasting_sessions ADD COLUMN gb_factor_selections_json TEXT NOT NULL DEFAULT ''")
            }
        }

        /** v5 -> v6 增量迁移：追加购入渠道/工艺特征、将旧 AVOID 状态迁为 FINISHED+避坑、将历史普洱茶拆出黑茶为 PUERH，并追加品饮双模式与功夫茶参数。 */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tea_items ADD COLUMN purchase_channel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tea_items ADD COLUMN craft_features TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE tea_items SET status = 'FINISHED', repurchase_intent = 'AVOID' WHERE status = 'AVOID'")
                db.execSQL("UPDATE tea_items SET category = 'PUERH' WHERE category = 'DARK' AND (name LIKE '%普洱%' OR standard_code LIKE '%22111%' OR codex_entry_name LIKE '%普洱%')")
                db.execSQL("ALTER TABLE tasting_sessions ADD COLUMN eval_mode TEXT NOT NULL DEFAULT 'GB_STANDARD'")
                db.execSQL("ALTER TABLE tasting_sessions ADD COLUMN water_type TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasting_sessions ADD COLUMN waking_state TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasting_sessions ADD COLUMN steep_curve_json TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasting_sessions ADD COLUMN is_best_brew INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): TeaGoDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TeaGoDatabase::class.java,
                    "teago.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
