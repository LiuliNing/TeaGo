package com.teago

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.teago.data.local.TeaGoDatabase
import com.teago.data.repository.TeaRepository
import com.teago.domain.AftertasteLevel
import com.teago.domain.BrewVessel
import com.teago.domain.CaffeineLevel
import com.teago.domain.EnduranceLevel
import com.teago.domain.GbEvalProfile
import com.teago.domain.GbFactorScores
import com.teago.domain.GbFactorSelection
import com.teago.domain.GbFactorSelectionMap
import com.teago.domain.GbQualityTier
import com.teago.domain.RepurchaseIntent
import com.teago.domain.SteepCurveRecord
import com.teago.domain.TastingEvalMode
import com.teago.domain.TastingSession
import com.teago.domain.TeaCategory
import com.teago.domain.TeaItem
import com.teago.domain.TeaStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TeaRepositoryCascadeTest {

    private lateinit var db: TeaGoDatabase
    private lateinit var repository: TeaRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            TeaGoDatabase::class.java,
        )
            .allowMainThreadQueries()
            .build()
        repository = TeaRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `saveTastingSession preserves session and refreshes home tea scores without cascade deletion`() = runBlocking {
        val teaId = "tea_1798450000000_ab12"
        val drySha = "media:" + "e".repeat(64)
        val pkgSha = "media:" + "f".repeat(64)

        val tea = TeaItem(
            teaId = teaId,
            name = "昔归古树 普洱茶（熟茶）紧压茶",
            category = TeaCategory.DARK,
            status = TeaStatus.DRINKING,
            origin = "云南省临沧市",
            harvestYear = 2018,
            standardCode = "GB/T 22111",
            packagingPhotoRefs = listOf(pkgSha),
            createdAt = "2026-12-28T10:00:00Z",
            updatedAt = "2026-12-28T10:00:00Z",
        )
        repository.saveTea(tea)

        val session = TastingSession(
            sessionId = "sess_1798450001000_cd34",
            teaId = teaId,
            tastedAt = "2026-12-28T11:00:00Z",
            vessel = BrewVessel.GAIWAN,
            leafGrams = 7.0,
            waterTempC = 100,
            volumeMl = 110,
            factorScores = GbFactorScores(88, 90, 86, 92, 85),
            gbWeightedScore = 88.6,
            personalScore = 91,
            endurance = EnduranceLevel.THREE_PLUS,
            aftertaste = AftertasteLevel.NONE,
            caffeineLevel = CaffeineLevel.LOW,
            repurchaseIntent = RepurchaseIntent.MUST_BUY,
            flavorTags = listOf("陈香", "甜香"),
            notes = "汤色红浓透亮，顺滑甜润。",
            dryPhotoRef = drySha,
            liquorPhotoRef = null,
            leafPhotoRef = null,
            updatedAt = "2026-12-28T11:00:00Z",
            gbEvalProfile = GbEvalProfile.COMPRESSED,
            factorSelections = GbFactorSelectionMap(
                taste = GbFactorSelection(
                    tier = GbQualityTier.GRADE_A,
                    selectedTags = listOf("汤感醇滑粘稠"),
                    summary = "甲 · 醇厚饱满·有回味（汤感醇滑粘稠）",
                ),
            ),
        )
        repository.saveTastingSession(session)

        // 验证茶卡列表聚合分值、标签和封面照已立即刷新，且评测记录未被 CASCADE 误删
        val activeTeas = repository.observeActiveTeas().first()
        assertEquals(1, activeTeas.size)
        assertEquals(88.6, activeTeas[0].latestGbScore!!, 0.001)
        assertEquals(91, activeTeas[0].latestPersonalScore)
        assertEquals(drySha, activeTeas[0].coverDryRef)
        assertEquals(listOf("陈香", "甜香"), activeTeas[0].flavorTags)

        val sessionsForTea = repository.observeTastingsForTea(teaId).first()
        assertEquals(1, sessionsForTea.size)
        assertEquals(session.sessionId, sessionsForTea[0].sessionId)
        assertEquals(GbEvalProfile.COMPRESSED, sessionsForTea[0].gbEvalProfile)
        assertEquals(EnduranceLevel.THREE_PLUS, sessionsForTea[0].endurance)
        assertEquals(AftertasteLevel.NONE, sessionsForTea[0].aftertaste)
        assertEquals(GbQualityTier.GRADE_A, sessionsForTea[0].factorSelections.taste.tier)
        assertEquals(listOf("汤感醇滑粘稠"), sessionsForTea[0].factorSelections.taste.selectedTags)

        val allSessions = repository.observeAllTastings().first()
        assertEquals(1, allSessions.size)

        // 验证再次编辑并保存主茶卡时，历史评测记录不会丢失
        repository.saveTea(activeTeas[0].copy(brand = "鼎亿", manufacturer = "双江鼎亿茶业有限公司"))
        val sessionsAfterTeaEdit = repository.observeTastingsForTea(teaId).first()
        assertEquals(1, sessionsAfterTeaEdit.size)
        assertEquals("双江鼎亿茶业有限公司", repository.getTeaById(teaId)?.manufacturer)

        // 验证首页切换四档口碑色标后，未选口碑(UNDECIDED)的评测不覆盖原口碑，明确选择口碑的评测同步写回茶卡
        repository.updateRepurchaseIntent(teaId, RepurchaseIntent.DAILY)
        assertEquals(RepurchaseIntent.DAILY, repository.getTeaById(teaId)?.repurchaseIntent)
        repository.saveTastingSession(
            session.copy(sessionId = "sess_1798450002000_ef56", repurchaseIntent = RepurchaseIntent.UNDECIDED),
        )
        assertEquals(RepurchaseIntent.DAILY, repository.getTeaById(teaId)?.repurchaseIntent)
        repository.saveTastingSession(
            session.copy(sessionId = "sess_1798450003000_gh78", repurchaseIntent = RepurchaseIntent.AVOID),
        )
        assertEquals(RepurchaseIntent.AVOID, repository.getTeaById(teaId)?.repurchaseIntent)
    }

    @Test
    fun `daily tasting never pollutes gb score and best brew stays unique per tea`() = runBlocking {
        val teaId = "tea_daily_best_1"
        repository.saveTea(
            TeaItem(
                teaId = teaId,
                name = "正山小种野茶",
                category = TeaCategory.BLACK,
                status = TeaStatus.DRINKING,
                purchaseChannel = "线上官旗",
                craftFeatures = "春茶 轻烟",
                createdAt = "2027-01-01T08:00:00Z",
                updatedAt = "2027-01-01T08:00:00Z",
            ),
        )

        // 1. 仅记录日常品饮（DAILY）：latestGbScore 必须保持 null
        val dailySess1 = TastingSession(
            sessionId = "sess_daily_1",
            teaId = teaId,
            tastedAt = "2027-01-01T09:00:00Z",
            vessel = BrewVessel.GAIWAN,
            leafGrams = 5.0,
            waterTempC = 92,
            volumeMl = 110,
            factorScores = GbFactorScores(85, 85, 85, 85, 85),
            gbWeightedScore = 0.0,
            personalScore = 90,
            endurance = EnduranceLevel.FIVE_PLUS,
            aftertaste = AftertasteLevel.MEDIUM,
            caffeineLevel = CaffeineLevel.LOW,
            repurchaseIntent = RepurchaseIntent.DAILY,
            flavorTags = listOf("蜜香"),
            notes = "日常顺口",
            dryPhotoRef = null,
            liquorPhotoRef = null,
            leafPhotoRef = null,
            updatedAt = "2027-01-01T09:00:00Z",
            evalMode = TastingEvalMode.DAILY,
            waterType = "山泉水",
            wakingState = "温润泡1次",
            steepCurve = SteepCurveRecord(earlySeconds = "5s/8s", earlyNotes = "蜜甜"),
            isBestBrew = true,
        )
        repository.saveTastingSession(dailySess1)
        assertNull(repository.getTeaById(teaId)?.latestGbScore)
        assertEquals(RepurchaseIntent.DAILY, repository.getTeaById(teaId)?.repurchaseIntent)
        assertTrue(repository.getTastingById("sess_daily_1")?.isBestBrew == true)

        // 2. 新增国标审评：写入真实国标分；随后再记日常品饮，不可覆盖该国标分
        val gbSess = dailySess1.copy(
            sessionId = "sess_gb_1",
            tastedAt = "2027-01-01T10:00:00Z",
            gbWeightedScore = 91.2,
            evalMode = TastingEvalMode.GB_STANDARD,
            isBestBrew = false,
        )
        repository.saveTastingSession(gbSess)
        assertEquals(91.2, repository.getTeaById(teaId)?.latestGbScore!!, 0.001)

        val dailySess2 = dailySess1.copy(
            sessionId = "sess_daily_2",
            tastedAt = "2027-01-01T11:00:00Z",
            gbWeightedScore = 0.0,
            isBestBrew = true,
        )
        repository.saveTastingSession(dailySess2)
        assertEquals(91.2, repository.getTeaById(teaId)?.latestGbScore!!, 0.001)
        // 验证最佳泡法唯一性：sess_daily_1 已被清零，仅 sess_daily_2 为 true
        assertFalse(repository.getTastingById("sess_daily_1")?.isBestBrew == true)
        assertTrue(repository.getTastingById("sess_daily_2")?.isBestBrew == true)
    }

    @Test
    fun `migration 1 to 6 preserves existing v1 tea rows and migrates legacy AVOID status`() {
        val dbName = "teago_migration_test.db"
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.deleteDatabase(dbName)

        // 1. 以 v1 建表语句初始化旧库并写入一条历史数据
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS tea_items (
                                tea_id TEXT NOT NULL PRIMARY KEY,
                                name TEXT NOT NULL,
                                category TEXT NOT NULL,
                                status TEXT NOT NULL,
                                brand TEXT NOT NULL,
                                origin TEXT NOT NULL,
                                harvest_year INTEGER,
                                standard_code TEXT NOT NULL,
                                grade TEXT NOT NULL,
                                purchase_price REAL,
                                net_weight_g REAL,
                                remaining_weight_g REAL,
                                cover_dry_ref TEXT,
                                cover_liquor_ref TEXT,
                                cover_leaf_ref TEXT,
                                latest_gb_score REAL,
                                latest_personal_score INTEGER,
                                repurchase_intent TEXT NOT NULL,
                                flavor_tags_json TEXT NOT NULL,
                                created_at TEXT NOT NULL,
                                updated_at TEXT NOT NULL,
                                is_deleted INTEGER NOT NULL
                            )
                            """.trimIndent(),
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS tasting_sessions (
                                session_id TEXT NOT NULL PRIMARY KEY,
                                tea_id TEXT NOT NULL,
                                tasted_at TEXT NOT NULL,
                                vessel TEXT NOT NULL,
                                leaf_grams REAL,
                                water_temp_c INTEGER,
                                volume_ml INTEGER,
                                score_shape INTEGER NOT NULL,
                                score_liquor_color INTEGER NOT NULL,
                                score_aroma INTEGER NOT NULL,
                                score_taste INTEGER NOT NULL,
                                score_infused_leaf INTEGER NOT NULL,
                                gb_weighted_score REAL NOT NULL,
                                personal_score INTEGER NOT NULL,
                                endurance TEXT NOT NULL,
                                aftertaste TEXT NOT NULL,
                                caffeine_level TEXT NOT NULL,
                                repurchase_intent TEXT NOT NULL,
                                flavor_tags_json TEXT NOT NULL,
                                notes TEXT NOT NULL,
                                dry_photo_ref TEXT,
                                liquor_photo_ref TEXT,
                                leaf_photo_ref TEXT,
                                updated_at TEXT NOT NULL,
                                FOREIGN KEY(tea_id) REFERENCES tea_items(tea_id) ON UPDATE NO ACTION ON DELETE CASCADE
                            )
                            """.trimIndent(),
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_tasting_sessions_tea_id ON tasting_sessions (tea_id)")
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS media_assets (
                                sha256 TEXT NOT NULL PRIMARY KEY,
                                local_path TEXT NOT NULL,
                                mime_type TEXT NOT NULL,
                                width INTEGER NOT NULL,
                                height INTEGER NOT NULL,
                                byte_size INTEGER NOT NULL,
                                created_at TEXT NOT NULL
                            )
                            """.trimIndent(),
                        )
                        db.execSQL(
                            """
                            INSERT INTO tea_items VALUES (
                                'tea_legacy_1', '老白茶', 'WHITE', 'AGING', '品品香', '福鼎', 2020,
                                'GB/T 22291', '特级', 300.0, 350.0, 350.0,
                                NULL, NULL, NULL, 90.0, 92, 'MUST_BUY', '["毫香"]',
                                '2026-01-01T00:00:00Z', '2026-01-01T00:00:00Z', 0
                            )
                            """.trimIndent(),
                        )
                        db.execSQL(
                            """
                            INSERT INTO tea_items VALUES (
                                'tea_legacy_avoid', '踩坑碎银子', 'DARK', 'AVOID', '杂牌', '云南', 2022,
                                '', '', 50.0, 100.0, 100.0,
                                NULL, NULL, NULL, NULL, NULL, 'UNDECIDED', '[]',
                                '2026-01-01T00:00:00Z', '2026-01-01T00:00:00Z', 0
                            )
                            """.trimIndent(),
                        )
                        db.execSQL(
                            """
                            INSERT INTO tea_items VALUES (
                                'tea_legacy_puerh', '7542 普洱生茶', 'DARK', 'AGING', '大益', '勐海', 2021,
                                'GB/T 22111', '', 280.0, 357.0, 357.0,
                                NULL, NULL, NULL, NULL, NULL, 'MUST_BUY', '[]',
                                '2026-01-01T00:00:00Z', '2026-01-01T00:00:00Z', 0
                            )
                            """.trimIndent(),
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build(),
        )
        helper.writableDatabase.close()

        // 2. 用 v6 Room Database + MIGRATION_1_2 .. MIGRATION_5_6 打开并校验旧记录与新列默认值
        val migratedDb = Room.databaseBuilder(context, TeaGoDatabase::class.java, dbName)
            .addMigrations(
                TeaGoDatabase.MIGRATION_1_2,
                TeaGoDatabase.MIGRATION_2_3,
                TeaGoDatabase.MIGRATION_3_4,
                TeaGoDatabase.MIGRATION_4_5,
                TeaGoDatabase.MIGRATION_5_6,
            )
            .allowMainThreadQueries()
            .build()
        try {
            val repo = TeaRepository(migratedDb)
            val legacyTea = runBlocking { repo.getTeaById("tea_legacy_1") }
            assertNotNull(legacyTea)
            assertEquals("老白茶", legacyTea?.name)
            assertTrue(legacyTea?.packagingPhotoRefs?.isEmpty() == true)
            assertEquals("", legacyTea?.manufacturer)
            assertEquals("", legacyTea?.codexEntryId)
            assertEquals("", legacyTea?.purchaseChannel)
            assertEquals("", legacyTea?.craftFeatures)

            val avoidTea = runBlocking { repo.getTeaById("tea_legacy_avoid") }
            assertNotNull(avoidTea)
            assertEquals(TeaStatus.FINISHED, avoidTea?.status)
            assertEquals(RepurchaseIntent.AVOID, avoidTea?.repurchaseIntent)

            val puerhTea = runBlocking { repo.getTeaById("tea_legacy_puerh") }
            assertNotNull(puerhTea)
            assertEquals(TeaCategory.PUERH, puerhTea?.category)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
