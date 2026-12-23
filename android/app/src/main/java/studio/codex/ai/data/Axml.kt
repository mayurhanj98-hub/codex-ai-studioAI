package studio.codex.ai.data

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal Android binary XML (AXML) reader.
 * Sirf wahi padhta hai jo manifest ke liye chahiye — koi library nahi.
 */
object Axml {

    data class Manifest(
        val packageName: String? = null,
        val versionName: String? = null,
        val versionCode: String? = null,
        val minSdk: String? = null,
        val targetSdk: String? = null,
        val label: String? = null,
        val permissions: List<String> = emptyList(),
        val activities: List<String> = emptyList(),
        val services: List<String> = emptyList(),
        val receivers: List<String> = emptyList(),
        val providers: List<String> = emptyList(),
        val parsed: Boolean = false,
    )

    private const val CHUNK_STRING_POOL = 0x0001
    private const val CHUNK_RESOURCE_MAP = 0x0180
    private const val CHUNK_START_ELEMENT = 0x0102
    private const val CHUNK_END_ELEMENT = 0x0103

    private const val TYPE_STRING = 0x03
    private const val TYPE_INT_DEC = 0x10
    private const val TYPE_INT_HEX = 0x11
    private const val TYPE_INT_BOOLEAN = 0x12

    fun parse(bytes: ByteArray): Manifest {
        if (bytes.size < 8) return Manifest()

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var strings = emptyList<String>()
        val permissions = mutableListOf<String>()
        val activities = mutableListOf<String>()
        val services = mutableListOf<String>()
        val receivers = mutableListOf<String>()
        val providers = mutableListOf<String>()

        var packageName: String? = null
        var versionName: String? = null
        var versionCode: String? = null
        var minSdk: String? = null
        var targetSdk: String? = null
        var label: String? = null

        var pos = 8
        val end = minOf(buf.capacity(), 8 * 1024 * 1024)

        while (pos + 8 <= end) {
            buf.position(pos)
            val type = buf.short.toInt() and 0xFFFF
            val headerSize = buf.short.toInt() and 0xFFFF
            val chunkSize = buf.int
            if (chunkSize <= 0 || pos + chunkSize > end) break

            when (type) {
                CHUNK_STRING_POOL -> strings = readStringPool(buf, pos, headerSize, chunkSize)

                CHUNK_START_ELEMENT -> {
                    if (strings.isNotEmpty()) {
                        val nameIdx = buf.getInt(pos + 8 + 4 + 4 + 4)
                        val element = strings.getOrNull(nameIdx)
                        val attrStart = buf.getShort(pos + 8 + 4 + 4 + 4 + 4).toInt() and 0xFFFF
                        val attrSize = buf.getShort(pos + 8 + 4 + 4 + 4 + 4 + 2).toInt() and 0xFFFF
                        val attrCount = buf.getShort(pos + 8 + 4 + 4 + 4 + 4 + 4).toInt() and 0xFFFF

                        val attrs = readAttributes(buf, pos + headerSize + attrStart, attrSize, attrCount, strings)

                        when (element) {
                            "manifest" -> {
                                packageName = attrs["package"] ?: packageName
                                versionName = attrs["versionName"] ?: versionName
                                versionCode = attrs["versionCode"] ?: versionCode
                            }
                            "uses-sdk" -> {
                                minSdk = attrs["minSdkVersion"] ?: minSdk
                                targetSdk = attrs["targetSdkVersion"] ?: targetSdk
                            }
                            "application" -> label = attrs["label"] ?: label
                            "uses-permission", "uses-permission-sdk-23" -> {
                                attrs["name"]?.let { permissions.add(it) }
                            }
                            "activity", "activity-alias" -> attrs["name"]?.let { activities.add(it) }
                            "service" -> attrs["name"]?.let { services.add(it) }
                            "receiver" -> attrs["name"]?.let { receivers.add(it) }
                            "provider" -> attrs["name"]?.let { providers.add(it) }
                        }
                    }
                }
            }
            pos += chunkSize
        }

        return Manifest(
            packageName = packageName,
            versionName = versionName,
            versionCode = versionCode,
            minSdk = minSdk,
            targetSdk = targetSdk,
            label = label,
            permissions = permissions.distinct(),
            activities = activities.distinct(),
            services = services.distinct(),
            receivers = receivers.distinct(),
            providers = providers.distinct(),
            parsed = packageName != null,
        )
    }

    private fun readStringPool(buf: ByteBuffer, start: Int, headerSize: Int, chunkSize: Int): List<String> {
        val count = buf.getInt(start + 8)
        val flags = buf.getInt(start + 16)
        val stringsStart = buf.getInt(start + 20)
        val utf8 = (flags and 0x100) != 0
        val out = ArrayList<String>(minOf(count, 4096))

        for (i in 0 until minOf(count, 4096)) {
            val offsetPos = start + headerSize + i * 4
            if (offsetPos + 4 > start + chunkSize) break
            val offset = buf.getInt(offsetPos)
            val p = start + stringsStart + offset
            if (p <= 0 || p >= buf.capacity()) { out.add(""); continue }
            out.add(if (utf8) readUtf8(buf, p) else readUtf16(buf, p))
        }
        return out
    }

    private fun readUtf8(buf: ByteBuffer, p0: Int): String {
        var p = p0
        var len = buf.get(p).toInt() and 0xFF
        p += 1
        if (len and 0x80 != 0) {
            len = ((len and 0x7F) shl 8) or (buf.get(p).toInt() and 0xFF)
            p += 1
        }
        len = minOf(len, 2048)
        if (p + len > buf.capacity()) return ""
        val arr = ByteArray(len)
        for (i in 0 until len) arr[i] = buf.get(p + i)
        return String(arr, Charsets.UTF_8)
    }

    private fun readUtf16(buf: ByteBuffer, p0: Int): String {
        var p = p0
        var len = buf.getShort(p).toInt() and 0xFFFF
        p += 2
        if (len and 0x8000 != 0) {
            len = ((len and 0x7FFF) shl 16) or (buf.getShort(p).toInt() and 0xFFFF)
            p += 2
        }
        len = minOf(len, 2048)
        if (p + len * 2 > buf.capacity()) return ""
        val chars = CharArray(len)
        for (i in 0 until len) chars[i] = buf.getChar(p + i * 2)
        return String(chars)
    }

    private fun readAttributes(
        buf: ByteBuffer,
        attrStart: Int,
        attrSize: Int,
        attrCount: Int,
        strings: List<String>,
    ): Map<String, String> {
        val out = HashMap<String, String>()
        val step = if (attrSize > 0) attrSize else 20
        for (i in 0 until minOf(attrCount, 64)) {
            val base = attrStart + i * step
            if (base + 20 > buf.capacity()) break
            val nameIdx = buf.getInt(base + 4)
            val rawIdx = buf.getInt(base + 8)
            val dataType = buf.get(base + 15).toInt() and 0xFF
            val data = buf.getInt(base + 16)

            val name = strings.getOrNull(nameIdx) ?: continue
            val value: String? = when {
                rawIdx >= 0 -> strings.getOrNull(rawIdx)
                dataType == TYPE_STRING -> strings.getOrNull(data)
                dataType == TYPE_INT_BOOLEAN -> if (data != 0) "true" else "false"
                dataType == TYPE_INT_HEX -> "0x" + Integer.toHexString(data)
                dataType == TYPE_INT_DEC -> data.toString()
                else -> null
            }
            if (value != null) out[name] = value
        }
        return out
    }
}
