package com.teago.di

import android.content.Context
import com.teago.data.ai.TeaAiAdvisorService
import com.teago.data.ai.TeaAiKnowledgeStore
import com.teago.data.ai.TeaAiSettingsStore
import com.teago.data.ai.TeaGlobalChatStore
import com.teago.data.ai.TeaPackagingVisionService
import com.teago.data.ai.TeaQuickIdentifyService
import com.teago.data.codex.TeaCodexRepository
import com.teago.data.local.TeaGoDatabase
import com.teago.data.prefs.TeaCabinetPrefsStore
import com.teago.data.prefs.TeaCustomFlavorsStore
import com.teago.data.prefs.TeaThemeStore
import com.teago.data.repository.TeaRepository
import com.teago.data.sync.TeaGoLanSyncClient
import com.teago.data.update.TeaAppUpdateController
import com.teago.platform.TeaBrewChimePlayer
import com.teago.platform.TeaPhotoEncoder
import com.teago.ui.journal.TeaBrewTimerController

/**
 * TeaGo 轻量手动依赖注入容器。
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: TeaGoDatabase = TeaGoDatabase.getInstance(appContext)
    val teaRepository: TeaRepository = TeaRepository(database)
    val photoEncoder: TeaPhotoEncoder = TeaPhotoEncoder(appContext, database.mediaAssetDao())
    val lanSyncClient: TeaGoLanSyncClient = TeaGoLanSyncClient(teaRepository, photoEncoder)
    val aiSettingsStore: TeaAiSettingsStore = TeaAiSettingsStore(appContext)
    val packagingVisionService: TeaPackagingVisionService =
        TeaPackagingVisionService(appContext, aiSettingsStore)
    val teaQuickIdentifyService: TeaQuickIdentifyService =
        TeaQuickIdentifyService(packagingVisionService)
    val teaAiKnowledgeStore: TeaAiKnowledgeStore = TeaAiKnowledgeStore(appContext)
    val globalChatStore: TeaGlobalChatStore = TeaGlobalChatStore(appContext)
    val teaAiAdvisorService: TeaAiAdvisorService =
        TeaAiAdvisorService(appContext, aiSettingsStore)
    val customFlavorsStore: TeaCustomFlavorsStore = TeaCustomFlavorsStore(appContext)
    val cabinetPrefsStore: TeaCabinetPrefsStore = TeaCabinetPrefsStore(appContext)
    val themeStore: TeaThemeStore = TeaThemeStore(appContext)
    val codexRepository: TeaCodexRepository = TeaCodexRepository(appContext)
    val appUpdateController: TeaAppUpdateController = TeaAppUpdateController(appContext)
    val brewTimerController: TeaBrewTimerController = TeaBrewTimerController()
    val brewChimePlayer: TeaBrewChimePlayer = TeaBrewChimePlayer(appContext)
}
