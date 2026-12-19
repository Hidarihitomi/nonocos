package com.xixi.nocos.hook

import android.util.Log
import com.xixi.nocos.common.OrderConfig
import com.xixi.nocos.common.OrderRules
import com.xixi.nocos.data.StatusBarOrderSettings
import com.xixi.nocos.data.NetworkIconSettings
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 状态栏图标排序。
 *
 * ColorOS 17 的 SystemUI 用 StatusBarIconList 保存状态栏图标槽位，
 * 构造函数接收原生 slot 名称数组。构造完成后按用户配置重排 mSlots，
 * 未识别的 slot 保持原位。
 */
class StatusBarModule : XposedModule() {

    private val hooksInstalled = AtomicBoolean(false)

    override fun onPackageReady(param: PackageReadyParam) {
        if (param.packageName != OrderConfig.targetPackageName || !param.isFirstPackage) return
        if (!hooksInstalled.compareAndSet(false, true)) return

        runCatching {
            installHooks(param.classLoader)
            log(Log.INFO, TAG, "Status-bar hooks installed for ${param.packageName}")
        }.onFailure {
            hooksInstalled.set(false)
            log(Log.ERROR, TAG, "Failed to install status-bar hooks", it)
        }

        runCatching {
            val networkFlags = NetworkIconSettings(
                getRemotePreferences(OrderConfig.remotePrefsGroup)
            ).flags()
            NetworkIconHooks(
                installHook = { executable, hooker ->
                    hook(executable)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept(hooker)
                },
                loader = param.classLoader,
                flags = networkFlags
            ).install()
        }.onFailure {
            log(Log.WARN, TAG, "Network icon hooks unavailable", it)
        }
    }

    private fun installHooks(classLoader: ClassLoader) {
        val type = findIconListClass(classLoader)
            ?: error("StatusBarIconList not found")
        val slotsField = findSlotsField(type)
            ?: error("mSlots not found in ${type.name}")
        val slotType = Class.forName("${type.name}\$Slot", false, classLoader)
        val nameGetter = findNameGetter(slotType)
            ?: error("Slot name getter not found in ${slotType.name}")
        val constructor = findConstructor(type)
            ?: error("StatusBarIconList constructor not found")

        hook(constructor)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept { chain ->
            val result = chain.proceed()
            runCatching {
                val settings = StatusBarOrderSettings(
                    getRemotePreferences(OrderConfig.remotePrefsGroup)
                )
                if (!settings.isEnabled()) return@runCatching
                applyOrder(chain.thisObject, slotsField, nameGetter, settings.order())
            }.onFailure {
                log(Log.WARN, TAG, "Failed to reorder status-bar icons", it)
            }
            result
        }
    }

    private fun applyOrder(
        instance: Any?,
        slotsField: Field,
        nameGetter: Method,
        order: List<String>
    ) {
        if (instance == null) return
        @Suppress("UNCHECKED_CAST")
        val list = slotsField.get(instance) as? MutableList<Any?> ?: return
        if (list.isEmpty()) return

        val names = list.map { nameGetter.invoke(it) as String }
        val sortedNames = OrderRules.reorder(names, order)
        if (sortedNames == names) return

        val buckets = list.groupBy { nameGetter.invoke(it) as String }
            .mapValues { it.value.toMutableList() }
        val sorted = ArrayList<Any?>(list.size)
        for (name in sortedNames) {
            val bucket = buckets[name] ?: return
            if (bucket.isEmpty()) return
            sorted += bucket.removeAt(0)
        }
        if (sorted.size != list.size) return
        list.clear()
        list.addAll(sorted)
        log(Log.INFO, TAG, "Applied status-bar icon order: ${sortedNames.joinToString(",")}")
    }

    private fun findIconListClass(classLoader: ClassLoader): Class<*>? {
        val candidates = listOf(
            "com.android.systemui.statusbar.phone.ui.StatusBarIconList",
            "com.android.systemui.statusbar.phone.StatusBarIconList"
        )
        return candidates.firstNotNullOfOrNull { name ->
            runCatching { Class.forName(name, false, classLoader) }.getOrNull()
        }
    }

    private fun findConstructor(type: Class<*>): Constructor<*>? {
        type.declaredConstructors.firstOrNull { constructor ->
            constructor.parameterTypes.size == 1 &&
                constructor.parameterTypes[0].isArray &&
                constructor.parameterTypes[0].componentType == String::class.java
        }?.let { return it }
        return type.declaredConstructors.firstOrNull { constructor ->
            constructor.parameterTypes.firstOrNull()?.isArray == true &&
                constructor.parameterTypes.first().componentType == String::class.java
        }
    }

    private fun findSlotsField(type: Class<*>): Field? {
        type.declaredFields.firstOrNull { it.name == "mSlots" }?.let {
            it.isAccessible = true
            return it
        }
        return type.declaredFields.firstOrNull { field ->
            MutableList::class.java.isAssignableFrom(field.type)
        }?.apply { isAccessible = true }
    }

    private fun findNameGetter(slotType: Class<*>): Method? {
        slotType.declaredMethods.firstOrNull {
            it.name == "getName" && it.parameterTypes.isEmpty() && it.returnType == String::class.java
        }?.let {
            it.isAccessible = true
            return it
        }
        return slotType.declaredMethods.firstOrNull {
            it.parameterTypes.isEmpty() && it.returnType == String::class.java
        }?.apply { isAccessible = true }
    }

    companion object {
        private const val TAG = "Eta-StatusBarOrder"
    }
}
