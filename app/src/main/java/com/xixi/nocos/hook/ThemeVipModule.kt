package com.xixi.nocos.hook

import android.content.Context
import android.content.Intent
import android.util.Log
import com.xixi.nocos.common.ThemeVipConfig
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
    private val reported = ConcurrentHashMap.newKeySet<String>()

    private val expireActions = setOf(
        "THEME_TRIAL_EXPIRE", "FONT_TRIAL_EXPIRE", "LIVE_WP_TRIAL_EXPIRE",
        "SKU_SYSTEMUI_TRIAL_EXPIRE", "SKU_LOCKSCREEN_TRIAL_EXPIRE", "RESOURCE_EXPIRE", "VIP_EXPIRE",
    ).mapTo(hashSetOf()) { "com.nearme.themespace.action.$it" }

    override fun onPackageReady(param: PackageReadyParam) {
        if (param.packageName != ThemeVipConfig.targetPackageName || !param.isFirstPackage) return
        if (!hooksInstalled.compareAndSet(false, true)) return

        runCatching {
            if (!readSettings()) {
                log(Log.INFO, TAG, "Theme store hooks disabled, skip ${param.packageName}")
                return@runCatching
            }

            installVipHooks(param.classLoader)
            log(Log.INFO, TAG, "Theme store VIP hooks installed")
        }.onFailure {
            hooksInstalled.set(false)
            log(Log.ERROR, TAG, "Failed to install theme store hooks", it)
        }
    }

    private fun readSettings(): Boolean = runCatching {
        ThemeVipSettings(getRemotePreferences(ThemeVipConfig.remotePrefsGroup)).isEnabled()
    }.getOrDefault(false)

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
                    hook(method).intercept { replacement }
                    deoptimizeSafely(method)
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
                val action = (chain.getArg(1) as? Intent)?.action
                if (action in expireActions) {
                    report("trial-expiry")
                    null
                } else {
                    chain.proceed()
                }
            }
            deoptimizeSafely(method)
        }.onFailure { log(Log.WARN, TAG, "Trial expiry adapter unavailable", it) }
    }

    // ---------------------------------------------------------------------
    // 工具
    // ---------------------------------------------------------------------

    private fun findClassIfExists(name: String, loader: ClassLoader): Class<*>? =
        runCatching { Class.forName(name, false, loader) }.getOrNull()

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
