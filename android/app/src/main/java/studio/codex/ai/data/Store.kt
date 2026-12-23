package studio.codex.ai.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedProject(
    val id: String,
    val name: String,
    val packageName: String,
    val analyzedAt: Long,
    val infoJson: String,
)

class Store(context: Context) {

    private val prefs = context.getSharedPreferences("codex_store", Context.MODE_PRIVATE)

    // ---------- projects ----------
    fun projects(): List<SavedProject> {
        val raw = prefs.getString("projects", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrElse { return emptyList() }
        val out = mutableListOf<SavedProject>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                SavedProject(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    packageName = o.optString("packageName"),
                    analyzedAt = o.optLong("analyzedAt"),
                    infoJson = o.optString("infoJson"),
                )
            )
        }
        return out.sortedByDescending { it.analyzedAt }
    }

    fun saveProject(info: ApkInfo): SavedProject {
        val project = SavedProject(
            id = System.currentTimeMillis().toString(),
            name = info.label ?: info.fileName,
            packageName = info.packageName ?: "unknown",
            analyzedAt = System.currentTimeMillis(),
            infoJson = info.toJson(),
        )
        val list = projects().filterNot { it.packageName == project.packageName && it.packageName != "unknown" }
        val arr = JSONArray()
        (list + project).forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("packageName", p.packageName)
                    .put("analyzedAt", p.analyzedAt)
                    .put("infoJson", p.infoJson)
            )
        }
        prefs.edit().putString("projects", arr.toString()).apply()
        return project
    }

    fun deleteProject(id: String) {
        val arr = JSONArray()
        projects().filterNot { it.id == id }.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("packageName", p.packageName)
                    .put("analyzedAt", p.analyzedAt)
                    .put("infoJson", p.infoJson)
            )
        }
        prefs.edit().putString("projects", arr.toString()).apply()
    }

    fun project(id: String): SavedProject? = projects().firstOrNull { it.id == id }

    // ---------- learning ----------
    var xp: Int
        get() = prefs.getInt("xp", 0)
        set(value) = prefs.edit().putInt("xp", value).apply()

    var streak: Int
        get() = prefs.getInt("streak", 0)
        set(value) = prefs.edit().putInt("streak", value).apply()

    var lastStudyDay: String
        get() = prefs.getString("lastStudyDay", "") ?: ""
        set(value) = prefs.edit().putString("lastStudyDay", value).apply()

    fun completedLessons(): Set<String> =
        prefs.getStringSet("completed", emptySet())?.toSet() ?: emptySet()

    fun completeLesson(id: String): Boolean {
        if (id in completedLessons()) return false
        val set = completedLessons().toMutableSet()
        set.add(id)
        prefs.edit().putStringSet("completed", set).apply()
        xp += 20

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (lastStudyDay != today) {
            val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(Date(System.currentTimeMillis() - 86_400_000L))
            streak = if (lastStudyDay == yesterday) streak + 1 else 1
            lastStudyDay = today
        }
        return true
    }

    // ---------- settings ----------
    var groqKey: String
        get() = prefs.getString("groqKey", "") ?: ""
        set(value) = prefs.edit().putString("groqKey", value).apply()

    var groqModel: String
        get() = prefs.getString("groqModel", "") ?: ""
        set(value) = prefs.edit().putString("groqModel", value).apply()

    var offlineMode: Boolean
        get() = prefs.getBoolean("offlineMode", true)
        set(value) = prefs.edit().putBoolean("offlineMode", value).apply()

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}
