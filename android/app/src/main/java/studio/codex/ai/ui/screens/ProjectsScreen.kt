package studio.codex.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
fun ProjectsScreen(
    vm: AppViewModel,
    onOpen: (String) -> Unit,
    onAnalyze: () -> Unit,
    onSettings: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().background(Bg).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader(title = "My projects", label = "Workspace") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Surface2)
                        .clickable { onSettings() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = TextDim,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AccentSoft)
                        .clickable { onAnalyze() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "Naya project",
                        tint = AccentLight,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        if (vm.projects.isEmpty()) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Koi project nahi", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "APK import karo — analysis on-device hoga, koi server nahi chahiye.",
                    fontSize = 11.sp,
                    color = TextDim,
                )
                Spacer(Modifier.height(14.dp))
                PrimaryButton("APK import karo") { onAnalyze() }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(vm.projects, key = { it.id }) { project ->
                    GlassCard(Modifier.fillMaxWidth(), onClick = { onOpen(project.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    project.name,
                                    color = TextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(project.packageName, fontSize = 10.sp, color = TextFaint)
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    SimpleDateFormat("dd MMM, HH:mm", Locale.ENGLISH)
                                        .format(Date(project.analyzedAt)),
                                    fontSize = 9.5.sp,
                                    color = TextFaint,
                                )
                            }
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Surface2)
                                    .clickable { vm.deleteProject(project.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Delete",
                                    tint = Danger,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
