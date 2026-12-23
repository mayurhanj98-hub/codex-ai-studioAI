package studio.codex.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.codex.ai.ui.components.*
import studio.codex.ai.ui.theme.*
import studio.codex.ai.vm.AppViewModel

@Composable
fun SettingsScreen(vm: AppViewModel) {
    var key by remember { mutableStateOf(vm.groqKey) }
    var saved by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader(title = "Settings", label = "Preferences")

        // ---------- API key ----------
        GlassCard(Modifier.fillMaxWidth()) {
            SectionLabel("AI engine")
            Spacer(Modifier.height(10.dp))
            Text("Groq API key (optional)", fontSize = 11.sp, color = TextDim)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = key,
                onValueChange = { key = it; saved = false },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("gsk_…", color = TextFaint, fontSize = 11.sp) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
            )
            Spacer(Modifier.height(10.dp))
            PrimaryButton(if (saved) "Save ho gaya ✓" else "Key save karo") {
                vm.saveKey(key)
                saved = true
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Key sirf tumhare phone par rehti hai. Khali chhodo to app offline mode me chalega.",
                fontSize = 9.5.sp,
                color = TextFaint,
            )
        }

        // ---------- model ----------
        GlassCard(Modifier.fillMaxWidth()) {
            SectionLabel("Model")
            Spacer(Modifier.height(8.dp))
            Text(
                if (vm.groqModel.isBlank()) "Abhi koi model select nahi hai"
                else vm.groqModel,
                fontSize = 11.5.sp,
                color = if (vm.groqModel.isBlank()) TextFaint else AccentLight,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Groq apne model IDs badalta rehta hai — isliye list live fetch hoti hai.",
                fontSize = 9.5.sp,
                color = TextFaint,
            )

            Spacer(Modifier.height(10.dp))

            when {
                vm.modelsLoading -> Text("Fetch ho raha hai…", fontSize = 11.sp, color = TextDim)

                vm.modelsError != null -> {
                    Text(vm.modelsError!!, fontSize = 10.5.sp, color = Danger)
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton("Dobara try karo") { vm.loadModels() }
                }

                vm.availableModels.isEmpty() ->
                    PrimaryButton("Models fetch karo") { vm.loadModels() }

                else -> {
                    vm.availableModels.forEach { model ->
                        val selected = model == vm.groqModel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) AccentSoft else Surface2)
                                .clickable { vm.selectModel(model) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                model,
                                fontSize = 10.5.sp,
                                color = if (selected) AccentLight else TextDim,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) Text("✓", color = AccentLight, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton("List refresh karo") { vm.loadModels() }
                }
            }
        }

        // ---------- offline ----------
        GlassCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Offline mode", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "On rahega to AI teacher bina internet ke local answers dega.",
                        fontSize = 9.5.sp,
                        color = TextDim,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = vm.offlineMode,
                    onCheckedChange = { vm.updateOfflineMode(it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = Bg, checkedTrackColor = Accent),
                )
            }
        }

        // ---------- data ----------
        GlassCard(Modifier.fillMaxWidth()) {
            SectionLabel("Data")
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                Text("Saved projects", fontSize = 11.sp, color = TextDim, modifier = Modifier.weight(1f))
                Text("${vm.projects.size}", fontSize = 11.sp, color = TextPrimary)
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                Text("XP", fontSize = 11.sp, color = TextDim, modifier = Modifier.weight(1f))
                Text("${vm.xp}", fontSize = 11.sp, color = TextPrimary)
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Sab data clear karo") { vm.clearEverything() }
        }

        GlassCard(Modifier.fillMaxWidth()) {
            Text("Authorized use only", color = Danger, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                "Sirf wahi APK analyze karo jo tumhari hai ya jiske liye tumhare paas permission hai. " +
                    "DRM, paid features ya security protections bypass karna allowed nahi hai.",
                fontSize = 10.5.sp,
                lineHeight = 16.sp,
                color = TextDim,
            )
        }

        GlassCard(Modifier.fillMaxWidth()) {
            SectionLabel("About")
            Spacer(Modifier.height(8.dp))
            Text("CodeX AI Studio · v0.5.0", fontSize = 11.5.sp, color = TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Analysis on-device hota hai: ZIP, binary manifest aur DEX strings. Koi file upload nahi hoti.",
                fontSize = 10.sp,
                color = TextDim,
            )
        }
    }
}
