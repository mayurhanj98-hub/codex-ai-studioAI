package studio.codex.ai.data

import org.json.JSONArray
import org.json.JSONObject

data class ApkInfo(
    val fileName: String = "",
    val sizeBytes: Long = 0,
    val sha256: String = "",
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
    val dexCount: Int = 0,
    val nativeLibs: List<String> = emptyList(),
    val tech: List<String> = emptyList(),
    val entryCount: Int = 0,
    val manifestParsed: Boolean = false,
) {
    fun toJson(): String {
        val o = JSONObject()
        o.put("fileName", fileName)
        o.put("sizeBytes", sizeBytes)
        o.put("sha256", sha256)
        o.put("packageName", packageName ?: "")
        o.put("versionName", versionName ?: "")
        o.put("versionCode", versionCode ?: "")
        o.put("minSdk", minSdk ?: "")
        o.put("targetSdk", targetSdk ?: "")
        o.put("label", label ?: "")
        o.put("permissions", JSONArray(permissions))
        o.put("activities", JSONArray(activities))
        o.put("services", JSONArray(services))
        o.put("receivers", JSONArray(receivers))
        o.put("providers", JSONArray(providers))
        o.put("dexCount", dexCount)
        o.put("nativeLibs", JSONArray(nativeLibs))
        o.put("tech", JSONArray(tech))
        o.put("entryCount", entryCount)
        o.put("manifestParsed", manifestParsed)
        return o.toString()
    }

    companion object {
        private fun arr(o: JSONObject, key: String): List<String> {
            val a = o.optJSONArray(key) ?: return emptyList()
            return (0 until a.length()).map { a.optString(it) }.filter { it.isNotEmpty() }
        }

        fun fromJson(raw: String): ApkInfo {
            val o = runCatching { JSONObject(raw) }.getOrElse { return ApkInfo() }
            return ApkInfo(
                fileName = o.optString("fileName"),
                sizeBytes = o.optLong("sizeBytes"),
                sha256 = o.optString("sha256"),
                packageName = o.optString("packageName").ifEmpty { null },
                versionName = o.optString("versionName").ifEmpty { null },
                versionCode = o.optString("versionCode").ifEmpty { null },
                minSdk = o.optString("minSdk").ifEmpty { null },
                targetSdk = o.optString("targetSdk").ifEmpty { null },
                label = o.optString("label").ifEmpty { null },
                permissions = arr(o, "permissions"),
                activities = arr(o, "activities"),
                services = arr(o, "services"),
                receivers = arr(o, "receivers"),
                providers = arr(o, "providers"),
                dexCount = o.optInt("dexCount"),
                nativeLibs = arr(o, "nativeLibs"),
                tech = arr(o, "tech"),
                entryCount = o.optInt("entryCount"),
                manifestParsed = o.optBoolean("manifestParsed"),
            )
        }
    }
}
