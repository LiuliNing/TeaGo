package com.teago

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teago.data.prefs.TeaThemeMode
import com.teago.ui.navigation.TeaGoNavHost
import com.teago.ui.theme.TeaGoTheme
import com.teago.ui.theme.buildTeaGoPalette

/** 桌面图标长按快捷方式动作类型。 */
enum class TeaGoShortcutAction {
    CAPTURE_NEW_TEA,
    QUICK_IDENTIFY_TEA,
}

/** 一次性消费的桌面快捷方式事件（通过唯一 `id` 驱动导航重置）。 */
data class TeaGoShortcutEvent(
    val action: TeaGoShortcutAction,
    val id: Long = System.nanoTime(),
)

/** TeaGo Android 主 Activity，支持冷/热启动消费桌面长按快捷方式。 */
class MainActivity : ComponentActivity() {

    private val pendingShortcutState = mutableStateOf<TeaGoShortcutEvent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            dispatchShortcutIfNeeded(intent)
        }
        val appContainer = (application as TeaGoApplication).container
        setContent {
            val themeSettings by appContainer.themeStore.settings.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeSettings.themeMode) {
                TeaThemeMode.LIGHT -> false
                TeaThemeMode.DARK -> true
                TeaThemeMode.SYSTEM -> systemDark
            }
            val palette = remember(themeSettings, isDark) {
                buildTeaGoPalette(themeSettings, isDark)
            }
            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                )
                onDispose {}
            }
            TeaGoTheme(palette = palette) {
                TeaGoNavHost(
                    container = appContainer,
                    pendingShortcut = pendingShortcutState.value,
                    onConsumeShortcut = { pendingShortcutState.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchShortcutIfNeeded(intent)
    }

    private fun dispatchShortcutIfNeeded(intent: Intent?) {
        val action = when (intent?.action) {
            ACTION_CAPTURE_NEW_TEA -> TeaGoShortcutAction.CAPTURE_NEW_TEA
            ACTION_QUICK_IDENTIFY_TEA -> TeaGoShortcutAction.QUICK_IDENTIFY_TEA
            else -> null
        } ?: return
        pendingShortcutState.value = TeaGoShortcutEvent(action = action)
        intent?.action = Intent.ACTION_MAIN
    }

    companion object {
        const val ACTION_CAPTURE_NEW_TEA = "com.teago.action.CAPTURE_NEW_TEA"
        const val ACTION_QUICK_IDENTIFY_TEA = "com.teago.action.QUICK_IDENTIFY_TEA"
    }
}
