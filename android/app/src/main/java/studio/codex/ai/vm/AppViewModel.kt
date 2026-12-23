package studio.codex.ai.vm

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import studio.codex.ai.data.ApkInfo
import studio.codex.ai.data.GroqClient
import studio.codex.ai.data.ApkInspector
import studio.codex.ai.data.SavedProject
import studio.codex.ai.data.Store
import java.io.File

sealed interface AnalysisState {
    data object Idle : AnalysisState
    data class Running(val stage: String, val progress: Int) : AnalysisState
    data class Done(val project: SavedProject) : AnalysisState
    data class Failed(val message: String) : AnalysisState
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    val store = Store(app)

    var projects by mutableStateOf(store.projects())
        private set

    var activeProjectId by mutableStateOf<String?>(null)
        private set

    var analysis by mutableStateOf<AnalysisState>(AnalysisState.Idle)
        private set

    var xp by mutableStateOf(store.xp)
        private set

    var streak by mutableStateOf(store.streak)
        private set

    var completed by mutableStateOf(store.completedLessons())
        private set

    var groqKey by mutableStateOf(store.groqKey)
        private set

    var offlineMode by mutableStateOf(store.offlineMode)
        private set

    var groqModel by mutableStateOf(store.groqModel)
        private set

    var availableModels by mutableStateOf<List<String>>(emptyList())
        private set

    var modelsLoading by mutableStateOf(false)
        private set

    var modelsError by mutableStateOf<String?>(null)
        private set

    fun analyze(uri: Uri, displayName: String) {
        if (analysis is AnalysisState.Running) return
        analysis = AnalysisState.Running("Shuru ho raha hai", 0)

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    val cache = File(app.cacheDir, "import_${System.currentTimeMillis()}.apk")
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        cache.outputStream().use { out -> input.copyTo(out) }
                    } ?: error("File khul nahi payi")

                    val info: ApkInfo = ApkInspector.inspect(cache, displayName) { stage, pct ->
                        analysis = AnalysisState.Running(stage, pct)
                    }
                    cache.delete()
                    info
                }
            }

            outcome.onSuccess { info ->
                val project = store.saveProject(info)
                projects = store.projects()
                analysis = AnalysisState.Done(project)
            }.onFailure {
                analysis = AnalysisState.Failed(it.message ?: "Analysis fail ho gaya")
            }
        }
    }

    fun resetAnalysis() {
        analysis = AnalysisState.Idle
    }

    fun deleteProject(id: String) {
        store.deleteProject(id)
        projects = store.projects()
    }

    fun setActiveProject(id: String) {
        activeProjectId = id
    }

    fun activeProjectInfo(): ApkInfo? = activeProjectId?.let { projectInfo(it) }

    fun projectInfo(id: String): ApkInfo? =
        store.project(id)?.let { ApkInfo.fromJson(it.infoJson) }

    fun completeLesson(id: String) {
        if (store.completeLesson(id)) {
            xp = store.xp
            streak = store.streak
            completed = store.completedLessons()
        }
    }

    fun saveKey(key: String) {
        store.groqKey = key.trim()
        groqKey = store.groqKey
    }

    fun loadModels() {
        val key = store.groqKey
        if (key.isBlank()) {
            modelsError = "Pehle API key save karo"
            return
        }
        modelsLoading = true
        modelsError = null

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { GroqClient.listModels(key) }
            modelsLoading = false
            result.onSuccess { list ->
                availableModels = list
                if (groqModel.isBlank() || list.none { it == groqModel }) {
                    selectModel(list.first())
                }
            }.onFailure {
                modelsError = it.message ?: "Models fetch nahi hue"
            }
        }
    }

    fun selectModel(model: String) {
        store.groqModel = model
        groqModel = model
    }

    fun updateOfflineMode(value: Boolean) {
        store.offlineMode = value
        offlineMode = value
    }

    fun clearEverything() {
        store.clearAll()
        projects = emptyList()
        xp = 0
        streak = 0
        completed = emptySet()
        groqKey = ""
        groqModel = ""
        availableModels = emptyList()
        offlineMode = true
    }
}
