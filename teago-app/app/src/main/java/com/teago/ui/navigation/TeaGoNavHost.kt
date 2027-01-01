package com.teago.ui.navigation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.teago.TeaGoShortcutAction
import com.teago.TeaGoShortcutEvent
import com.teago.data.ai.TeaAiQuickCard
import com.teago.data.codex.CodexTeaEntry
import com.teago.data.codex.TeaBeginnerCatalog
import com.teago.data.codex.TeaCodexMatcher
import com.teago.data.prefs.TeaPreferenceColors
import com.teago.data.update.TeaApkInstaller
import com.teago.di.AppContainer
import com.teago.domain.BrewPlanSource
import com.teago.domain.DeskBrewEvalDraft
import com.teago.domain.TastingEvalMode
import com.teago.domain.TastingSession
import com.teago.domain.TeaBrewPlanBuilder
import com.teago.domain.TeaItem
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
import com.teago.ui.theme.TeaGoTypographyTokens
import com.teago.ui.update.TeaUpdateDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
        val deskBrewDraft: DeskBrewEvalDraft? = null,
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

private data class TeaDeskLoadBundle(
    val tea: TeaItem?,
    val bestBrew: TastingSession?,
    val codex: CodexTeaEntry?,
    val aiCard: TeaAiQuickCard?,
)

@Composable
fun TeaGoNavHost(
    container: AppContainer,
    pendingShortcut: TeaGoShortcutEvent? = null,
    onConsumeShortcut: () -> Unit = {},
) {
    val backStack = remember { mutableStateListOf<TeaGoRoute>(TeaGoRoute.Root()) }
    val current = backStack.last()
    val aiSettings by container.aiSettingsStore.settings.collectAsStateWithLifecycle()
    val themeSettings by container.themeStore.settings.collectAsStateWithLifecycle()
    val updateState by container.appUpdateController.uiState.collectAsStateWithLifecycle()
    val timerState by container.brewTimerController.state.collectAsStateWithLifecycle()
    val brewSoundEnabled by container.brewChimePlayer.soundEnabled.collectAsStateWithLifecycle()
    val prefColors = remember { TeaPreferenceColors() }
    val rootContext = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        container.appUpdateController.checkOnAppLaunch()
    }

    LaunchedEffect(timerState.finishedEventId) {
        if (timerState.finishedEventId > 0L) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            container.brewChimePlayer.playBrewFinishedChime()
            val currentRoute = backStack.lastOrNull()
            val onDeskTab = (currentRoute as? TeaGoRoute.Root)?.tab == TeaGoBottomTab.JOURNAL
            if (!onDeskTab) {
                Toast.makeText(
                    rootContext,
                    timerState.finishedMessage ?: "出汤时间到，请及时出汤",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    fun openDeskWithTea(teaId: String, preferredSource: BrewPlanSource? = null) {
        scope.launch {
            val bundle = withContext(Dispatchers.IO) {
                val tea = container.teaRepository.getTeaById(teaId)
                if (tea == null) {
                    TeaDeskLoadBundle(null, null, null, null)
                } else {
                    val sessions = container.teaRepository.observeTastingsForTea(teaId).first()
                    val best = sessions.firstOrNull { it.isBestBrew }
                    val codex = TeaCodexMatcher.resolveForTea(tea, container.codexRepository.allTeas)
                    val aiCard = container.teaAiKnowledgeStore.load(teaId).quickCard
                    TeaDeskLoadBundle(tea, best, codex, aiCard)
                }
            }
            val loadedTea = bundle.tea ?: return@launch
            val plan = TeaBrewPlanBuilder.buildForTea(
                tea = loadedTea,
                bestBrewSession = bundle.bestBrew,
                codexEntry = bundle.codex,
                aiQuickCard = bundle.aiCard,
                preferredSource = preferredSource,
            )
            container.brewTimerController.loadPlan(plan)
            backStack.clear()
            backStack.add(TeaGoRoute.Root(TeaGoBottomTab.JOURNAL))
        }
    }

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
                                val showTimerBadge = tab == TeaGoBottomTab.JOURNAL &&
                                    !selected &&
                                    (timerState.isRunning || timerState.isFinished)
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tab.label,
                                                tint = if (selected) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            if (showTimerBadge) {
                                                Surface(
                                                    color = if (timerState.isFinished) TeaGoColors.Secondary else TeaGoColors.PrimaryContainer,
                                                    shape = RoundedCornerShape(50),
                                                ) {
                                                    Text(
                                                        text = if (timerState.isFinished) "出汤" else formatNavCountdown(timerState.remainingSec),
                                                        style = TeaGoTypographyTokens.MonoTabular,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                    )
                                                }
                                            }
                                        }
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
                                hasAppUpdate = updateState.hasAvailableUpdate,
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
                                codexRepository = container.codexRepository,
                                aiKnowledgeStore = container.teaAiKnowledgeStore,
                                timerController = container.brewTimerController,
                                preferenceColors = prefColors,
                                soundEnabled = brewSoundEnabled,
                                onToggleSound = { container.brewChimePlayer.toggleSoundEnabled() },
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
                                onStartEvalWithDraft = { draft ->
                                    push(
                                        TeaGoRoute.TastingEval(
                                            teaId = draft.teaId,
                                            sessionId = null,
                                            initialEvalMode = TastingEvalMode.DAILY,
                                            deskBrewDraft = draft,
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
                onBrewOnDesk = { id, source ->
                    openDeskWithTea(id, preferredSource = source)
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
                    deskBrewDraft = current.deskBrewDraft,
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
                onBrewTimerFinished = { container.brewChimePlayer.playBrewFinishedChime() },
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
                updateState = updateState,
                initialSection = current.initialSection,
                initialAiChannel = current.initialAiChannel,
                onBack = ::pop,
                onCheckAppUpdate = container.appUpdateController::checkManually,
                onOpenUpdateDialog = container.appUpdateController::openUpdateDialog,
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
                    container.brewTimerController.loadPlan(
                        TeaBrewPlanBuilder.fromBeginnerPreset(
                            categoryLabel = preset.categoryLabel,
                            pathLabel = preset.pathLabel,
                            targetSec = preset.targetSec,
                            waterTempText = preset.waterTempText,
                            dosageText = preset.dosageText,
                            rinseSummary = preset.rinseSummary,
                        ),
                    )
                    backStack.clear()
                    backStack.add(TeaGoRoute.Root(TeaGoBottomTab.JOURNAL))
                },
            )
        }
    }

    if (updateState.showDialog && updateState.availableManifest != null) {
        TeaUpdateDialog(
            state = updateState,
            onStartDownload = container.appUpdateController::startDownload,
            onCancelDownload = container.appUpdateController::cancelDownload,
            onInstallReadyApk = {
                val started = container.appUpdateController.refreshInstallPermissionAndInstall()
                if (!started) {
                    Toast.makeText(rootContext, "请先授予「安装未知应用」权限", Toast.LENGTH_SHORT).show()
                }
            },
            onOpenUnknownSourcesSettings = {
                val intent = TeaApkInstaller.buildUnknownSourcesSettingsIntent(rootContext)
                runCatching { rootContext.startActivity(intent) }.onFailure {
                    Toast.makeText(rootContext, "无法打开权限设置页，请在系统设置中手动允许安装未知应用", Toast.LENGTH_LONG).show()
                }
            },
            onOpenBrowserFallback = { targetUrl ->
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                runCatching { rootContext.startActivity(intent) }.onFailure {
                    val cm = rootContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("TeaGo Download URL", targetUrl))
                    Toast.makeText(rootContext, "无法拉起浏览器，已复制下载链接到剪贴板", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = container.appUpdateController::dismissDialog,
            onIgnoreVersion = container.appUpdateController::ignoreCurrentVersion,
        )
    }
}

private fun formatNavCountdown(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    return if (safe >= 60) {
        String.format("%d:%02d", safe / 60, safe % 60)
    } else {
        "${safe}s"
    }
}
