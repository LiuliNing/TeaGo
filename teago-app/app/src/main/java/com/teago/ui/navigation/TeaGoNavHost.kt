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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.teago.di.AppContainer
import com.teago.ui.cabinet.TeaCabinetRoute
import com.teago.ui.cabinet.TeaCabinetViewModel
import com.teago.ui.codex.TeaCodexScreen
import com.teago.ui.components.TeaAiSettingsDialog
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.detail.TeaDetailRoute
import com.teago.ui.detail.TeaDetailViewModel
import com.teago.ui.form.TeaCardFormRoute
import com.teago.ui.form.TeaCardFormViewModel
import com.teago.ui.journal.QuickTastingTabScreen
import com.teago.ui.sync.TeaGoQrScannerRoute
import com.teago.ui.sync.TeaGoSyncViewModel
import com.teago.ui.tasting.TastingEvalRoute
import com.teago.ui.tasting.TastingEvalViewModel
import com.teago.ui.theme.TeaGoColors

/** 根 Tab 枚举。 */
enum class TeaGoBottomTab(val label: String, val icon: ImageVector) {
    CABINET("茶柜", TeaGoIcons.Cabinet),
    JOURNAL("记茶", TeaGoIcons.Journal),
    CODEX("茶谱", TeaGoIcons.Codex),
}

/** 页面路由栈节点。 */
sealed interface TeaGoRoute {
    data class Root(val tab: TeaGoBottomTab = TeaGoBottomTab.CABINET) : TeaGoRoute
    data class TeaDetail(val teaId: String) : TeaGoRoute
    data class TeaForm(val teaId: String? = null) : TeaGoRoute
    data class TastingEval(val teaId: String, val sessionId: String? = null) : TeaGoRoute
    data object QrScanner : TeaGoRoute
}

@Composable
fun TeaGoNavHost(container: AppContainer) {
    val backStack = remember { mutableStateListOf<TeaGoRoute>(TeaGoRoute.Root()) }
    val current = backStack.last()
    val aiSettings by container.aiSettingsStore.settings.collectAsStateWithLifecycle()
    var showAiSettingsDialog by remember { mutableStateOf(false) }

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
                                factory = TeaCabinetViewModel.factory(container.teaRepository),
                            )
                            TeaCabinetRoute(
                                viewModel = vm,
                                onOpenTeaDetail = { id -> push(TeaGoRoute.TeaDetail(id)) },
                                onOpenAddTea = { push(TeaGoRoute.TeaForm(null)) },
                                onOpenQrSync = { push(TeaGoRoute.QrScanner) },
                                onOpenAiSettings = { showAiSettingsDialog = true },
                            )
                        }
                        TeaGoBottomTab.JOURNAL -> {
                            QuickTastingTabScreen(
                                repository = container.teaRepository,
                                onStartEval = { id -> push(TeaGoRoute.TastingEval(id, null)) },
                                onOpenTeaDetail = { id -> push(TeaGoRoute.TeaDetail(id)) },
                                onAddTea = { push(TeaGoRoute.TeaForm(null)) },
                            )
                        }
                        TeaGoBottomTab.CODEX -> TeaCodexScreen()
                    }
                }
            }
        }

        is TeaGoRoute.TeaDetail -> {
            val vm: TeaDetailViewModel = viewModel(
                key = "detail_${current.teaId}",
                factory = TeaDetailViewModel.factory(container.teaRepository, current.teaId),
            )
            TeaDetailRoute(
                viewModel = vm,
                onBack = ::pop,
                onEditTea = { id -> push(TeaGoRoute.TeaForm(id)) },
                onAddTasting = { id -> push(TeaGoRoute.TastingEval(id, null)) },
                onEditTasting = { teaId, sessId -> push(TeaGoRoute.TastingEval(teaId, sessId)) },
            )
        }

        is TeaGoRoute.TeaForm -> {
            val vm: TeaCardFormViewModel = viewModel(
                key = "form_${current.teaId ?: "new"}",
                factory = TeaCardFormViewModel.factory(
                    repository = container.teaRepository,
                    visionService = container.packagingVisionService,
                    aiSettingsStore = container.aiSettingsStore,
                    teaId = current.teaId,
                ),
            )
            TeaCardFormRoute(
                viewModel = vm,
                onBack = ::pop,
                onSaved = { savedId ->
                    pop()
                    if (current.teaId == null) {
                        push(TeaGoRoute.TeaDetail(savedId))
                    }
                },
            )
        }

        is TeaGoRoute.TastingEval -> {
            val vm: TastingEvalViewModel = viewModel(
                key = "eval_${current.teaId}_${current.sessionId ?: "new"}",
                factory = TastingEvalViewModel.factory(
                    repository = container.teaRepository,
                    photoEncoder = container.photoEncoder,
                    teaId = current.teaId,
                    sessionId = current.sessionId,
                ),
            )
            TastingEvalRoute(viewModel = vm, onBack = ::pop)
        }

        TeaGoRoute.QrScanner -> {
            val vm: TeaGoSyncViewModel = viewModel(
                key = "qr_sync_${backStack.size}",
                factory = TeaGoSyncViewModel.factory(container.lanSyncClient),
            )
            TeaGoQrScannerRoute(viewModel = vm, onBack = ::pop)
        }
    }

    if (showAiSettingsDialog) {
        TeaAiSettingsDialog(
            currentSettings = aiSettings,
            onDismiss = { showAiSettingsDialog = false },
            onSave = { url, key, model ->
                container.aiSettingsStore.save(url, key, model)
                showAiSettingsDialog = false
            },
        )
    }
}
