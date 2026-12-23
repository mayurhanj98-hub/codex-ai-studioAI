package studio.codex.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.codex.ai.data.ApkInfo
import studio.codex.ai.data.ApkInspector
import studio.codex.ai.ui.components.*
import studio.codex.ai.ui.theme.*
import studio.codex.ai.vm.AppViewModel

private fun riskColor(risk: String): Color = when (risk) {
    "high" -> Danger
    "medium" -> Warn
    else -> Ok
}

private fun riskText(risk: String): String = when (risk) {
    "high" -> "HIGH"
    "medium" -> "MED"
    else -> "LOW"
}

@Composable
fun ResultScreen(
    vm: AppViewModel,
    projectId: String,
    onBack: () -> Unit,
    onAskAi: () -> Unit,
    onExplain: () -> Unit,
) {
    androidx.compose.runtime.LaunchedEffect(projectId) { vm.setActiveProject(projectId) }
    val project = remember(projectId) { vm.store.project(projectId) }
    val info = remember(projectId) { project?.let { ApkInfo.fromJson(it.infoJson) } }
    var expanded by remember { mutableStateOf<String?>(null) }

    if (info == null) {
        Column(Modifier.fillMaxSize().background(Bg).padding(18.dp)) {
            Text("Project nahi mila", color = TextPrimary)
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Wapas jao") { onBack() }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Bg),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(title = info.label ?: info.fileName, label = "Analysis report") {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Surface2)
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center,
                ) { Text("←", color = TextPrimary, fontSize = 16.sp) }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                info.packageName ?: "package nahi mila",
                fontSize = 11.sp,
                color = AccentLight,
                fontFamily = FontFamily.Monospace,
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(info.activities.size.toString(), "Activities", Modifier.weight(1f))
                StatTile(info.services.size.toString(), "Services", Modifier.weight(1f))
                StatTile(info.receivers.size.toString(), "Receivers", Modifier.weight(1f))
            }
        }

        item {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionLabel("App details")
                Spacer(Modifier.height(8.dp))
                DetailRow("Version", info.versionName ?: "—")
                DetailRow("Version code", info.versionCode ?: "—")
                DetailRow("Min SDK", info.minSdk ?: "—")
                DetailRow("Target SDK", info.targetSdk ?: "—")
                DetailRow("Size", ApkInspector.humanSize(info.sizeBytes))
                DetailRow("DEX files", info.dexCount.toString())
                DetailRow("ZIP entries", info.entryCount.toString())
                DetailRow("SHA-256", info.sha256.take(32) + "…")
            }
        }

        if (info.tech.isNotEmpty()) {
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    SectionLabel("Detected tech")
                    Spacer(Modifier.height(9.dp))
                    ChipRow {
                        info.tech.forEach { CodeXChip(it, AccentLight) }
                    }
                }
            }
        }

        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("Permissions")
                    Spacer(Modifier.weight(1f))
                    CodeXChip("${info.permissions.size}", TextDim)
                }
                Spacer(Modifier.height(6.dp))
                if (info.permissions.isEmpty()) {
                    Text("Koi permission nahi mili", fontSize = 11.sp, color = TextDim)
                }
                info.permissions.forEach { permission ->
                    val risk = ApkInspector.riskOf(permission)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { expanded = if (expanded == permission) null else permission }
                            .padding(vertical = 7.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(7.dp).clip(RoundedCornerShape(99.dp))
                                    .background(riskColor(risk)),
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                permission.removePrefix("android.permission."),
                                fontSize = 10.5.sp,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            CodeXChip(riskText(risk), riskColor(risk))
                        }
                        if (expanded == permission) {
                            Text(
                                explainPermission(permission),
                                fontSize = 10.sp,
                                color = TextDim,
                                modifier = Modifier.padding(start = 16.dp, top = 6.dp, end = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionLabel("Components")
                Spacer(Modifier.height(8.dp))
                ComponentList("Activities", info.activities)
                ComponentList("Services", info.services)
                ComponentList("Receivers", info.receivers)
                ComponentList("Providers", info.providers)
            }
        }

        if (info.nativeLibs.isNotEmpty()) {
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    SectionLabel("Native libraries")
                    Spacer(Modifier.height(8.dp))
                    info.nativeLibs.take(8).forEach {
                        Text(it, fontSize = 10.sp, color = TextDim, fontFamily = FontFamily.Monospace)
                        Spacer(Modifier.height(3.dp))
                    }
                }
            }
        }

        if (!info.manifestParsed) {
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Manifest parse nahi hua", color = Warn, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "Ye file valid APK nahi lagti, ya manifest unusual format me hai. ZIP-level details phir bhi sahi hain.",
                        fontSize = 10.sp,
                        color = TextDim,
                    )
                }
            }
        }

        item {
            PrimaryButton("3D me samjho (animated)") { onExplain() }
        }

        item {
            PrimaryButton("Is app ke baare me AI se poocho") { onAskAi() }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, fontSize = 11.sp, color = TextDim, modifier = Modifier.weight(1f))
        Text(value, fontSize = 11.sp, color = TextPrimary, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun ComponentList(title: String, items: List<String>) {
    if (items.isEmpty()) return
    Text(
        "$title (${items.size})",
        fontSize = 10.sp,
        color = AccentLight,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
    )
    items.take(6).forEach {
        Text(it.substringAfterLast('.'), fontSize = 10.5.sp, color = TextPrimary)
        Spacer(Modifier.height(3.dp))
    }
    if (items.size > 6) {
        Text("+${items.size - 6} more", fontSize = 9.5.sp, color = TextFaint)
    }
}

private fun explainPermission(permission: String): String = when {
    permission.contains("SMS") -> "SMS padhne ya bhejne ki permission. Kam hi apps ko genuinely chahiye — agar code me use nahi ho rahi to ye red flag hai."
    permission.contains("LOCATION") -> "User ki location. Precise location battery bhi khaati hai aur privacy sensitive hai."
    permission.contains("CAMERA") -> "Camera access. Sirf tab theek hai jab app actually photo/video leta ho."
    permission.contains("CONTACTS") -> "Contacts padhne ki permission. Bahut sensitive — misuse ka common source."
    permission.contains("RECORD_AUDIO") -> "Microphone. Background me chal sakta hai, isliye dhyan se dekho."
    permission.contains("INSTALL_PACKAGES") -> "Doosri APK install karne ki permission. Side-loading ke liye — high risk."
    permission.contains("SYSTEM_ALERT_WINDOW") -> "Doosri apps ke upar draw karna. Overlay attacks me use hota hai."
    permission.contains("INTERNET") -> "Network access. Lagbhag har app ke paas hota hai."
    permission.contains("STORAGE") -> "Files read/write. Android 13+ me iski jagah scoped media permissions aati hain."
    permission.contains("NOTIFICATION") -> "Notification dikhane ke liye. Android 13+ par runtime permission hai."
    else -> "Ye permission manifest me declare hai. Iska asli use code me dekhna padega — declaration se hi intent pata nahi chalta."
}
