package com.teago.data.sync

import com.teago.domain.AftertasteLevel
import com.teago.domain.BrewVessel
import com.teago.domain.CaffeineLevel
import com.teago.domain.EnduranceLevel
import com.teago.domain.GbEvalProfile
import com.teago.domain.GbFactorScores
import com.teago.domain.GbFactorSelectionMap
import com.teago.domain.RepurchaseIntent
import com.teago.domain.SteepCurveRecord
import com.teago.domain.TastingEvalMode
import com.teago.domain.TastingSession
import com.teago.domain.TeaCategory
import com.teago.domain.TeaItem
import com.teago.domain.TeaStatus
import org.json.JSONArray
import org.json.JSONObject

/** 二维码扫码识别分流结果，对齐 docs/contracts/v0.1-sync-contract.md。 */
sealed interface QrPayload {
    val token: String
    val candidateBaseUrls: List<String>
    val expiresAt: String

    data class PushSession(
        val sessionId: String,
        override val token: String,
        override val candidateBaseUrls: List<String>,
        override val expiresAt: String,
    ) : QrPayload

    data class RestoreBundle(
        val bundleId: String,
        override val token: String,
        override val candidateBaseUrls: List<String>,
        override val expiresAt: String,
    ) : QrPayload
}

data class RestoreTeaPreview(
    val teaId: String,
    val name: String,
    val category: TeaCategory,
    val status: TeaStatus,
)

data class RestoreManifest(
    val bundleId: String,
    val vaultName: String,
    val createdAt: String,
    val teaCount: Int,
    val tastingCount: Int,
    val mediaCount: Int,
    val teaPreviews: List<RestoreTeaPreview>,
)

data class CommitResult(
    val committed: Boolean,
    val createdNotes: Int,
    val updatedNotes: Int,
    val skippedDeleted: Int,
    val syncedTastingCount: Int,
)

/**
 * 跨端 JSON 序列化与二维码载荷解析器。
 */
object SyncJsonMapper {

    fun parseQrPayload(raw: String): QrPayload? = runCatching {
        val obj = JSONObject(raw.trim())
        val type = obj.optString("type")
        val token = obj.optString("token")
        val expiresAt = obj.optString("expiresAt")
        val urls = jsonArrayToStrings(obj.optJSONArray("candidateBaseUrls"))
        if (token.isBlank() || urls.isEmpty()) return@runCatching null

        when (type) {
            "teago-push-session" -> {
                val sid = obj.optString("sessionId")
                if (sid.isBlank()) null else QrPayload.PushSession(sid, token, urls, expiresAt)
            }
            "teago-restore-bundle" -> {
                val bid = obj.optString("bundleId")
                if (bid.isBlank()) null else QrPayload.RestoreBundle(bid, token, urls, expiresAt)
            }
            else -> null
        }
    }.getOrNull()

    fun encodeCommitBody(bundles: List<Pair<TeaItem, List<TastingSession>>>): String {
        val teasArr = JSONArray()
        for ((tea, sessions) in bundles) {
            teasArr.put(encodeTeaItem(tea, sessions))
        }
        return JSONObject().put("teas", teasArr).toString()
    }

    fun encodeTeaItem(tea: TeaItem, sessions: List<TastingSession>): JSONObject {
        val obj = JSONObject()
            .put("teaId", tea.teaId)
            .put("name", tea.name)
            .put("category", tea.category.name)
            .put("status", tea.status.name)
            .put("brand", tea.brand)
            .put("origin", tea.origin)
            .put("harvestYear", tea.harvestYear ?: JSONObject.NULL)
            .put("standardCode", tea.standardCode)
            .put("grade", tea.grade)
            .put("purchasePrice", tea.purchasePrice ?: JSONObject.NULL)
            .put("netWeightG", tea.netWeightG ?: JSONObject.NULL)
            .put("remainingWeightG", tea.remainingWeightG ?: JSONObject.NULL)
            .put("coverDryRef", tea.coverDryRef ?: JSONObject.NULL)
            .put("coverLiquorRef", tea.coverLiquorRef ?: JSONObject.NULL)
            .put("coverLeafRef", tea.coverLeafRef ?: JSONObject.NULL)
            .put("packagingPhotoRefs", JSONArray(tea.packagingPhotoRefs))
            .put("ingredients", tea.ingredients)
            .put("productionLicense", tea.productionLicense)
            .put("manufacturer", tea.manufacturer)
            .put("manufacturerAddress", tea.manufacturerAddress)
            .put("rawMaterialDate", tea.rawMaterialDate)
            .put("productionDate", tea.productionDate)
            .put("shelfLife", tea.shelfLife)
            .put("storageCondition", tea.storageCondition)
            .put("codexEntryId", tea.codexEntryId)
            .put("codexEntryName", tea.codexEntryName)
            .put("purchaseChannel", tea.purchaseChannel)
            .put("craftFeatures", tea.craftFeatures)
            .put("latestGbScore", tea.latestGbScore ?: JSONObject.NULL)
            .put("latestPersonalScore", tea.latestPersonalScore ?: JSONObject.NULL)
            .put("repurchaseIntent", tea.repurchaseIntent.name)
            .put("flavorTags", JSONArray(tea.flavorTags))
            .put("createdAt", tea.createdAt)
            .put("updatedAt", tea.updatedAt)
            .put("isDeleted", tea.isDeleted)

        val sessArr = JSONArray()
        for (s in sessions) {
            sessArr.put(encodeSession(s))
        }
        obj.put("tastings", sessArr)
        return obj
    }

    private fun encodeSession(s: TastingSession): JSONObject = JSONObject()
        .put("sessionId", s.sessionId)
        .put("tastedAt", s.tastedAt)
        .put("vessel", s.vessel.name)
        .put("leafGrams", s.leafGrams ?: JSONObject.NULL)
        .put("waterTempC", s.waterTempC ?: JSONObject.NULL)
        .put("volumeMl", s.volumeMl ?: JSONObject.NULL)
        .put("scoreShape", s.factorScores.shape)
        .put("scoreLiquorColor", s.factorScores.liquorColor)
        .put("scoreAroma", s.factorScores.aroma)
        .put("scoreTaste", s.factorScores.taste)
        .put("scoreInfusedLeaf", s.factorScores.infusedLeaf)
        .put("gbWeightedScore", s.gbWeightedScore)
        .put("personalScore", s.personalScore)
        .put("endurance", s.endurance.name)
        .put("aftertaste", s.aftertaste.name)
        .put("caffeineLevel", s.caffeineLevel.name)
        .put("repurchaseIntent", if (s.repurchaseIntent == RepurchaseIntent.UNDECIDED) RepurchaseIntent.NEUTRAL.name else s.repurchaseIntent.name)
        .put("flavorTags", JSONArray(s.flavorTags))
        .put("notes", s.notes)
        .put("dryPhotoRef", s.dryPhotoRef ?: JSONObject.NULL)
        .put("liquorPhotoRef", s.liquorPhotoRef ?: JSONObject.NULL)
        .put("leafPhotoRef", s.leafPhotoRef ?: JSONObject.NULL)
        .put("updatedAt", s.updatedAt)
        .apply {
            s.gbEvalProfile?.let { put("gbEvalProfile", it.name) }
            val selJson = s.factorSelections.encodeJson()
            if (selJson.isNotEmpty()) {
                put("factorSelections", JSONObject(selJson))
            }
            put("evalMode", s.evalMode.name)
            if (s.waterType.isNotBlank()) put("waterType", s.waterType)
            if (s.wakingState.isNotBlank()) put("wakingState", s.wakingState)
            val curveJson = s.steepCurve.encodeJson()
            if (curveJson.isNotEmpty()) put("steepCurve", JSONObject(curveJson))
            if (s.isBestBrew) put("isBestBrew", true)
        }

    fun parseRestoreManifest(json: String): RestoreManifest {
        val obj = JSONObject(json)
        val previewsArr = obj.optJSONArray("teaPreviews") ?: JSONArray()
        val previews = buildList(previewsArr.length()) {
            for (i in 0 until previewsArr.length()) {
                val p = previewsArr.optJSONObject(i) ?: continue
                add(
                    RestoreTeaPreview(
                        teaId = p.optString("teaId"),
                        name = p.optString("name"),
                        category = TeaCategory.fromCode(p.optString("category")),
                        status = TeaStatus.fromCode(p.optString("status")),
                    ),
                )
            }
        }
        return RestoreManifest(
            bundleId = obj.optString("bundleId"),
            vaultName = obj.optString("vaultName"),
            createdAt = obj.optString("createdAt"),
            teaCount = obj.optInt("teaCount"),
            tastingCount = obj.optInt("tastingCount"),
            mediaCount = obj.optInt("mediaCount"),
            teaPreviews = previews,
        )
    }

    fun parseRestorePayload(json: String): Pair<List<Pair<TeaItem, List<TastingSession>>>, List<String>> {
        val obj = JSONObject(json)
        val teasArr = obj.optJSONArray("teas") ?: JSONArray()
        val bundles = buildList(teasArr.length()) {
            for (i in 0 until teasArr.length()) {
                val tObj = teasArr.optJSONObject(i) ?: continue
                add(decodeTeaBundle(tObj))
            }
        }
        val mediaRefs = jsonArrayToStrings(obj.optJSONArray("mediaRefs"))
        return bundles to mediaRefs
    }

    fun parseCommitResult(json: String): CommitResult {
        val obj = JSONObject(json)
        return CommitResult(
            committed = obj.optBoolean("committed", true),
            createdNotes = obj.optInt("createdNotes"),
            updatedNotes = obj.optInt("updatedNotes"),
            skippedDeleted = obj.optInt("skippedDeleted"),
            syncedTastingCount = obj.optInt("syncedTastingCount"),
        )
    }

    private fun decodeTeaBundle(obj: JSONObject): Pair<TeaItem, List<TastingSession>> {
        val teaId = obj.getString("teaId")
        val rawStatus = obj.optString("status")
        val parsedStatus = TeaStatus.fromCode(rawStatus)
        val rawIntent = RepurchaseIntent.fromCode(obj.optString("repurchaseIntent"))
        val resolvedIntent = if (rawStatus == "AVOID" && rawIntent == RepurchaseIntent.UNDECIDED) {
            RepurchaseIntent.AVOID
        } else {
            rawIntent
        }
        val tea = TeaItem(
            teaId = teaId,
            name = obj.optString("name"),
            category = TeaCategory.fromCode(obj.optString("category")),
            status = parsedStatus,
            brand = obj.optString("brand"),
            origin = obj.optString("origin"),
            harvestYear = obj.optNullableInt("harvestYear"),
            standardCode = obj.optString("standardCode"),
            grade = obj.optString("grade"),
            purchasePrice = obj.optNullableDouble("purchasePrice"),
            netWeightG = obj.optNullableDouble("netWeightG"),
            remainingWeightG = obj.optNullableDouble("remainingWeightG"),
            coverDryRef = obj.optNullableString("coverDryRef"),
            coverLiquorRef = obj.optNullableString("coverLiquorRef"),
            coverLeafRef = obj.optNullableString("coverLeafRef"),
            packagingPhotoRefs = jsonArrayToStrings(obj.optJSONArray("packagingPhotoRefs")),
            ingredients = obj.optString("ingredients"),
            productionLicense = obj.optString("productionLicense"),
            manufacturer = obj.optString("manufacturer"),
            manufacturerAddress = obj.optString("manufacturerAddress"),
            rawMaterialDate = obj.optString("rawMaterialDate"),
            productionDate = obj.optString("productionDate"),
            shelfLife = obj.optString("shelfLife"),
            storageCondition = obj.optString("storageCondition"),
            codexEntryId = obj.optString("codexEntryId"),
            codexEntryName = obj.optString("codexEntryName"),
            purchaseChannel = obj.optString("purchaseChannel"),
            craftFeatures = obj.optString("craftFeatures"),
            latestGbScore = obj.optNullableDouble("latestGbScore"),
            latestPersonalScore = obj.optNullableInt("latestPersonalScore"),
            repurchaseIntent = resolvedIntent,
            flavorTags = jsonArrayToStrings(obj.optJSONArray("flavorTags")),
            createdAt = obj.optString("createdAt"),
            updatedAt = obj.optString("updatedAt"),
            isDeleted = obj.optBoolean("isDeleted", false),
        )
        val tastingsArr = obj.optJSONArray("tastings") ?: JSONArray()
        val sessions = buildList(tastingsArr.length()) {
            for (i in 0 until tastingsArr.length()) {
                val s = tastingsArr.optJSONObject(i) ?: continue
                add(
                    TastingSession(
                        sessionId = s.getString("sessionId"),
                        teaId = teaId,
                        tastedAt = s.optString("tastedAt"),
                        vessel = BrewVessel.fromCode(s.optString("vessel")),
                        leafGrams = s.optNullableDouble("leafGrams"),
                        waterTempC = s.optNullableInt("waterTempC"),
                        volumeMl = s.optNullableInt("volumeMl"),
                        factorScores = GbFactorScores(
                            shape = s.optInt("scoreShape", 85),
                            liquorColor = s.optInt("scoreLiquorColor", 85),
                            aroma = s.optInt("scoreAroma", 85),
                            taste = s.optInt("scoreTaste", 85),
                            infusedLeaf = s.optInt("scoreInfusedLeaf", 85),
                        ),
                        gbWeightedScore = s.optDouble("gbWeightedScore", 85.0),
                        personalScore = s.optInt("personalScore", 85),
                        endurance = EnduranceLevel.fromCode(s.optString("endurance")),
                        aftertaste = AftertasteLevel.fromCode(s.optString("aftertaste")),
                        caffeineLevel = CaffeineLevel.fromCode(s.optString("caffeineLevel")),
                        repurchaseIntent = RepurchaseIntent.fromCode(s.optString("repurchaseIntent")),
                        flavorTags = jsonArrayToStrings(s.optJSONArray("flavorTags")),
                        notes = s.optString("notes"),
                        dryPhotoRef = s.optNullableString("dryPhotoRef"),
                        liquorPhotoRef = s.optNullableString("liquorPhotoRef"),
                        leafPhotoRef = s.optNullableString("leafPhotoRef"),
                        updatedAt = s.optString("updatedAt"),
                        gbEvalProfile = GbEvalProfile.fromCode(s.optNullableString("gbEvalProfile")),
                        factorSelections = s.optJSONObject("factorSelections")
                            ?.toString()
                            ?.let(GbFactorSelectionMap::decodeJson)
                            ?: GbFactorSelectionMap(),
                        evalMode = TastingEvalMode.fromCode(s.optNullableString("evalMode")),
                        waterType = s.optString("waterType"),
                        wakingState = s.optString("wakingState"),
                        steepCurve = SteepCurveRecord.decodeJson(s.optJSONObject("steepCurve")?.toString()),
                        isBestBrew = s.optBoolean("isBestBrew", false),
                    ),
                )
            }
        }
        return tea to sessions
    }

    private fun jsonArrayToStrings(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotEmpty()) add(s)
            }
        }
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (isNull(key) || !has(key)) null else optInt(key)

    private fun JSONObject.optNullableDouble(key: String): Double? =
        if (isNull(key) || !has(key)) null else optDouble(key)
}
