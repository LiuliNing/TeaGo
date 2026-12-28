package com.teago

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.teago.ui.navigation.TeaGoNavHost
import com.teago.ui.theme.TeaGoTheme

/** TeaGo Android 主 Activity。 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as TeaGoApplication).container
        setContent {
            TeaGoTheme {
                TeaGoNavHost(container = appContainer)
            }
        }
    }
}
