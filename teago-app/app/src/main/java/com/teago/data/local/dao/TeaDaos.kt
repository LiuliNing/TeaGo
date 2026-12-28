package com.teago.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.teago.data.local.entity.MediaAssetEntity
import com.teago.data.local.entity.TastingSessionEntity
import com.teago.data.local.entity.TeaItemEntity
import kotlinx.coroutines.flow.Flow

/** 茶品主表 DAO。 */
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TeaItemEntity)

    @Query("UPDATE tea_items SET status = :status, updated_at = :updatedAt WHERE tea_id = :teaId")
    suspend fun updateStatus(teaId: String, status: String, updatedAt: String)

    @Query("UPDATE tea_items SET is_deleted = 1, updated_at = :updatedAt WHERE tea_id = :teaId")
    suspend fun softDelete(teaId: String, updatedAt: String)
}

/** 品饮评测记录 DAO。 */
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: TastingSessionEntity)

    @Query("DELETE FROM tasting_sessions WHERE session_id = :sessionId")
    suspend fun deleteById(sessionId: String)

    @Query("DELETE FROM tasting_sessions WHERE tea_id = :teaId")
    suspend fun deleteForTea(teaId: String)
}

/** 媒体资产索引 DAO。 */
@Dao
interface MediaAssetDao {
    @Query("SELECT * FROM media_assets WHERE sha256 = :sha256 LIMIT 1")
    suspend fun getByHash(sha256: String): MediaAssetEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(asset: MediaAssetEntity)
}
