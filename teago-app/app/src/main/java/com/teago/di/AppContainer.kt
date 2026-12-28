package com.teago.di

import android.content.Context
import com.teago.data.local.TeaGoDatabase
import com.teago.data.repository.TeaRepository
import com.teago.data.sync.TeaGoLanSyncClient
import com.teago.platform.TeaPhotoEncoder

/**
 * TeaGo 轻量手动依赖注入容器。
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: TeaGoDatabase = TeaGoDatabase.getInstance(appContext)
    val teaRepository: TeaRepository = TeaRepository(database)
    val photoEncoder: TeaPhotoEncoder = TeaPhotoEncoder(appContext, database.mediaAssetDao())
    val lanSyncClient: TeaGoLanSyncClient = TeaGoLanSyncClient(teaRepository, photoEncoder)
}
