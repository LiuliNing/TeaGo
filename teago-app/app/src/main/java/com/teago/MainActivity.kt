package com.teago

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.teago.ui.navigation.TeaGoNavHost
import com.teago.ui.theme.TeaGoTheme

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
            TeaGoTheme {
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
