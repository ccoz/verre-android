package dev.verre.mobile

import android.app.Application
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
}
