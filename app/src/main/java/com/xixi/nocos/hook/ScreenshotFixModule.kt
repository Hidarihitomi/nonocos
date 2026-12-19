package com.xixi.nocos.hook

import android.util.Log
import com.xixi.nocos.common.ScreenshotFixConfig
import com.xixi.nocos.data.LivePreferences
import com.xixi.nocos.data.ScreenshotFixSettings
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import android.widget.FrameLayout
import java.util.concurrent.atomic.AtomicBoolean

class ScreenshotFixModule : XposedModule() {

    private val hooksInstalled = AtomicBoolean(false)
    private val settings = LivePreferences(
        initial = ScreenshotFixConfig.defaultEnabled,
        open = { getRemotePreferences(ScreenshotFixConfig.remotePrefsGroup) },
        read = { ScreenshotFixSettings(it).isEnabled() },
        onError = { log(Log.WARN, TAG, "Cannot refresh settings; keeping previous value", it) },
    )

    override fun onPackageReady(param: PackageReadyParam) {
        if (param.packageName != ScreenshotFixConfig.targetPackageName || !param.isFirstPackage) return
        if (!hooksInstalled.compareAndSet(false, true)) return

        runCatching {
            settings.start()
            RegionPicker(::register).installHooks(param.classLoader)
            log(Log.INFO, TAG, "Hooks installed for ${param.packageName}")
        }.onFailure {
            hooksInstalled.set(false)
            log(Log.ERROR, TAG, "Failed to install hooks for ${param.packageName}", it)
        }
    }

    private fun register(method: java.lang.reflect.Method, after: Boolean) {
        hook(method).intercept { chain ->
            val host = chain.thisObject as? FrameLayout ?: return@intercept chain.proceed()
            if (after) {
                val result = chain.proceed()
                if (settings.snapshot && (chain.args.isEmpty() || chain.args[0] != null)) {
                    attach(host, method.name)
                }
                return@intercept result
            }
            // Finish an existing selection even when the setting changes mid-gesture.
            if (method.name == "onTouchEvent") {
                if (RegionPicker.active(host)) true else chain.proceed()
            } else if (RegionPicker.active(host) || (settings.snapshot && attach(host, method.name))) {
                null
            } else {
                chain.proceed()
            }
        }
        runCatching { deoptimize(method) }
    }

    private fun attach(host: FrameLayout, phase: String): Boolean = runCatching {
        RegionPicker.attach(host, phase)
    }.onFailure {
        log(Log.WARN, TAG, "Using stock screenshot at $phase", it)
    }.getOrDefault(false)

    companion object {
        private const val TAG = "ScreenshotFix"
    }
}
