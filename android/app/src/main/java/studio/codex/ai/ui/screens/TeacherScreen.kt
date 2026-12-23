package studio.codex.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import studio.codex.ai.data.ApkContext
import studio.codex.ai.data.GroqClient
import studio.codex.ai.ui.components.*
import studio.codex.ai.ui.theme.*
import studio.codex.ai.vm.AppViewModel

private data class Msg(val fromUser: Boolean, val text: String)

@Composable
fun TeacherScreen(vm: AppViewModel) {
    val scope = rememberCoroutineScope()
    val info = vm.activeProjectInfo()
    val listState = rememberLazyListState()

    var draft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var lastModel by remember { mutableStateOf("") }

    val messages = remember(info?.packageName) {
        mutableStateListOf(
            Msg(
                false,
                if (info == null)
                    "Hi! Main CodeX Teacher hoon. Pehle koi APK analyze karo — phir main us app ke baare me detail bata sakta hoon."
                else
                    "${info.label ?: info.fileName} load ho gaya. Package ${info.packageName}, " +
                        "${info.permissions.size} permissions, ${info.activities.size} activities. Kya jaanna hai?"
            )
        )
    }

    fun send(text: String) {
        if (text.isBlank() || busy) return
        messages.add(Msg(true, text))
        draft = ""

        val key = vm.groqKey
        if (key.isBlank() || vm.offlineMode) {
            messages.add(Msg(false, localAnswer(text, info)))
            return
        }

        val candidates = (listOf(vm.groqModel) + vm.availableModels)
            .filter { it.isNotBlank() }
            .distinct()

        if (candidates.isEmpty()) {
            messages.add(Msg(false, "Koi model set nahi hai. Settings me 'Models fetch karo' dabao."))
            return
        }

        busy = true
        scope.launch {
            var lastError = "Kuch nahi chala"
            var answer: String? = null
            val system = ApkContext.systemPrompt(info)

            for (model in candidates.take(3)) {
                val result = withContext(Dispatchers.IO) {
                    GroqClient.ask(key, model, system, text)
                }
                if (result.isSuccess) {
                    answer = result.getOrNull()
                    lastModel = model
                    if (model != vm.groqModel) vm.selectModel(model)
                    break
                }
                lastError = result.exceptionOrNull()?.message ?: "error"
            }

            busy = false
            messages.add(Msg(false, answer ?: "Fail hua: $lastError"))
        }
    }

    LaunchedEffect(messages.size, busy) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .imePadding()
            .padding(horizontal = 18.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        ScreenHeader(
            title = "AI teacher",
            label = if (vm.offlineMode || vm.groqKey.isBlank()) "Offline mode" else "Groq · live",
        )
        Spacer(Modifier.height(10.dp))

        // context strip
        GlassCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(AccentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("APK", fontSize = 8.5.sp, color = AccentLight, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        info?.let { it.label ?: it.fileName } ?: "Koi app load nahi",
                        color = TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        info?.let { "${it.packageName ?: "?"} · ${it.permissions.size} permissions" }
                            ?: "Analyzer se APK import karo",
                        fontSize = 9.sp,
                        color = TextDim,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (info != null) CodeXChip("context ✓", Ok)
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(messages) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start,
                ) {
                    Box(
                        Modifier
                            .widthIn(max = 280.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (msg.fromUser) AccentSoft else Surface1)
                            .padding(13.dp),
                    ) {
                        Column {
                            Text(
                                if (msg.fromUser) "You" else "CodeX",
                                fontSize = 8.5.sp,
                                color = if (msg.fromUser) AccentLight else Teal,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(5.dp))
                            RichAnswer(msg.text)
                        }
                    }
                }
            }
            if (busy) {
                item {
                    Text("Soch raha hoon…", fontSize = 10.5.sp, color = TextFaint, modifier = Modifier.padding(6.dp))
                }
            }
            if (lastModel.isNotBlank()) {
                item {
                    Text("model: $lastModel", fontSize = 8.sp, color = TextFaint, modifier = Modifier.padding(4.dp))
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // suggestion chips — scrollable, squeeze nahi honge
        val prompts = if (info == null) {
            listOf("APK kya hota hai?", "Permissions kyun?")
        } else {
            listOf("Is app ka use kya hai?", "Permissions safe hain?", "Tech stack batao")
        }
        ChipRow {
            prompts.forEach { prompt ->
                CodeXChip(prompt, TextDim, Modifier.clickable(enabled = !busy) { send(prompt) })
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Kuch bhi poocho…", color = TextFaint, fontSize = 11.5.sp) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                shape = RoundedCornerShape(16.dp),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send(draft) }),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (busy) Surface3 else Accent)
                    .clickable(enabled = !busy) { send(draft) },
                contentAlignment = Alignment.Center,
            ) {
                Text("↑", color = if (busy) TextFaint else Bg, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun RichAnswer(text: String) {
    Column {
        text.split("\n").forEach { raw ->
            val line = raw.trim()
            when {
                line.isEmpty() -> Spacer(Modifier.height(5.dp))
                line.startsWith("- ") || line.startsWith("• ") -> {
                    Row(Modifier.padding(vertical = 1.dp)) {
                        Text("•", color = Accent, fontSize = 11.5.sp)
                        Spacer(Modifier.width(7.dp))
                        Text(
                            line.removePrefix("- ").removePrefix("• ").trim(),
                            fontSize = 11.5.sp,
                            color = TextPrimary,
                            lineHeight = 18.sp,
                        )
                    }
                }
                else -> Text(line, fontSize = 11.5.sp, color = TextPrimary, lineHeight = 18.sp)
            }
        }
    }
}

private fun localAnswer(question: String, info: studio.codex.ai.data.ApkInfo?): String {
    val q = question.lowercase()

    if (info != null) {
        when {
            q.contains("permission") -> {
                val risky = info.permissions.filter {
                    studio.codex.ai.data.ApkInspector.riskOf(it) == "high"
                }
                return if (risky.isEmpty())
                    "Is app me ${info.permissions.size} permissions hain aur koi high-risk nahi mili. Common: " +
                        info.permissions.take(4).joinToString(", ") { it.removePrefix("android.permission.") } + "."
                else
                    "Is app me ${risky.size} high-risk permission mile: " +
                        risky.take(4).joinToString(", ") { it.removePrefix("android.permission.") } +
                        ". Declaration dekh kar use confirm nahi hota."
            }
            q.contains("tech") || q.contains("stack") ->
                return if (info.tech.isEmpty()) "DEX strings me koi pehchani hui library nahi mili."
                else "Detected tech: ${info.tech.joinToString(", ")}."
            q.contains("use") || q.contains("kya karta") || q.contains("kaam") ->
                return "${info.label ?: info.fileName} ka package ${info.packageName} hai, version ${info.versionName}. " +
                    "Isme ${info.activities.size} activities aur ${info.services.size} services hain."
            q.contains("dex") -> return "Is APK me ${info.dexCount} DEX file hain."
        }
    }

    return when {
        q.contains("apk") ->
            "APK ek ZIP file hai jisme compiled code (DEX), resources aur AndroidManifest.xml hota hai."
        q.contains("permission") ->
            "Permissions manifest me declare hoti hain. Kuch normal (INTERNET), kuch sensitive (SMS, location)."
        else ->
            "Is sawaal ke liye context chahiye. Pehle APK analyze karo, ya Settings me Groq key daal ke live mode on karo."
    }
}
