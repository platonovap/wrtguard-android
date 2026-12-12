package com.wrtguard.android

import android.app.Application
import com.wrtguard.android.di.AppContainer

class WrtGuardApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
