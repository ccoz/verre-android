package dev.verre.mobile

import android.app.Application
import android.content.ComponentCallbacks2
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import dev.verre.mobile.data.VerreSessionManager

class VerreApp : Application() {
    lateinit var sessionManager: VerreSessionManager
        private set

    override fun onCreate() {
        super.onCreate()
        sessionManager = VerreSessionManager(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    sessionManager.setAppVisible(true)
                }

                override fun onStop(owner: LifecycleOwner) {
                    sessionManager.setAppVisible(false)
                }
            },
        )
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (::sessionManager.isInitialized && level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            runCatching {
                sessionManager.trimMemory(aggressive = level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND)
            }
        }
    }
}
