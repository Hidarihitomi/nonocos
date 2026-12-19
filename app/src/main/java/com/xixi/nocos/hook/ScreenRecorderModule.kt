package com.xixi.nocos.hook

import android.os.Build
import android.util.Log
import com.xixi.nocos.common.ScreenRecorderConfig
import com.xixi.nocos.data.LivePreferences
import com.xixi.nocos.data.ScreenshotFixSettings
import com.xixi.nocos.hook.recorder.Entry
import com.xixi.nocos.hook.recorder.Hooks
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

class ScreenRecorderModule : XposedModule() {
    private val installed = AtomicBoolean(false)
    private val settings = LivePreferences(
        initial = ScreenRecorderConfig.defaultEnabled,
        open = { getRemotePreferences(ScreenRecorderConfig.remotePrefsGroup) },
        read = { ScreenshotFixSettings(it).isRecorderEnabled() },
        onError = { log(Log.WARN, TAG, "Cannot refresh recorder settings", it) },
        onChanged = { Entry.setEnabled(it) },
    )

    override fun onPackageReady(param: PackageReadyParam) {
        if (Build.VERSION.SDK_INT < 31 || !param.isFirstPackage) return
        if (param.packageName != ScreenRecorderConfig.targetPackageName &&
            param.packageName != ScreenRecorderConfig.galleryPackageName) return
        if (!installed.compareAndSet(false, true)) return
        runCatching {
            Entry.configure(::register) { log(Log.INFO, TAG, it) }
            settings.start()
            Entry.setEnabled(settings.snapshot)
            Entry.start(param.packageName, param.applicationInfo, param.classLoader)
        }.onFailure {
            installed.set(false)
            log(Log.ERROR, TAG, "Recorder enhancement unavailable", it)
        }
    }

    private fun register(method: Method, callback: Hooks.Callback): Hooks.Unhook {
        val handle = hook(method).intercept { chain ->
            val call = Hooks.Param(chain.thisObject, chain.args.toTypedArray())
            try {
                callback.before(call)
            } catch (error: Throwable) {
                log(Log.WARN, TAG, "Recorder callback failed at "+method.name, error)
                return@intercept chain.proceed()
            }
            if (call.isSkipped) return@intercept call.result
            val result = try {
                chain.proceed(call.args)
            } catch (error: Throwable) {
                call.completed(null, error)
                runCatching { callback.after(call) }
                throw error
            }
            call.completed(result, null)
            runCatching { callback.after(call) }.onFailure {
                log(Log.WARN, TAG, "Recorder callback failed at "+method.name, it)
            }
            call.result
        }
        runCatching { deoptimize(method) }
        return Hooks.Unhook { handle.unhook() }
    }

    companion object { private const val TAG = "ScreenRecorder" }
}
