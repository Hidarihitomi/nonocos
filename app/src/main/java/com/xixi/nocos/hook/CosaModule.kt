package com.xixi.nocos.hook

import android.util.Log
import com.xixi.nocos.common.SpoofConfig
import com.xixi.nocos.data.LivePreferences
import com.xixi.nocos.data.SpoofSettings
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import java.lang.reflect.Executable
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

class CosaModule : XposedModule() {

    private val hooksInstalled = AtomicBoolean(false)

    private data class Settings(val enabled: Boolean, val fakePrjname: String)

    private val settings = LivePreferences(
        initial = Settings(SpoofConfig.defaultEnabled, SpoofConfig.defaultFakePrjname),
        open = { getRemotePreferences(SpoofConfig.remotePrefsGroup) },
        read = {
            val source = SpoofSettings(it)
            Settings(source.isEnabled(), source.getFakePrjname())
        },
        onError = { log(Log.WARN, TAG, "Cannot refresh spoof settings; keeping previous values", it) },
    )

    override fun onPackageReady(param: PackageReadyParam) {
        if (param.packageName != SpoofConfig.targetPackageName || !param.isFirstPackage) return

        if (!hooksInstalled.compareAndSet(false, true)) return

        runCatching {
            settings.start()
            installHooks(param.classLoader)
            log(Log.INFO, TAG, "Hooks installed for ${param.packageName}")
        }.onFailure {
            hooksInstalled.set(false)
            log(Log.ERROR, TAG, "Failed to install hooks for ${param.packageName}", it)
        }
    }

    private fun installHooks(classLoader: ClassLoader) {
        val systemPropertiesClass = Class.forName(
            SpoofConfig.systemPropertiesClassName,
            false,
            classLoader
        )
        systemPropertiesClass.declaredMethods
            .asSequence()
            .filter(::isSystemPropertiesCandidate)
            .forEach { hookPrjnameStringMethod(it) }
    }

    private fun hookPrjnameStringMethod(method: Method) {
        hook(method).intercept { chain ->
            val current = settings.snapshot
            if (current.enabled && chain.getArg(0) as? String == SpoofConfig.prjnamePropertyKey) {
                current.fakePrjname
            } else {
                chain.proceed()
            }
        }
        deoptimizeIfPossible(method)
    }

    private fun deoptimizeIfPossible(executable: Executable) {
        // native 方法没有字节码，ART 无法也不会去优化，调用只会返回 false。
        if (java.lang.reflect.Modifier.isNative(executable.modifiers)) return
        runCatching {
            if (!deoptimize(executable)) {
                log(Log.WARN, TAG, "Deoptimize returned false for $executable")
            }
        }.onFailure {
            log(Log.WARN, TAG, "Failed to deoptimize $executable", it)
        }
    }

    private fun isSystemPropertiesCandidate(method: Method): Boolean {
        if (method.name !in SYSTEM_PROPERTIES_METHOD_NAMES) return false
        if (method.returnType != String::class.java) return false
        return hasSupportedStringSignature(method)
    }

    private fun hasSupportedStringSignature(method: Method): Boolean {
        val parameterTypes = method.parameterTypes
        if (parameterTypes.isEmpty() || parameterTypes[0] != String::class.java) return false
        return parameterTypes.size == 1 || (
            parameterTypes.size == 2 && parameterTypes[1] == String::class.java
        )
    }

    companion object {
        private const val TAG = "CosaSpoof"
        private val SYSTEM_PROPERTIES_METHOD_NAMES = setOf("get", "native_get")
    }
}
