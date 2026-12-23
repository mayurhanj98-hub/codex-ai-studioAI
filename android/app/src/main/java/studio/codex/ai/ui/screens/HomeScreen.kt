package studio.codex.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.codex.ai.ui.components.*
import studio.codex.ai.ui.theme.*
import studio.codex.ai.vm.AppViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onNavigate: (String) -> Unit,
) {
    val today = SimpleDateFormat("EEEE · dd MMM", Locale.ENGLISH).format(Date())

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Bg),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionLabel(today)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Kya banayenge aaj?",
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                    )
                }
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Surface2)
                        .clickable { onNavigate("settings") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = TextDim,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Apni APK import karo — manifest, permissions, components sab on-device padho.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextDim,
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Accent.copy(alpha = 0.32f), Surface2, Teal.copy(alpha = 0.16f))
                        )
                    )
                    .padding(20.dp),
            ) {
                SectionLabel("Start here")
                Spacer(Modifier.height(10.dp))
                Text("APK import karo", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "File chuno, analysis on-device chalega. Internet ki zaroorat nahi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextDim,
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton("Analyze an APK", Modifier.width(200.dp)) { onNavigate("analyzer") }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(Modifier.weight(1f), onClick = { onNavigate("projects") }) {
                    Text("Projects", fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("${vm.projects.size} saved", fontSize = 10.5.sp, color = TextDim)
                }
                GlassCard(Modifier.weight(1f), onClick = { onNavigate("teacher") }) {
                    Text("AI teacher", fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("Poocho kuch bhi", fontSize = 10.5.sp, color = TextDim)
                }
            }
        }

        item {
            GlassCard(Modifier.fillMaxWidth(), onClick = { onNavigate("academy") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${vm.streak}-day streak", fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        ProgressBar(vm.xp % 200 / 200f)
                        Spacer(Modifier.height(6.dp))
                        Text("${vm.xp} XP · agla level ${(vm.xp / 200 + 1) * 200} XP par", fontSize = 10.sp, color = TextDim)
                    }
                    Spacer(Modifier.width(14.dp))
                    CodeXChip("Level ${vm.xp / 200 + 1}", AccentLight)
                }
            }
        }

        item {
            GlassCard(Modifier.fillMaxWidth(), onClick = { onNavigate("settings") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Surface2),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = null,
                            tint = TextDim,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Settings", color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(3.dp))
                        Text("API key, offline mode, data clear", fontSize = 10.sp, color = TextDim)
                    }
                    Text("›", color = TextFaint, fontSize = 16.sp)
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Recent projects", fontWeight = FontWeight.Bold, color = TextPrimary)
        }

        if (vm.projects.isEmpty()) {
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Abhi koi project nahi", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("Pehli APK import karo — upar wale button se.", fontSize = 11.sp, color = TextDim)
                }
            }
        } else {
            items(vm.projects.take(4)) { project ->
                GlassCard(Modifier.fillMaxWidth(), onClick = { onNavigate("result/${project.id}") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(AccentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("APK", fontSize = 9.sp, color = AccentLight, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(project.name, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(3.dp))
                            Text(project.packageName, fontSize = 10.sp, color = TextFaint)
                        }
                        Text("›", color = TextFaint, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
