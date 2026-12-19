package com.xixi.nocos.hook

import java.lang.reflect.Field
import java.lang.reflect.Method

/** SystemUI 内部类的反射助手。 */
internal object Host {

    fun load(name: String, loader: ClassLoader): Class<*>? =
        runCatching { Class.forName(name, false, loader) }.getOrNull()

    fun method(clazz: Class<*>?, name: String, vararg params: Class<*>): Method? {
        if (clazz == null) return null
        return runCatching {
            clazz.getDeclaredMethod(name, *params).apply { isAccessible = true }
        }.getOrNull()
    }

    fun methods(clazz: Class<*>?, predicate: (Method) -> Boolean): List<Method> {
        if (clazz == null) return emptyList()
        return clazz.declaredMethods.filter(predicate).onEach { it.isAccessible = true }
    }

    fun field(clazz: Class<*>?, name: String): Field? {
        if (clazz == null) return null
        return runCatching {
            clazz.getDeclaredField(name).apply { isAccessible = true }
        }.getOrNull()
    }

    fun getField(instance: Any?, field: Field?): Any? =
        if (instance == null || field == null) null else runCatching { field.get(instance) }.getOrNull()

    fun call(instance: Any?, method: Method?, vararg args: Any?): Any? =
        if (instance == null || method == null) null
        else runCatching { method.invoke(instance, *args) }.getOrNull()
}
