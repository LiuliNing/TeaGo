package com.teago.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.teago.data.local.entity.MediaAssetEntity
import com.teago.data.local.entity.TastingSessionEntity
import com.teago.data.local.entity.TeaItemEntity
import kotlinx.coroutines.flow.Flow

/**
 * 茶品主表 DAO。
 * 严格使用 `@Upsert`（生成 INSERT ... ON CONFLICT DO UPDATE），
 * 严禁在带外键 `ON DELETE CASCADE` 子表的父表上使用 `OnConflictStrategy.REPLACE`，
 * 否则 SQLite 先删后插会触发级联清空已保存的品饮评测记录。
 */
@Dao
interface TeaItemDao {
    @Query("SELECT * FROM tea_items WHERE is_deleted = 0 ORDER BY updated_at DESC")
    fun observeAllActive(): Flow<List<TeaItemEntity>>

    @Query("SELECT * FROM tea_items WHERE tea_id = :teaId LIMIT 1")
    fun observeById(teaId: String): Flow<TeaItemEntity?>

    @Query("SELECT * FROM tea_items WHERE tea_id = :teaId LIMIT 1")
    suspend fun getById(teaId: String): TeaItemEntity?

    @Query("SELECT * FROM tea_items ORDER BY updated_at DESC")
    suspend fun getAllForSync(): List<TeaItemEntity>

    @Upsert
    suspend fun upsert(item: TeaItemEntity)

    @Query("UPDATE tea_items SET status = :status, updated_at = :updatedAt WHERE tea_id = :teaId")
    suspend fun updateStatus(teaId: String, status: String, updatedAt: String)

    @Query("UPDATE tea_items SET repurchase_intent = :intent, updated_at = :updatedAt WHERE tea_id = :teaId")
    suspend fun updateRepurchaseIntent(teaId: String, intent: String, updatedAt: String)

    @Query("UPDATE tea_items SET is_deleted = 1, updated_at = :updatedAt WHERE tea_id = :teaId")
    suspend fun softDelete(teaId: String, updatedAt: String)

    @Query("DELETE FROM tea_items WHERE tea_id LIKE :prefix || '%'")
    suspend fun hardDeleteByIdPrefix(prefix: String)
}

/** 品饮评测记录 DAO（使用 `@Upsert` 原地更新或插入）。 */
@Dao
interface TastingSessionDao {
    @Query("SELECT * FROM tasting_sessions WHERE tea_id = :teaId ORDER BY tasted_at DESC")
    fun observeForTea(teaId: String): Flow<List<TastingSessionEntity>>

    @Query("SELECT * FROM tasting_sessions ORDER BY tasted_at DESC")
    fun observeAll(): Flow<List<TastingSessionEntity>>

    @Query("SELECT * FROM tasting_sessions WHERE tea_id = :teaId ORDER BY tasted_at DESC")
    suspend fun getForTea(teaId: String): List<TastingSessionEntity>

    @Query("SELECT * FROM tasting_sessions WHERE session_id = :sessionId LIMIT 1")
    suspend fun getById(sessionId: String): TastingSessionEntity?

    @Upsert
    suspend fun upsert(session: TastingSessionEntity)

    @Query("DELETE FROM tasting_sessions WHERE session_id = :sessionId")
    suspend fun deleteById(sessionId: String)

    @Query("DELETE FROM tasting_sessions WHERE tea_id = :teaId")
    suspend fun deleteForTea(teaId: String)

    @Query("UPDATE tasting_sessions SET is_best_brew = 0 WHERE tea_id = :teaId AND is_best_brew != 0")
    suspend fun clearBestBrewForTea(teaId: String)
}

/** 媒体资产索引 DAO。 */
@Dao
interface MediaAssetDao {
    @Query("SELECT * FROM media_assets WHERE sha256 = :sha256 LIMIT 1")
    suspend fun getByHash(sha256: String): MediaAssetEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(asset: MediaAssetEntity)
}
