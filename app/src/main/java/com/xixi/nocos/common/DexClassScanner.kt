package com.xixi.nocos.common

import java.io.File
import java.nio.charset.StandardCharsets
import java.util.zip.ZipFile

/**
 * 在应用自己的 DEX 里按 class_def 的 source_file（源码文件名）反查类名。
 *
 * 主题商店每次更新都会重新混淆类名（如 ew.j -> fw.j），但 DEX 中保留的
 * source_file 仍然是 VipExpireManager.java 之类的原名，因此可以用它做
 * 版本无关的定位，避免硬编码混淆名失效。
 *
 * 只解析 DEX 头、string_ids、type_ids、class_defs，不解析方法体，开销可控；
 * 仅在硬编码类名失效时作为兜底使用。
 */
object DexClassScanner {

    /**
     * 返回所有 source_file 命中 [sourceFiles] 的类（点分全名）。
     */
    fun findClassNamesBySourceFile(
        loader: ClassLoader,
        sourceFiles: Set<String>,
        maxResults: Int = 8,
    ): List<String> {
        if (sourceFiles.isEmpty()) return emptyList()
        val result = LinkedHashSet<String>()
        for (apk in apkPaths(loader)) {
            scanApk(apk, sourceFiles, result, maxResults)
            if (result.size >= maxResults) break
        }
        return result.toList()
    }

    private fun scanApk(
        apkPath: String,
        sourceFiles: Set<String>,
        result: MutableSet<String>,
        maxResults: Int,
    ) {
        runCatching {
            ZipFile(apkPath).use { zip ->
                val entries = zip.entries().toList()
                    .filter { it.name.startsWith("classes") && it.name.endsWith(".dex") }
                    .sortedBy { it.name }
                for (entry in entries) {
                    if (result.size >= maxResults) return@use
                    val bytes = runCatching {
                        zip.getInputStream(entry).use { it.readBytes() }
                    }.getOrNull() ?: continue
                    scanDex(bytes, sourceFiles, result)
                }
            }
        }
    }

    private fun scanDex(
        bytes: ByteArray,
        sourceFiles: Set<String>,
        result: MutableSet<String>,
    ) {
        if (bytes.size < 0x70) return
        if (bytes[0] != 'd'.code.toByte() || bytes[1] != 'e'.code.toByte() ||
            bytes[2] != 'x'.code.toByte() || bytes[3] != '\n'.code.toByte()
        ) {
            return
        }

        val stringIdsOff = readU4(bytes, 0x3C)
        val stringIdsSize = readU4(bytes, 0x38)
        val typeIdsOff = readU4(bytes, 0x44)
        val typeIdsSize = readU4(bytes, 0x40)
        val classDefsOff = readU4(bytes, 0x64)
        val classDefsSize = readU4(bytes, 0x60)
        if (stringIdsOff <= 0 || typeIdsOff <= 0 || classDefsOff <= 0) return
        if (stringIdsSize <= 0 || typeIdsSize <= 0 || classDefsSize <= 0) return

        val stringCache = HashMap<Int, String>()

        fun stringAt(index: Int): String? {
            if (index < 0 || index >= stringIdsSize) return null
            stringCache[index]?.let { return it }
            val dataOff = readU4(bytes, stringIdsOff + index * 4)
            if (dataOff <= 0 || dataOff >= bytes.size) return null
            // uleb128 utf16_length，仅用于跳过长度字段
            var cursor = dataOff
            var shift = 0
            while (cursor < bytes.size) {
                val b = bytes[cursor].toInt() and 0xFF
                cursor++
                if (b and 0x80 == 0) break
                shift += 7
                if (shift > 35) return null
            }
            val start = cursor
            while (cursor < bytes.size && bytes[cursor].toByte() != 0.toByte()) cursor++
            val value = String(bytes, start, cursor - start, StandardCharsets.UTF_8)
            stringCache[index] = value
            return value
        }

        for (i in 0 until classDefsSize) {
            val classIdx = readU4(bytes, classDefsOff + i * 32)
            val sourceFileIdx = readU4(bytes, classDefsOff + i * 32 + 16)
            if (sourceFileIdx < 0) continue
            val sourceFile = stringAt(sourceFileIdx) ?: continue
            if (sourceFile !in sourceFiles) continue

            if (classIdx < 0 || classIdx >= typeIdsSize) continue
            val descriptorIdx = readU4(bytes, typeIdsOff + classIdx * 4)
            val descriptor = stringAt(descriptorIdx) ?: continue
            // 内部类沿用外部类的 source_file，这里只返回顶层类。
            if (descriptor.contains('$')) continue
            result.add(descriptorToClassName(descriptor))
        }
    }

    /** "Lfw/j;" -> "fw.j" */
    private fun descriptorToClassName(descriptor: String): String {
        if (descriptor.length >= 2 && descriptor.startsWith("L") && descriptor.endsWith(";")) {
            return descriptor.substring(1, descriptor.length - 1).replace('/', '.')
        }
        return descriptor
    }

    private fun readU4(bytes: ByteArray, offset: Int): Int {
        if (offset < 0 || offset + 4 > bytes.size) return -1
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }

    /**
     * 从 ClassLoader 的 dexElements 收集 APK 路径（含 split APK）。
     */
    private fun apkPaths(loader: ClassLoader): List<String> {
        val result = LinkedHashSet<String>()
        runCatching {
            val baseClass = Class.forName("dalvik.system.BaseDexClassLoader", false, null)
            val pathListField = baseClass.getDeclaredField("pathList").apply { isAccessible = true }
            val pathList = pathListField.get(loader) ?: return@runCatching
            val elementsField = pathList.javaClass.getDeclaredField("dexElements")
                .apply { isAccessible = true }
            val elements = elementsField.get(pathList) as? Array<*> ?: return@runCatching
            for (element in elements) {
                if (element == null) continue
                val path = elementApkPath(element) ?: continue
                result.add(path)
            }
        }
        return result.toList()
    }

    private fun elementApkPath(element: Any): String? {
        for (field in element.javaClass.declaredFields) {
            val value = runCatching {
                field.isAccessible = true
                field.get(element)
            }.getOrNull() ?: continue
            val path = when (value) {
                is File -> value.path
                is String -> value
                else -> continue
            }
            if (path.endsWith(".apk")) return path
        }
        return null
    }
}
