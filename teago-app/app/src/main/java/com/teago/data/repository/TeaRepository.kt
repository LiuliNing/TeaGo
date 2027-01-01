package com.teago.data.repository

import androidx.room.withTransaction
import com.teago.data.local.TeaGoDatabase
import com.teago.data.local.entity.TastingSessionEntity
import com.teago.data.local.entity.TeaItemEntity
import com.teago.domain.AftertasteLevel
import com.teago.domain.BrewVessel
import com.teago.domain.CaffeineLevel
import com.teago.domain.EnduranceLevel
import com.teago.domain.GbEvalProfile
import com.teago.domain.GbFactorScores
import com.teago.domain.GbFactorSelectionMap
import com.teago.domain.GbScoringEngine
import com.teago.domain.RepurchaseIntent
import com.teago.domain.SteepCurveRecord
import com.teago.domain.TastingEvalMode
import com.teago.domain.TastingSession
import com.teago.domain.TeaCategory
import com.teago.domain.TeaItem
import com.teago.domain.TeaSampleCatalog
import com.teago.domain.TeaStatus
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

/**
 * TeaGo 核心数据仓库：
 * 统一封装茶品主卡与品饮评测的 Room 读写、一茶多评聚合刷新及恢复包事务写入。
 */
class TeaRepository(private val db: TeaGoDatabase) {

    private val teaDao = db.teaItemDao()
    private val sessionDao = db.tastingSessionDao()

    fun observeActiveTeas(): Flow<List<TeaItem>> =
        teaDao.observeAllActive().map { list -> list.map { it.toDomain() } }

    fun observeTeaById(teaId: String): Flow<TeaItem?> =
        teaDao.observeById(teaId).map { it?.toDomain() }

    fun observeTastingsForTea(teaId: String): Flow<List<TastingSession>> =
        sessionDao.observeForTea(teaId).map { list -> list.map { it.toDomain() } }

    fun observeAllTastings(): Flow<List<TastingSession>> =
        sessionDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getTeaById(teaId: String): TeaItem? = teaDao.getById(teaId)?.toDomain()

    suspend fun getTastingById(sessionId: String): TastingSession? =
        sessionDao.getById(sessionId)?.toDomain()

    suspend fun getAllSyncBundle(): List<Pair<TeaItem, List<TastingSession>>> {
        // 局域网同步至 Obsidian 时自动排除内置示例茶，防止演示数据污染正式笔记库
        val teas = teaDao.getAllForSync().filterNot { TeaSampleCatalog.isSampleTeaId(it.teaId) }
        return teas.map { entity ->
            val sessions = sessionDao.getForTea(entity.teaId).map { it.toDomain() }
            entity.toDomain() to sessions
        }
    }

    /** 新增或更新茶卡基础档案；若变更茶类则按新茶类重算历史评测加权分并刷新聚合值。 */
    suspend fun saveTea(item: TeaItem) {
        val now = Instant.now().toString()
        db.withTransaction {
            val existing = teaDao.getById(item.teaId)
            val entity = item.copy(
                createdAt = existing?.createdAt ?: item.createdAt.ifBlank { now },
                updatedAt = now,
            ).toEntity()
            teaDao.upsert(entity)

            // 茶类切换时同步重算已有国标审评的加权分，保持口径一致（日常品饮记录不参与国标算分）
            if (existing != null && existing.category != item.category.name) {
                val oldDefault = GbEvalProfile.defaultFor(TeaCategory.fromCode(existing.category))
                val newDefault = GbEvalProfile.defaultFor(item.category)
                val sessions = sessionDao.getForTea(item.teaId)
                for (sess in sessions) {
                    val domain = sess.toDomain()
                    if (domain.evalMode != TastingEvalMode.GB_STANDARD) continue
                    val activeProfile = when (domain.gbEvalProfile) {
                        null, oldDefault -> newDefault
                        else -> domain.gbEvalProfile
                    }
                    val newWeighted = GbScoringEngine.calculateWeightedScore(activeProfile, domain.factorScores)
                    sessionDao.upsert(
                        sess.copy(
                            gbWeightedScore = newWeighted,
                            gbEvalProfile = if (domain.gbEvalProfile == null || domain.gbEvalProfile == oldDefault) {
                                newDefault.name
                            } else {
                                domain.gbEvalProfile.name
                            },
                            updatedAt = now,
                        ),
                    )
                }
                refreshTeaAggregatesLocked(item.teaId, now)
            }
        }
    }

    suspend fun updateTeaStatus(teaId: String, status: TeaStatus) {
        teaDao.updateStatus(teaId, status.name, Instant.now().toString())
    }

    /** 在首页直选三级喜爱色标，独立于国标加权分，且不被后续评茶记录覆盖。 */
    suspend fun updateRepurchaseIntent(teaId: String, intent: RepurchaseIntent) {
        teaDao.updateRepurchaseIntent(teaId, intent.name, Instant.now().toString())
    }

    suspend fun softDeleteTea(teaId: String) {
        teaDao.softDelete(teaId, Instant.now().toString())
    }

    /** 保存品饮评测并在同一事务内刷新茶卡聚合：日常品饮不污染国标分；明确选择的口碑同步写回茶卡；最佳泡法保持单茶唯一。 */
    suspend fun saveTastingSession(session: TastingSession) {
        val now = Instant.now().toString()
        db.withTransaction {
            if (session.isBestBrew) {
                sessionDao.clearBestBrewForTea(session.teaId)
            }
            sessionDao.upsert(session.copy(updatedAt = now).toEntity())
            refreshTeaAggregatesLocked(
                teaId = session.teaId,
                now = now,
                overrideRepurchaseIntent = session.repurchaseIntent.takeIf { it != RepurchaseIntent.UNDECIDED },
            )
        }
    }

    /** 删除单条评测记录并回退刷新茶卡聚合指标。 */
    suspend fun deleteTastingSession(sessionId: String, teaId: String) {
        val now = Instant.now().toString()
        db.withTransaction {
            sessionDao.deleteById(sessionId)
            refreshTeaAggregatesLocked(teaId, now)
        }
    }

    /**
     * 按 tea_id 事务写入恢复包数据：
     * 仅覆盖恢复包内包含的茶卡及其评测记录，手机本地其他无关茶卡完整保留。
     */
    suspend fun upsertFromRestore(bundles: List<Pair<TeaItem, List<TastingSession>>>) {
        db.withTransaction {
            for ((tea, sessions) in bundles) {
                teaDao.upsert(tea.toEntity())
                sessionDao.deleteForTea(tea.teaId)
                for (sess in sessions) {
                    sessionDao.upsert(sess.toEntity())
                }
            }
        }
    }

    /**
     * 幂等导入内置示例茶包（可选替换已有示例茶，绝不影响用户自建茶卡）。
     */
    suspend fun importSampleBundles(
        bundles: List<TeaSampleCatalog.SampleTeaBundle>,
        replaceExistingSamples: Boolean = false,
    ) {
        db.withTransaction {
            if (replaceExistingSamples) {
                teaDao.hardDeleteByIdPrefix(TeaSampleCatalog.SAMPLE_TEA_ID_PREFIX)
            }
            for (bundle in bundles) {
                sessionDao.deleteForTea(bundle.tea.teaId)
                teaDao.upsert(bundle.tea.toEntity())
                for (sess in bundle.sessions) {
                    sessionDao.upsert(sess.toEntity())
                }
                refreshTeaAggregatesLocked(bundle.tea.teaId, bundle.tea.updatedAt)
            }
        }
    }

    /** 一键无损清空全部内置示例茶及其评测记录，绝不影响用户自建茶卡。 */
    suspend fun clearAllSampleTeas() {
        db.withTransaction {
            teaDao.hardDeleteByIdPrefix(TeaSampleCatalog.SAMPLE_TEA_ID_PREFIX)
        }
    }

    private suspend fun refreshTeaAggregatesLocked(
        teaId: String,
        now: String,
        overrideRepurchaseIntent: RepurchaseIntent? = null,
    ) {
        val tea = teaDao.getById(teaId) ?: return
        val sessions = sessionDao.getForTea(teaId)
        val latest = sessions.firstOrNull()
        val latestGb = sessions.firstOrNull {
            TastingEvalMode.fromCode(it.evalMode) == TastingEvalMode.GB_STANDARD
        }
        val latestTagsJson = sessions.firstOrNull {
            decodeStringList(it.flavorTagsJson).isNotEmpty()
        }?.flavorTagsJson ?: "[]"
        val updated = if (latest != null) {
            tea.copy(
                latestGbScore = latestGb?.gbWeightedScore,
                latestPersonalScore = latest.personalScore,
                repurchaseIntent = overrideRepurchaseIntent?.name ?: tea.repurchaseIntent,
                flavorTagsJson = latestTagsJson,
                coverDryRef = latest.dryPhotoRef ?: tea.coverDryRef,
                coverLiquorRef = latest.liquorPhotoRef ?: tea.coverLiquorRef,
                coverLeafRef = latest.leafPhotoRef ?: tea.coverLeafRef,
                updatedAt = now,
            )
        } else {
            tea.copy(
                latestGbScore = null,
                latestPersonalScore = null,
                repurchaseIntent = overrideRepurchaseIntent?.name ?: tea.repurchaseIntent,
                flavorTagsJson = "[]",
                updatedAt = now,
            )
        }
        teaDao.upsert(updated)
    }

    companion object {
        fun newTeaId(): String =
            "tea_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"

        fun newSessionId(): String =
            "sess_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
    }
}

private fun TeaItemEntity.toDomain(): TeaItem = TeaItem(
    teaId = teaId,
    name = name,
    category = TeaCategory.fromCode(category),
    status = TeaStatus.fromCode(status),
    brand = brand,
    origin = origin,
    harvestYear = harvestYear,
    standardCode = standardCode,
    grade = grade,
    purchasePrice = purchasePrice,
    netWeightG = netWeightG,
    remainingWeightG = remainingWeightG,
    coverDryRef = coverDryRef,
    coverLiquorRef = coverLiquorRef,
    coverLeafRef = coverLeafRef,
    packagingPhotoRefs = decodeStringList(packagingPhotosJson),
    ingredients = ingredients,
    productionLicense = productionLicense,
    manufacturer = manufacturer,
    manufacturerAddress = manufacturerAddress,
    rawMaterialDate = rawMaterialDate,
    productionDate = productionDate,
    shelfLife = shelfLife,
    storageCondition = storageCondition,
    codexEntryId = codexEntryId,
    codexEntryName = codexEntryName,
    purchaseChannel = purchaseChannel,
    craftFeatures = craftFeatures,
    latestGbScore = latestGbScore,
    latestPersonalScore = latestPersonalScore,
    repurchaseIntent = RepurchaseIntent.fromCode(repurchaseIntent),
    flavorTags = decodeStringList(flavorTagsJson),
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted != 0,
)

private fun TeaItem.toEntity(): TeaItemEntity = TeaItemEntity(
    teaId = teaId,
    name = name,
    category = category.name,
    status = status.name,
    brand = brand,
    origin = origin,
    harvestYear = harvestYear,
    standardCode = standardCode,
    grade = grade,
    purchasePrice = purchasePrice,
    netWeightG = netWeightG,
    remainingWeightG = remainingWeightG,
    coverDryRef = coverDryRef,
    coverLiquorRef = coverLiquorRef,
    coverLeafRef = coverLeafRef,
    packagingPhotosJson = encodeStringList(packagingPhotoRefs),
    ingredients = ingredients,
    productionLicense = productionLicense,
    manufacturer = manufacturer,
    manufacturerAddress = manufacturerAddress,
    rawMaterialDate = rawMaterialDate,
    productionDate = productionDate,
    shelfLife = shelfLife,
    storageCondition = storageCondition,
    codexEntryId = codexEntryId,
    codexEntryName = codexEntryName,
    purchaseChannel = purchaseChannel,
    craftFeatures = craftFeatures,
    latestGbScore = latestGbScore,
    latestPersonalScore = latestPersonalScore,
    repurchaseIntent = repurchaseIntent.name,
    flavorTagsJson = encodeStringList(flavorTags),
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = if (isDeleted) 1 else 0,
)

private fun TastingSessionEntity.toDomain(): TastingSession = TastingSession(
    sessionId = sessionId,
    teaId = teaId,
    tastedAt = tastedAt,
    vessel = BrewVessel.fromCode(vessel),
    leafGrams = leafGrams,
    waterTempC = waterTempC,
    volumeMl = volumeMl,
    factorScores = GbFactorScores(
        shape = scoreShape,
        liquorColor = scoreLiquorColor,
        aroma = scoreAroma,
        taste = scoreTaste,
        infusedLeaf = scoreInfusedLeaf,
    ),
    gbWeightedScore = gbWeightedScore,
    personalScore = personalScore,
    endurance = EnduranceLevel.fromCode(endurance),
    aftertaste = AftertasteLevel.fromCode(aftertaste),
    caffeineLevel = CaffeineLevel.fromCode(caffeineLevel),
    repurchaseIntent = RepurchaseIntent.fromCode(repurchaseIntent),
    flavorTags = decodeStringList(flavorTagsJson),
    notes = notes,
    dryPhotoRef = dryPhotoRef,
    liquorPhotoRef = liquorPhotoRef,
    leafPhotoRef = leafPhotoRef,
    updatedAt = updatedAt,
    gbEvalProfile = GbEvalProfile.fromCode(gbEvalProfile),
    factorSelections = GbFactorSelectionMap.decodeJson(gbFactorSelectionsJson),
    evalMode = TastingEvalMode.fromCode(evalMode),
    waterType = waterType,
    wakingState = wakingState,
    steepCurve = SteepCurveRecord.decodeJson(steepCurveJson),
    isBestBrew = isBestBrew != 0,
)

private fun TastingSession.toEntity(): TastingSessionEntity = TastingSessionEntity(
    sessionId = sessionId,
    teaId = teaId,
    tastedAt = tastedAt,
    vessel = vessel.name,
    leafGrams = leafGrams,
    waterTempC = waterTempC,
    volumeMl = volumeMl,
    scoreShape = factorScores.shape,
    scoreLiquorColor = factorScores.liquorColor,
    scoreAroma = factorScores.aroma,
    scoreTaste = factorScores.taste,
    scoreInfusedLeaf = factorScores.infusedLeaf,
    gbWeightedScore = gbWeightedScore,
    personalScore = personalScore,
    endurance = endurance.name,
    aftertaste = aftertaste.name,
    caffeineLevel = caffeineLevel.name,
    repurchaseIntent = repurchaseIntent.name,
    flavorTagsJson = encodeStringList(flavorTags),
    notes = notes,
    dryPhotoRef = dryPhotoRef,
    liquorPhotoRef = liquorPhotoRef,
    leafPhotoRef = leafPhotoRef,
    updatedAt = updatedAt,
    gbEvalProfile = gbEvalProfile?.name ?: "",
    gbFactorSelectionsJson = factorSelections.encodeJson(),
    evalMode = evalMode.name,
    waterType = waterType,
    wakingState = wakingState,
    steepCurveJson = steepCurve.encodeJson(),
    isBestBrew = if (isBestBrew) 1 else 0,
)

private fun decodeStringList(json: String): List<String> = runCatching {
    val arr = JSONArray(json)
    buildList(arr.length()) {
        for (i in 0 until arr.length()) {
            val s = arr.optString(i).trim()
            if (s.isNotEmpty()) add(s)
        }
    }
}.getOrDefault(emptyList())

private fun encodeStringList(list: List<String>): String =
    JSONArray(list).toString()
