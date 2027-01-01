package com.teago.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 茶品主表 Room 实体，对应表 `tea_items`。
 * 主键 [teaId] 跨端不可变，作为 Obsidian Frontmatter 映射的唯一基准。
 */
@Entity(tableName = "tea_items")
data class TeaItemEntity(
    @PrimaryKey
    @ColumnInfo(name = "tea_id")
    val teaId: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "category")
    val category: String,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "brand")
    val brand: String,
    @ColumnInfo(name = "origin")
    val origin: String,
    @ColumnInfo(name = "harvest_year")
    val harvestYear: Int?,
    @ColumnInfo(name = "standard_code")
    val standardCode: String,
    @ColumnInfo(name = "grade")
    val grade: String,
    @ColumnInfo(name = "purchase_price")
    val purchasePrice: Double?,
    @ColumnInfo(name = "net_weight_g")
    val netWeightG: Double?,
    @ColumnInfo(name = "remaining_weight_g")
    val remainingWeightG: Double?,
    @ColumnInfo(name = "cover_dry_ref")
    val coverDryRef: String?,
    @ColumnInfo(name = "cover_liquor_ref")
    val coverLiquorRef: String?,
    @ColumnInfo(name = "cover_leaf_ref")
    val coverLeafRef: String?,
    @ColumnInfo(name = "packaging_photos_json", defaultValue = "[]")
    val packagingPhotosJson: String = "[]",
    @ColumnInfo(name = "ingredients", defaultValue = "")
    val ingredients: String = "",
    @ColumnInfo(name = "production_license", defaultValue = "")
    val productionLicense: String = "",
    @ColumnInfo(name = "manufacturer", defaultValue = "")
    val manufacturer: String = "",
    @ColumnInfo(name = "manufacturer_address", defaultValue = "")
    val manufacturerAddress: String = "",
    @ColumnInfo(name = "raw_material_date", defaultValue = "")
    val rawMaterialDate: String = "",
    @ColumnInfo(name = "production_date", defaultValue = "")
    val productionDate: String = "",
    @ColumnInfo(name = "shelf_life", defaultValue = "")
    val shelfLife: String = "",
    @ColumnInfo(name = "storage_condition", defaultValue = "")
    val storageCondition: String = "",
    @ColumnInfo(name = "codex_entry_id", defaultValue = "")
    val codexEntryId: String = "",
    @ColumnInfo(name = "codex_entry_name", defaultValue = "")
    val codexEntryName: String = "",
    @ColumnInfo(name = "purchase_channel", defaultValue = "")
    val purchaseChannel: String = "",
    @ColumnInfo(name = "craft_features", defaultValue = "")
    val craftFeatures: String = "",
    @ColumnInfo(name = "latest_gb_score")
    val latestGbScore: Double?,
    @ColumnInfo(name = "latest_personal_score")
    val latestPersonalScore: Int?,
    @ColumnInfo(name = "repurchase_intent")
    val repurchaseIntent: String,
    @ColumnInfo(name = "flavor_tags_json")
    val flavorTagsJson: String,
    @ColumnInfo(name = "created_at")
    val createdAt: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: String,
    @ColumnInfo(name = "is_deleted")
    val isDeleted: Int = 0,
)

/**
 * 品饮评测记录 Room 实体，对应表 `tasting_sessions`（支持一茶多评）。
 */
@Entity(
    tableName = "tasting_sessions",
    foreignKeys = [
        ForeignKey(
            entity = TeaItemEntity::class,
            parentColumns = ["tea_id"],
            childColumns = ["tea_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["tea_id"])],
)
data class TastingSessionEntity(
    @PrimaryKey
    @ColumnInfo(name = "session_id")
    val sessionId: String,
    @ColumnInfo(name = "tea_id")
    val teaId: String,
    @ColumnInfo(name = "tasted_at")
    val tastedAt: String,
    @ColumnInfo(name = "vessel")
    val vessel: String,
    @ColumnInfo(name = "leaf_grams")
    val leafGrams: Double?,
    @ColumnInfo(name = "water_temp_c")
    val waterTempC: Int?,
    @ColumnInfo(name = "volume_ml")
    val volumeMl: Int?,
    @ColumnInfo(name = "score_shape")
    val scoreShape: Int,
    @ColumnInfo(name = "score_liquor_color")
    val scoreLiquorColor: Int,
    @ColumnInfo(name = "score_aroma")
    val scoreAroma: Int,
    @ColumnInfo(name = "score_taste")
    val scoreTaste: Int,
    @ColumnInfo(name = "score_infused_leaf")
    val scoreInfusedLeaf: Int,
    @ColumnInfo(name = "gb_weighted_score")
    val gbWeightedScore: Double,
    @ColumnInfo(name = "personal_score")
    val personalScore: Int,
    @ColumnInfo(name = "endurance")
    val endurance: String,
    @ColumnInfo(name = "aftertaste")
    val aftertaste: String,
    @ColumnInfo(name = "caffeine_level")
    val caffeineLevel: String,
    @ColumnInfo(name = "repurchase_intent")
    val repurchaseIntent: String,
    @ColumnInfo(name = "flavor_tags_json")
    val flavorTagsJson: String,
    @ColumnInfo(name = "notes")
    val notes: String,
    @ColumnInfo(name = "dry_photo_ref")
    val dryPhotoRef: String?,
    @ColumnInfo(name = "liquor_photo_ref")
    val liquorPhotoRef: String?,
    @ColumnInfo(name = "leaf_photo_ref")
    val leafPhotoRef: String?,
    @ColumnInfo(name = "updated_at")
    val updatedAt: String,
    @ColumnInfo(name = "gb_eval_profile", defaultValue = "")
    val gbEvalProfile: String = "",
    @ColumnInfo(name = "gb_factor_selections_json", defaultValue = "")
    val gbFactorSelectionsJson: String = "",
    @ColumnInfo(name = "eval_mode", defaultValue = "GB_STANDARD")
    val evalMode: String = "GB_STANDARD",
    @ColumnInfo(name = "water_type", defaultValue = "")
    val waterType: String = "",
    @ColumnInfo(name = "waking_state", defaultValue = "")
    val wakingState: String = "",
    @ColumnInfo(name = "steep_curve_json", defaultValue = "")
    val steepCurveJson: String = "",
    @ColumnInfo(name = "is_best_brew", defaultValue = "0")
    val isBestBrew: Int = 0,
)

/**
 * 本地压缩图片资产索引 Room 实体，以内容 SHA-256 为主键去重。
 */
@Entity(tableName = "media_assets")
data class MediaAssetEntity(
    @PrimaryKey
    @ColumnInfo(name = "sha256")
    val sha256: String,
    @ColumnInfo(name = "local_path")
    val localPath: String,
    @ColumnInfo(name = "mime_type")
    val mimeType: String,
    @ColumnInfo(name = "width")
    val width: Int,
    @ColumnInfo(name = "height")
    val height: Int,
    @ColumnInfo(name = "byte_size")
    val byteSize: Int,
    @ColumnInfo(name = "created_at")
    val createdAt: String,
)
