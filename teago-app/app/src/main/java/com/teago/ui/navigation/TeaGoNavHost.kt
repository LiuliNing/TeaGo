package com.teago.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.teago.TeaGoShortcutAction
import com.teago.TeaGoShortcutEvent
import com.teago.data.codex.TeaBeginnerCatalog
import com.teago.data.prefs.TeaPreferenceColors
import com.teago.di.AppContainer
import com.teago.domain.TastingEvalMode
import com.teago.ui.beginner.BeginnerGuideScreen
import com.teago.ui.cabinet.TeaCabinetRoute
import com.teago.ui.cabinet.TeaCabinetViewModel
import com.teago.ui.codex.TeaCodexDetailScreen
import com.teago.ui.codex.TeaCodexScreen
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.detail.TeaDetailRoute
import com.teago.ui.detail.TeaDetailViewModel
import com.teago.ui.form.TeaCardFormRoute
import com.teago.ui.form.TeaCardFormViewModel
import com.teago.ui.form.TeaFormPrefillDraft
import com.teago.ui.identify.QuickIdentifyRoute
import com.teago.ui.identify.QuickIdentifyViewModel
import com.teago.ui.journal.QuickTastingTabScreen
import com.teago.ui.settings.TeaSettingsScreen
import com.teago.ui.sync.TeaGoQrScannerRoute
import com.teago.ui.sync.TeaGoSyncViewModel
import com.teago.ui.tasting.TastingEvalRoute
import com.teago.ui.tasting.TastingEvalViewModel
import com.teago.ui.theme.TeaGoColors

/** 根 Tab 枚举。 */
enum class TeaGoBottomTab(val label: String, val icon: ImageVector) {
    CABINET("茶柜", TeaGoIcons.Cabinet),
    JOURNAL("茶桌", TeaGoIcons.Journal),
    CODEX("茶谱", TeaGoIcons.Codex),
}

/** 从新手泡茶指南带回茶桌功夫泡计时器的参数快照。 */
data class BeginnerDeskBrewPreset(
    val categoryLabel: String,
    val pathLabel: String,
    val targetSec: Int,
    val waterTempText: String,
    val dosageText: String,
    val rinseSummary: String,
    val instanceId: Long = System.nanoTime(),
)

/** 页面路由栈节点。 */
sealed interface TeaGoRoute {
    data class Root(val tab: TeaGoBottomTab = TeaGoBottomTab.CABINET) : TeaGoRoute
    data class TeaDetail(val teaId: String) : TeaGoRoute
    data class TeaForm(
        val teaId: String? = null,
        val prefillCodexId: String? = null,
        val prefillDraft: TeaFormPrefillDraft? = null,
        val autoLaunchCamera: Boolean = false,
        val autoRecognizeAfterCapture: Boolean = false,
        val instanceId: Long = System.nanoTime(),
    ) : TeaGoRoute
    data class QuickIdentify(
        val autoLaunchCamera: Boolean = true,
        val instanceId: Long = System.nanoTime(),
    ) : TeaGoRoute
    data class TastingEval(
        val teaId: String,
        val sessionId: String? = null,
        val initialEvalMode: TastingEvalMode = TastingEvalMode.DAILY,
        val applyCodexOnOpen: Boolean = false,
        val applyAiPresetOnOpen: Boolean = false,
        val applyBestBrewOnOpen: Boolean = false,
        val instanceId: Long = System.nanoTime(),
    ) : TeaGoRoute
    data class CodexDetail(val entryId: String) : TeaGoRoute
    data class QrScanner(val instanceId: Long = System.nanoTime()) : TeaGoRoute
    data class Settings(
        val initialSection: Int = 0,
        val initialAiChannel: Int = 0,
        val instanceId: Long = System.nanoTime(),
    ) : TeaGoRoute
    data class BeginnerGuide(
        val initialTab: Int = 0,
        val initialVesselId: String? = null,
        val instanceId: Long = System.nanoTime(),
    ) : TeaGoRoute
}

@Composable
fun TeaGoNavHost(
    container: AppContainer,
    pendingShortcut: TeaGoShortcutEvent? = null,
    onConsumeShortcut: () -> Unit = {},
) {
    val backStack = remember { mutableStateListOf<TeaGoRoute>(TeaGoRoute.Root()) }
    var pendingDeskPreset by remember { mutableStateOf<BeginnerDeskBrewPreset?>(null) }
    val current = backStack.last()
    val aiSettings by container.aiSettingsStore.settings.collectAsStateWithLifecycle()
    val themeSettings by container.themeStore.settings.collectAsStateWithLifecycle()
    val prefColors = remember { TeaPreferenceColors() }

    LaunchedEffect(pendingShortcut?.id) {
        val shortcut = pendingShortcut ?: return@LaunchedEffect
        val targetRoute = when (shortcut.action) {
            TeaGoShortcutAction.CAPTURE_NEW_TEA -> TeaGoRoute.TeaForm(
                autoLaunchCamera = true,
                autoRecognizeAfterCapture = true,
            )
            TeaGoShortcutAction.QUICK_IDENTIFY_TEA -> TeaGoRoute.QuickIdentify(
                autoLaunchCamera = true,
            )
        }
        backStack.clear()
        backStack.add(TeaGoRoute.Root(TeaGoBottomTab.CABINET))
        backStack.add(targetRoute)
        onConsumeShortcut()
    }

    fun push(route: TeaGoRoute) {
        backStack.add(route)
    }

    fun pop() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    BackHandler(enabled = backStack.size > 1) {
        pop()
    }

    when (current) {
        is TeaGoRoute.Root -> {
            Scaffold(
                containerColor = TeaGoColors.Background,
                bottomBar = {
                    Surface(
                        color = TeaGoColors.SurfaceCard,
                        shadowElevation = 3.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TeaGoBottomTab.entries.forEach { tab ->
                                val selected = current.tab == tab
                                Surface(
                                    color = if (selected) TeaGoColors.PrimaryFixed else Color.Transparent,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.clickable {
                                        backStack[backStack.lastIndex] = TeaGoRoute.Root(tab)
                                    },
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            tint = if (selected) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Text(
                                            text = tab.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (selected) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(bottom = innerPadding.calculateBottomPadding()),
                ) {
                    when (current.tab) {
                        TeaGoBottomTab.CABINET -> {
                            val vm: TeaCabinetViewModel = viewModel(
                                factory = TeaCabinetViewModel.factory(
                                    repository = container.teaRepository,
                                    prefsStore = container.cabinetPrefsStore,
                                ),
                            )
                            TeaCabinetRoute(
                                viewModel = vm,
                                preferenceColors = prefColors,
                                onOpenTeaDetail = { id -> push(TeaGoRoute.TeaDetail(id)) },
                                onOpenAddTea = { push(TeaGoRoute.TeaForm(null)) },
                                onOpenQrSync = { push(TeaGoRoute.QrScanner()) },
                                onOpenAiSettings = { push(TeaGoRoute.Settings(initialSection = 0, initialAiChannel = 0)) },
                                onOpenBeginnerGuide = { push(TeaGoRoute.BeginnerGuide(initialTab = 0)) },
                            )
                        }
                        TeaGoBottomTab.JOURNAL -> {
                            QuickTastingTabScreen(
                                repository = container.teaRepository,
                                preferenceColors = prefColors,
                                incomingPreset = pendingDeskPreset,
                                onConsumePreset = { pendingDeskPreset = null },
                                onStartEval = { id, mode, applyBest ->
                                    push(
                                        TeaGoRoute.TastingEval(
                                            teaId = id,
                                            sessionId = null,
                                            initialEvalMode = mode,
                                            applyBestBrewOnOpen = applyBest,
                                        ),
                                    )
                                },
                                onEditSession = { teaId, sessId ->
                                    push(TeaGoRoute.TastingEval(teaId = teaId, sessionId = sessId))
                                },
                                onOpenTeaDetail = { id -> push(TeaGoRoute.TeaDetail(id)) },
                                onAddTea = { push(TeaGoRoute.TeaForm(null)) },
                                onOpenBeginnerGuide = { push(TeaGoRoute.BeginnerGuide(initialTab = 0)) },
                            )
                        }
                        TeaGoBottomTab.CODEX -> TeaCodexScreen(
                            codexRepository = container.codexRepository,
                            teaRepository = container.teaRepository,
                            aiSettings = aiSettings,
                            aiAdvisorService = container.teaAiAdvisorService,
                            globalChatStore = container.globalChatStore,
                            onOpenAiSettings = { push(TeaGoRoute.Settings(initialSection = 0, initialAiChannel = 1)) },
                            onOpenCodexDetail = { entryId -> push(TeaGoRoute.CodexDetail(entryId)) },
                            onOpenBeginnerGuide = { push(TeaGoRoute.BeginnerGuide(initialTab = 0)) },
                        )
                    }
                }
            }
        }

        is TeaGoRoute.TeaDetail -> {
            val vm: TeaDetailViewModel = viewModel(
                key = "detail_${current.teaId}",
                factory = TeaDetailViewModel.factory(
                    repository = container.teaRepository,
                    photoEncoder = container.photoEncoder,
                    codexRepository = container.codexRepository,
                    aiKnowledgeStore = container.teaAiKnowledgeStore,
                    aiAdvisorService = container.teaAiAdvisorService,
                    teaId = current.teaId,
                ),
            )
            TeaDetailRoute(
                viewModel = vm,
                allCodexTeas = container.codexRepository.allTeas,
                onBack = ::pop,
                onEditTea = { id -> push(TeaGoRoute.TeaForm(id)) },
                onAddTasting = { id, applyCodex ->
                    push(
                        TeaGoRoute.TastingEval(
                            teaId = id,
                            sessionId = null,
                            initialEvalMode = if (applyCodex) TastingEvalMode.GB_STANDARD else TastingEvalMode.DAILY,
                            applyCodexOnOpen = applyCodex,
                        ),
                    )
                },
                onAddTastingWithAi = { id ->
                    push(
                        TeaGoRoute.TastingEval(
                            teaId = id,
                            sessionId = null,
                            initialEvalMode = TastingEvalMode.DAILY,
                            applyAiPresetOnOpen = true,
                        ),
                    )
                },
                onAddTastingWithBestBrew = { id ->
                    push(
                        TeaGoRoute.TastingEval(
                            teaId = id,
                            sessionId = null,
                            initialEvalMode = TastingEvalMode.DAILY,
                            applyBestBrewOnOpen = true,
                        ),
                    )
                },
                onEditTasting = { teaId, sessId -> push(TeaGoRoute.TastingEval(teaId, sessId)) },
                onOpenCodexDetail = { entryId -> push(TeaGoRoute.CodexDetail(entryId)) },
            )
        }

        is TeaGoRoute.TeaForm -> {
            val vm: TeaCardFormViewModel = viewModel(
                key = "form_${current.teaId ?: "new"}_${current.prefillCodexId ?: "none"}_${current.instanceId}",
                factory = TeaCardFormViewModel.factory(
                    repository = container.teaRepository,
                    visionService = container.packagingVisionService,
                    aiSettingsStore = container.aiSettingsStore,
                    photoEncoder = container.photoEncoder,
                    codexRepository = container.codexRepository,
                    teaId = current.teaId,
                    prefillCodexId = current.prefillCodexId,
                    prefillDraft = current.prefillDraft,
                ),
            )
            TeaCardFormRoute(
                viewModel = vm,
                allCodexTeas = container.codexRepository.allTeas,
                autoLaunchCamera = current.autoLaunchCamera,
                autoRecognizeAfterCapture = current.autoRecognizeAfterCapture,
                onBack = ::pop,
                onSaved = { savedId ->
                    pop()
                    if (current.teaId == null) {
                        push(TeaGoRoute.TeaDetail(savedId))
                    }
                },
            )
        }

        is TeaGoRoute.QuickIdentify -> {
            val context = LocalContext.current
            val vm: QuickIdentifyViewModel = viewModel(
                key = "quick_identify_${current.instanceId}",
                factory = QuickIdentifyViewModel.factory(
                    context = context,
                    quickIdentifyService = container.teaQuickIdentifyService,
                    aiSettingsStore = container.aiSettingsStore,
                    photoEncoder = container.photoEncoder,
                    codexRepository = container.codexRepository,
                ),
            )
            QuickIdentifyRoute(
                viewModel = vm,
                autoLaunchCamera = current.autoLaunchCamera,
                onBack = ::pop,
                onOpenCodexDetail = { entryId -> push(TeaGoRoute.CodexDetail(entryId)) },
                onTransferToTeaForm = { draft ->
                    pop()
                    push(TeaGoRoute.TeaForm(prefillDraft = draft))
                },
                onOpenAiSettings = { push(TeaGoRoute.Settings(initialSection = 0, initialAiChannel = 0)) },
            )
        }

        is TeaGoRoute.TastingEval -> {
            val vm: TastingEvalViewModel = viewModel(
                key = "eval_${current.teaId}_${current.sessionId ?: "new"}_${current.initialEvalMode}_${current.applyCodexOnOpen}_${current.applyAiPresetOnOpen}_${current.applyBestBrewOnOpen}_${current.instanceId}",
                factory = TastingEvalViewModel.factory(
                    repository = container.teaRepository,
                    photoEncoder = container.photoEncoder,
                    codexRepository = container.codexRepository,
                    customFlavorsStore = container.customFlavorsStore,
                    teaId = current.teaId,
                    sessionId = current.sessionId,
                    initialEvalMode = current.initialEvalMode,
                    applyCodexOnOpen = current.applyCodexOnOpen,
                    aiKnowledgeStore = container.teaAiKnowledgeStore,
                    applyAiPresetOnOpen = current.applyAiPresetOnOpen,
                    applyBestBrewOnOpen = current.applyBestBrewOnOpen,
                    aiAdvisorService = container.teaAiAdvisorService,
                ),
            )
            TastingEvalRoute(
                viewModel = vm,
                preferenceColors = prefColors,
                onBack = ::pop,
                onOpenVesselGuide = { vessel ->
                    push(
                        TeaGoRoute.BeginnerGuide(
                            initialTab = 0,
                            initialVesselId = TeaBeginnerCatalog.findVesselIdForBrewVessel(vessel),
                        ),
                    )
                },
            )
        }

        is TeaGoRoute.CodexDetail -> {
            TeaCodexDetailScreen(
                entryId = current.entryId,
                codexRepository = container.codexRepository,
                teaRepository = container.teaRepository,
                prefColors = prefColors,
                onBack = ::pop,
                onOpenTeaDetail = { teaId -> push(TeaGoRoute.TeaDetail(teaId)) },
                onCreateTeaFromCodex = { codexId ->
                    push(TeaGoRoute.TeaForm(teaId = null, prefillCodexId = codexId))
                },
            )
        }

        is TeaGoRoute.QrScanner -> {
            val vm: TeaGoSyncViewModel = viewModel(
                key = "qr_sync_${current.instanceId}",
                factory = TeaGoSyncViewModel.factory(container.lanSyncClient),
            )
            TeaGoQrScannerRoute(viewModel = vm, onBack = ::pop)
        }

        is TeaGoRoute.Settings -> {
            TeaSettingsScreen(
                currentSettings = aiSettings,
                themeSettings = themeSettings,
                teaRepository = container.teaRepository,
                initialSection = current.initialSection,
                initialAiChannel = current.initialAiChannel,
                onBack = ::pop,
                onSaveAiSettings = { visionUrl, visionKey, visionModel, chatUrl, chatKey, chatModel, chatPrompt ->
                    container.aiSettingsStore.saveAll(
                        visionBaseUrl = visionUrl,
                        visionApiKey = visionKey,
                        visionModel = visionModel,
                        chatBaseUrl = chatUrl,
                        chatApiKey = chatKey,
                        chatModel = chatModel,
                        chatSystemPrompt = chatPrompt,
                    )
                },
                onUpdateThemeSettings = { persist, transform ->
                    container.themeStore.update(persist = persist, transform = transform)
                },
                onResetThemeDefaults = {
                    container.themeStore.resetDefaults()
                },
            )
        }

        is TeaGoRoute.BeginnerGuide -> {
            BeginnerGuideScreen(
                initialTab = current.initialTab,
                initialVesselId = current.initialVesselId,
                onBack = ::pop,
                onStartBrewOnDesk = { preset ->
                    pendingDeskPreset = preset
                    backStack.clear()
                    backStack.add(TeaGoRoute.Root(TeaGoBottomTab.JOURNAL))
                },
            )
        }
    }
}
