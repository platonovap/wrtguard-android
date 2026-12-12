package com.wrtguard.android.di

import android.content.Context
import com.wrtguard.android.BuildConfig
import com.wrtguard.android.data.local.EncryptedProfileStorage
import com.wrtguard.android.data.local.ProfileStorage
import com.wrtguard.android.data.remote.RouterClientFactory
import com.wrtguard.android.data.repository.WrtGuardRepository
import kotlinx.serialization.json.Json

class AppContainer(context: Context) {
    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    val profileStorage: ProfileStorage = EncryptedProfileStorage(context.applicationContext, json)
    val clientFactory: RouterClientFactory = RouterClientFactory(
        json = json,
        enableLogging = BuildConfig.DEBUG,
    )
    val repository: WrtGuardRepository = WrtGuardRepository(
        storage = profileStorage,
        clientFactory = clientFactory,
        json = json,
    )
}
