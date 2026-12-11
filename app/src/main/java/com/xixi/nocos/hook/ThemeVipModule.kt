package com.xixi.nocos.hook

import android.content.Context
import android.content.Intent
import android.util.Log
import com.xixi.nocos.common.ThemeVipConfig
import com.xixi.nocos.data.LivePreferences
import com.xixi.nocos.data.ThemeVipSettings
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import java.lang.reflect.Executable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 主题商店：VIP 解锁。
 *
 * 移植自 ONextBox 的 ThemeStoreHooker：
 *   - 固定 4 个 DTO getter 的返回值，并跳过试用过期广播
 */
class ThemeVipModule : XposedModule() {

    private val hooksInstalled = AtomicBoolean(false)
    private val settings = LivePreferences(
        initial = ThemeVipConfig.defaultEnabled,
        open = { getRemotePreferences(ThemeVipConfig.remotePrefsGroup) },
        read = { ThemeVipSettings(it).isEnabled() },
        onError = { log(Log.WARN, TAG, "Cannot refresh settings; keeping previous value", it) },
    )
    private val installed = ConcurrentHashMap.newKeySet<String>()
    private val reported = ConcurrentHashMap.newKeySet<String>()

    private val expireActions = setOf(
        "THEME_TRIAL_EXPIRE", "FONT_TRIAL_EXPIRE", "LIVE_WP_TRIAL_EXPIRE",
        "SKU_SYSTEMUI_TRIAL_EXPIRE", "SKU_LOCKSCREEN_TRIAL_EXPIRE", "SKU_PENDANT_TRIAL_EXPIRE",
        "RESOURCE_EXPIRE", "VIP_EXPIRE",
    ).mapTo(hashSetOf()) { "com.nearme.themespace.action.$it" }

    override fun onPackageReady(param: PackageReadyParam) {
        if (param.packageName != ThemeVipConfig.targetPackageName || !param.isFirstPackage) return
        if (!hooksInstalled.compareAndSet(false, true)) return

        runCatching {
            settings.start()

            installVipHooks(param.classLoader)
            installExpiryHooks(param.classLoader)
            log(Log.INFO, TAG, "Theme store hooks installed: ${installed.sorted().joinToString()}")
        }.onFailure {
            hooksInstalled.set(false)
            log(Log.ERROR, TAG, "Failed to install theme store hooks", it)
        }
    }

    // ---------------------------------------------------------------------
    // VIP
    // ---------------------------------------------------------------------

    private fun installVipHooks(loader: ClassLoader) {
        val targets = mapOf(
            "com.oppo.cdo.card.theme.dto.vip.VipUserDto" to
                mapOf("getVipStatus" to 1, "getVipDays" to 999),
            "com.oppo.cdo.card.theme.dto.page.WeatherPageResponseDto" to
                mapOf("getVipStatus" to 1),
            "com.oppo.cdo.theme.domain.dto.response.ResourceItemDto" to
                mapOf("getIsVip" to 1, "getIsVipAvailable" to 1),
            "com.oppo.cdo.theme.domain.dto.response.PublishProductItemDto" to
                mapOf("getPrice" to 0, "getIsVipAvailable" to 1),
        )

        targets.forEach { (name, getters) ->
            val type = findClassIfExists(name, loader) ?: return@forEach
            getters.forEach { (getter, value) ->
                runCatching {
                    val method = type.getDeclaredMethod(getter)
                    val replacement = numericValue(method.returnType, value)
                        ?: error("Unsupported return type: ${method.returnType.name}")
                    hook(method).intercept { chain -> if (settings.snapshot) replacement else chain.proceed() }
                    deoptimizeSafely(method)
                    installed.add("$name.$getter")
                }.onFailure { log(Log.WARN, TAG, "VIP getter unavailable: $name.$getter", it) }
            }
        }

        runCatching {
            val receiver = findClassIfExists(
                "com.nearme.themespace.trial.ThemeTrialExpireReceiver",
                loader
            ) ?: return@runCatching
            val method = receiver.getDeclaredMethod(
                "onReceive",
                Context::class.java,
                Intent::class.java
            )
            hook(method).intercept { chain ->
                if (!settings.snapshot) return@intercept chain.proceed()
                val action = (chain.getArg(1) as? Intent)?.action
                if (action in expireActions) {
                    report("trial-expiry:$action")
                    null
                } else {
                    chain.proceed()
                }
            }
            deoptimizeSafely(method)
            installed.add("trial-expiry-receiver")
        }.onFailure { log(Log.WARN, TAG, "Trial expiry adapter unavailable", it) }
    }

    /** Theme Store 17.24.0: polling and local push call this without a broadcast. */
    private fun installExpiryHooks(loader: ClassLoader) {
        runCatching {
            val manager = Class.forName("com.nearme.themespace.trial.r", false, loader)
            val product = Class.forName("com.nearme.themespace.model.LocalProductInfo", false, loader)
            val method = manager.getDeclaredMethod(
                "q", Context::class.java, product, Int::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType, Boolean::class.javaPrimitiveType,
                String::class.java, Boolean::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType, Boolean::class.javaPrimitiveType,
            )
            check(method.returnType == Void.TYPE)
            hook(method).intercept { chain ->
                // Argument 6 is isManualEnd, verified against the target DEX.
                if (!settings.snapshot || chain.getArg(6) == true) {
                    chain.proceed()
                } else {
                    report("automatic-resource-expiry")
                    null
                }
            }
            deoptimizeSafely(method)
            installed.add("automatic-resource-expiry")
            // Deoptimize callers too: deoptimizing only the callee cannot undo inlining.
            deoptimizeClass(manager)
            listOf(
                "com.nearme.themespace.trial.ThemeTrialExpireReceiver",
                "com.nearme.themespace.polling.tasks.i${'$'}a",
                "yo.n${'$'}a",
                "yo.n${'$'}a${'$'}a",
                "com.nearme.themespace.x2",
            ).forEach { name -> findClassIfExists(name, loader)?.let(::deoptimizeClass) }
        }.onFailure { log(Log.ERROR, TAG, "Automatic resource expiry adapter unavailable", it) }

        runCatching {
            // Real DEX name, verified in 17.24.0; C1472r is only a JADX alias.
            // Avoid j1.c(): early startup may return a no-op proxy instead of this service.
            val service = Class.forName("com.heytap.themestore.r", false, loader)
            val method = service.getDeclaredMethod("N2")
            check(method.returnType == Boolean::class.javaPrimitiveType)
            hook(method).intercept { chain ->
                if (!settings.snapshot) return@intercept chain.proceed()
                report("vip-expiry-check")
                false
            }
            deoptimizeSafely(method)
            installed.add("vip-expiry-check")
            // N2=false follows the app's own disabled-check branch, completing callbacks.
            listOf("ew.j", "com.nearme.themespace.polling.tasks.n").forEach { name ->
                findClassIfExists(name, loader)?.let(::deoptimizeClass)
            }
        }.onFailure { log(Log.ERROR, TAG, "VIP expiry check adapter unavailable", it) }

        runCatching {
            // Also cover already queued VIP checks: no resource is marked for expiry recovery.
            val manager = Class.forName("ew.j", false, loader)
            val method = manager.getDeclaredMethod("a", Int::class.javaPrimitiveType, String::class.java)
            check(method.returnType == Boolean::class.javaPrimitiveType)
            hook(method).intercept { chain ->
                if (!settings.snapshot) return@intercept chain.proceed()
                report("vip-expiry-recovery")
                false
            }
            deoptimizeSafely(method)
            deoptimizeClass(manager)
            findClassIfExists("gp.v", loader)?.let(::deoptimizeClass)
            installed.add("vip-expiry-recovery")
        }.onFailure { log(Log.ERROR, TAG, "VIP expiry recovery adapter unavailable", it) }
    }

    private fun deoptimizeClass(type: Class<*>) {
        type.declaredMethods.filterNot { java.lang.reflect.Modifier.isAbstract(it.modifiers) }
            .forEach(::deoptimizeSafely)
    }

    // ---------------------------------------------------------------------
    // 工具
    // ---------------------------------------------------------------------

    private fun findClassIfExists(name: String, loader: ClassLoader): Class<*>? =
        runCatching { Class.forName(name, false, loader) }
            .onFailure { log(Log.WARN, TAG, "Target class unavailable: $name", it) }
            .getOrNull()

    private fun numericValue(type: Class<*>, value: Int): Any? = when (type) {
        Int::class.javaPrimitiveType, Int::class.javaObjectType -> value
        Long::class.javaPrimitiveType, Long::class.javaObjectType -> value.toLong()
        Float::class.javaPrimitiveType, Float::class.javaObjectType -> value.toFloat()
        Double::class.javaPrimitiveType, Double::class.javaObjectType -> value.toDouble()
        else -> null
    }

    private fun deoptimizeSafely(executable: Executable) {
        runCatching {
            if (!deoptimize(executable)) {
                log(Log.WARN, TAG, "Deoptimize returned false for $executable")
            }
        }.onFailure { log(Log.WARN, TAG, "Failed to deoptimize $executable", it) }
    }

    private fun report(stage: String) {
        if (reported.add(stage)) {
            log(Log.INFO, TAG, "Applied $stage")
        }
    }

    companion object {
        private const val TAG = "ThemeVip"
    }
}
