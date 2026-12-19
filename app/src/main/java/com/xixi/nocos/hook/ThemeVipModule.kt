package com.xixi.nocos.hook

import android.content.Context
import android.content.Intent
import android.util.Log
import com.xixi.nocos.common.DexClassScanner
import com.xixi.nocos.common.ThemeVipConfig
import com.xixi.nocos.data.LivePreferences
import com.xixi.nocos.data.ThemeVipSettings
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import java.lang.reflect.Executable
import java.lang.reflect.Method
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

    /**
     * 过期处理链路。
     *
     * 主题商店每次更新都会重新混淆类名（ew.j -> fw.j）和方法名，硬编码必然失效。
     * 这里先用已知混淆名快速命中，失败后按 DEX class_def 的 source_file
     *（VipExpireManager.java / ThemeTrialExpireManager.java / ThemeBaseService.java）
     * 反查类名，方法只按参数与返回类型签名匹配，不依赖混淆后的方法名。
     */
    private fun installExpiryHooks(loader: ClassLoader) {
        val trialSignature = arrayOf(
            "android.content.Context",
            "com.nearme.themespace.model.LocalProductInfo",
            "int",
            "boolean",
            "boolean",
            "java.lang.String",
            "boolean",
            "boolean",
            "boolean",
        )

        runCatching {
            val manager = resolveThemeClass(
                loader = loader,
                knownNames = listOf("com.nearme.themespace.trial.r"),
                sourceFile = "ThemeTrialExpireManager.java",
                predicate = { type -> methodsWithSignature(type, "void", *trialSignature).isNotEmpty() },
            ) ?: return@runCatching

            methodsWithSignature(manager, "void", *trialSignature).forEach { method ->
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
            }
            installed.add("automatic-resource-expiry")
            // Deoptimize callers too: deoptimizing only the callee cannot undo inlining.
            deoptimizeClass(manager)
            deoptimizeCallers(loader, TRIAL_EXPIRY_CALLERS)
        }.onFailure { log(Log.WARN, TAG, "Automatic resource expiry adapter unavailable", it) }

        runCatching {
            // Avoid j1.c(): early startup may return a no-op proxy instead of this service.
            val service = resolveThemeClass(
                loader = loader,
                knownNames = listOf("com.heytap.themestore.r"),
                sourceFile = "ThemeBaseService.java",
                predicate = { type ->
                    type.declaredMethods.any {
                        it.name == "N2" &&
                            it.parameterCount == 0 &&
                            it.returnType == Boolean::class.javaPrimitiveType
                    }
                },
            ) ?: return@runCatching

            val method = service.declaredMethods.firstOrNull {
                it.parameterCount == 0 &&
                    it.returnType == Boolean::class.javaPrimitiveType &&
                    it.name == "N2"
            } ?: run {
                log(Log.WARN, TAG, "VIP expiry check method not found in ${service.name}")
                return@runCatching
            }
            hook(method).intercept { chain ->
                if (!settings.snapshot) return@intercept chain.proceed()
                report("vip-expiry-check")
                false
            }
            deoptimizeSafely(method)
            installed.add("vip-expiry-check")
            // N2=false follows the app's own disabled-check branch, completing callbacks.
            deoptimizeCallers(
                loader,
                listOf("ew.j", "fw.j", "com.nearme.themespace.polling.tasks.n"),
            )
        }.onFailure { log(Log.WARN, TAG, "VIP expiry check adapter unavailable", it) }

        runCatching {
            // Also cover already queued VIP checks: no resource is marked for expiry recovery.
            val manager = resolveThemeClass(
                loader = loader,
                knownNames = listOf("fw.j", "ew.j"),
                sourceFile = "VipExpireManager.java",
                predicate = { type ->
                    methodsWithSignature(type, "boolean", "int", "java.lang.String").isNotEmpty()
                },
            ) ?: return@runCatching

            methodsWithSignature(manager, "boolean", "int", "java.lang.String").forEach { method ->
                hook(method).intercept { chain ->
                    if (!settings.snapshot) return@intercept chain.proceed()
                    report("vip-expiry-recovery")
                    false
                }
                deoptimizeSafely(method)
            }
            deoptimizeClass(manager)
            deoptimizeCallers(loader, listOf("ew.j", "fw.j", "gp.v", "hp.v"))
            installed.add("vip-expiry-recovery")
        }.onFailure { log(Log.WARN, TAG, "VIP expiry recovery adapter unavailable", it) }
    }

    /**
     * 先按已知混淆名查找，失败则扫描 DEX 的 source_file 反查类名，并用 [predicate]
     * 校验方法签名，保证主题商店更新重新混淆后仍能命中。
     */
    private fun resolveThemeClass(
        loader: ClassLoader,
        knownNames: List<String>,
        sourceFile: String,
        predicate: (Class<*>) -> Boolean,
    ): Class<*>? {
        knownNames.forEach { name ->
            val type = runCatching { Class.forName(name, false, loader) }.getOrNull()
            if (type != null && predicate(type)) return type
        }

        val startedAt = System.currentTimeMillis()
        val discovered = runCatching {
            DexClassScanner.findClassNamesBySourceFile(loader, setOf(sourceFile))
                .asSequence()
                .mapNotNull { name -> runCatching { Class.forName(name, false, loader) }.getOrNull() }
                .firstOrNull(predicate)
        }.getOrNull()

        return if (discovered != null) {
            log(
                Log.INFO,
                TAG,
                "Resolved $sourceFile as ${discovered.name} in ${System.currentTimeMillis() - startedAt}ms"
            )
            discovered
        } else {
            log(Log.WARN, TAG, "Cannot resolve $sourceFile (known names: ${knownNames.joinToString()})")
            null
        }
    }

    private fun methodsWithSignature(
        type: Class<*>,
        returnTypeName: String,
        vararg parameterTypeNames: String,
    ): List<Method> = type.declaredMethods.filter { method ->
        method.returnType.name == returnTypeName &&
            method.parameterTypes.size == parameterTypeNames.size &&
            method.parameterTypes.indices.all { index ->
                method.parameterTypes[index].name == parameterTypeNames[index]
            }
    }

    private fun deoptimizeCallers(loader: ClassLoader, names: List<String>) {
        names.forEach { name ->
            runCatching { Class.forName(name, false, loader) }.getOrNull()?.let(::deoptimizeClass)
        }
    }

    private fun deoptimizeClass(type: Class<*>) {
        type.declaredMethods
            .filterNot {
                java.lang.reflect.Modifier.isAbstract(it.modifiers) ||
                    java.lang.reflect.Modifier.isNative(it.modifiers)
            }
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
        if (java.lang.reflect.Modifier.isNative(executable.modifiers)) return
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

        private val TRIAL_EXPIRY_CALLERS = listOf(
            "com.nearme.themespace.trial.ThemeTrialExpireReceiver",
            "com.nearme.themespace.polling.tasks.i${'$'}a",
            "yo.n${'$'}a",
            "yo.n${'$'}a${'$'}a",
            "com.nearme.themespace.x2",
        )
    }
}
