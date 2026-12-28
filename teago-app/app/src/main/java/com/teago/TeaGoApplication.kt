package com.teago

import android.app.Application
import com.teago.di.AppContainer

/** TeaGo 应用入口，持有全局 [AppContainer]。 */
class TeaGoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
