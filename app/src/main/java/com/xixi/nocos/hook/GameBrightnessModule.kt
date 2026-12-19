package com.xixi.nocos.hook

import android.content.SharedPreferences
import android.os.Bundle
import android.os.SystemClock
import com.xixi.nocos.common.GameBrightnessConfig
import com.xixi.nocos.data.GameBrightnessSettings
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import java.lang.ref.WeakReference
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.concurrent.atomic.AtomicBoolean

/** Independent brightness configuration and process-local exit restore protection. */
class GameBrightnessModule : XposedModule() {
    private val installed = AtomicBoolean(false)
    private val state = GameBrightnessGuardState()

    // SharedPreferences keeps listeners weakly: retain both for the process lifetime.
    private var preferences: SharedPreferences? = null
    private val preferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key == GameBrightnessConfig.prefsKeyEnabled) reloadDesired()
    }
    private class ConfigInstance(val receiver: WeakReference<Any>, val original: Boolean)
    private var configField: Field? = null
    private val configInstances = ArrayList<ConfigInstance>()
    private val constructorDepth = ThreadLocal<Int>()

    private fun reloadDesired() {
        // Serialize remote refreshes with entry latching and field updates. Getters
        // and framework hooks only read the process-local state.
        synchronized(state) {
            val prefs = preferences ?: return
            val enabled = runCatching { GameBrightnessSettings(prefs).isEnabled() }.getOrNull() ?: return
            state.setDesired(enabled)
            applyConfigFields(state.configEnabled())
        }
    }

    // Call only while holding state, including constructor and preference callbacks.
    private fun applyConfigFields(enabled: Boolean) {
        val field = configField ?: return
        val iterator = configInstances.iterator()
        while (iterator.hasNext()) {
            val instance = iterator.next()
            val receiver = instance.receiver.get()
            if (receiver == null) iterator.remove()
            else runCatching { field.setBoolean(receiver, enabled || instance.original) }
        }
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (param.packageName != GameBrightnessConfig.targetPackageName) return
        if (!installed.compareAndSet(false, true)) return
        runCatching {
            preferences = getRemotePreferences(GameBrightnessConfig.remotePrefsGroup)
            runCatching { preferences?.registerOnSharedPreferenceChangeListener(preferenceListener) }
            // Register first, then read, so an update cannot fall between them.
            reloadDesired()
        }
        // Preinstall all available hooks, even when initially disabled.
        runCatching { installConfig(param.classLoader) }
        runCatching { installFrameworkGuard(param.classLoader) }
    }

    private fun installConfig(classLoader: ClassLoader) {
        val config = Class.forName("business.module.bright.v2.BrightnessAdjustV2Config", false, classLoader)
        // Track original primitive values, with weak receivers, for ART callers that
        // bypass the getter. Never restore fields on a mid-session preference change.
        runCatching {
            val field = config.getDeclaredField("enableBrightnessDecoupling")
            require(field.type == java.lang.Boolean.TYPE && !Modifier.isStatic(field.modifiers))
            field.isAccessible = true
            synchronized(state) { configField = field }
            for (constructor in config.declaredConstructors) {
                runCatching {
                    hook(constructor).intercept { chain ->
                        val depth = constructorDepth.get() ?: 0
                        constructorDepth.set(depth + 1)
                        val result = try {
                            chain.proceed()
                        } finally {
                            if (depth == 0) constructorDepth.remove() else constructorDepth.set(depth)
                        }
                        // Defer mutation until the outermost delegated constructor completes.
                        if (depth == 0) runCatching {
                            chain.thisObject?.let { receiver ->
                                synchronized(state) {
                                    // Constructor delegation can visit the same receiver twice.
                                    if (configInstances.none { it.receiver.get() === receiver }) {
                                        configInstances.add(ConfigInstance(WeakReference(receiver), field.getBoolean(receiver)))
                                    }
                                    applyConfigFields(state.configEnabled())
                                }
                            }
                        }
                        result
                    }
                }
            }
        }
        runCatching {
            val getter = config.getDeclaredMethod("getEnableBrightnessDecoupling")
            val flags = getter.modifiers
            require(getter.returnType == java.lang.Boolean.TYPE && getter.parameterCount == 0 &&
                !Modifier.isStatic(flags) && !Modifier.isAbstract(flags) && !Modifier.isNative(flags))
            hook(getter).intercept { chain ->
                val overrideValue = synchronized(state) {
                    if (state.configEnabled()) true
                    else {
                        applyConfigFields(false)
                        // Return the saved original even if reflection restoration failed.
                        configInstances.firstOrNull { it.receiver.get() === chain.thisObject }?.original
                    }
                }
                // Do not catch proceed: an original exception must propagate exactly once.
                if (overrideValue != null) overrideValue else chain.proceed()
            }
        }
    }

    private fun installFrameworkGuard(classLoader: ClassLoader) {
        val owner = runCatching {
            Class.forName("android.hardware.display.OplusosDisplayManager", false, classLoader)
        }.getOrNull() ?: return

        // Without the state hook, no restore callback can activate the guard.
        val stateInstalled = runCatching {
            val method = exact(owner, "setStateChanged", Boolean::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!, Bundle::class.java)
            hook(method).intercept { chain ->
                val request = runCatching {
                    synchronized(state) {
                        val request = state.before(lock(chain.getArg(0), chain.getArg(1)), SystemClock.elapsedRealtime())
                        if (request.lock == true) applyConfigFields(state.configEnabled())
                        request
                    }
                }.getOrNull()
                if (request?.suppressed == true) return@intercept true
                val result = try {
                    chain.proceed()
                } catch (error: Throwable) {
                    runCatching { state.after(request, false, SystemClock.elapsedRealtime()) }
                    throw error
                }
                runCatching { state.after(request, result == true, SystemClock.elapsedRealtime()) }
                result
            }
            true
        }.getOrDefault(false)
        if (!stateInstalled) return
        // Each restore API is optional and installs independently.
        installRestore(owner, "setTemporaryBrightness", Void.TYPE, Integer.TYPE, java.lang.Float.TYPE)
        installRestore(owner, "setTemporaryAutoBrightnessAdjustment", Void.TYPE, java.lang.Float.TYPE)
        installRestore(owner, "setAutoBrightnessAdj", java.lang.Boolean.TYPE, java.lang.Float.TYPE)
    }

    private fun installRestore(owner: Class<*>, name: String, resultType: Class<*>, vararg args: Class<*>) {
        runCatching {
            val method = exact(owner, name, resultType, *args)
            hook(method).intercept { chain ->
                val token = runCatching { state.restoreBefore(SystemClock.elapsedRealtime()) }.getOrDefault(-1L)
                val result = try {
                    chain.proceed()
                } catch (error: Throwable) {
                    runCatching { state.restoreAfter(token, false, SystemClock.elapsedRealtime()) }
                    throw error
                }
                runCatching {
                    state.restoreAfter(token, resultType == Void.TYPE || result == true, SystemClock.elapsedRealtime())
                }
                result
            }
        }
    }

    private fun exact(owner: Class<*>, name: String, result: Class<*>, vararg args: Class<*>): Method {
        val method = owner.getDeclaredMethod(name, *args)
        val flags = method.modifiers
        require(method.returnType == result && Modifier.isPublic(flags) &&
            !Modifier.isStatic(flags) && !Modifier.isAbstract(flags))
        return method
    }

    @Suppress("DEPRECATION")
    private fun lock(msgId: Any?, argument: Any?): Boolean? {
        if (msgId !is Int || msgId != 0 || argument !is Bundle) return null
        if (!argument.containsKey("game_lock_switch")) return null
        return argument.get("game_lock_switch") as? Boolean
    }
}
