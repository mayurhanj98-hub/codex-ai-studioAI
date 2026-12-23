package studio.codex.ai.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.codex.ai.ui.components.*
import studio.codex.ai.ui.theme.*
import studio.codex.ai.vm.AnalysisState
import studio.codex.ai.vm.AppViewModel

@Composable
fun AnalyzerScreen(
    vm: AppViewModel,
    onDone: (String) -> Unit,
) {
    val context = LocalContext.current
    val state = vm.analysis

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) vm.analyze(uri, displayName(context, uri))
    }

    LaunchedEffect(state) {
        if (state is AnalysisState.Done) onDone(state.project.id)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Bg).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(title = "APK analyzer", label = "On-device")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Accent.copy(alpha = 0.10f))
                .border(1.5.dp, Accent.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                .clickable(enabled = state !is AnalysisState.Running) {
                    picker.launch(arrayOf("application/vnd.android.package-archive", "application/zip", "*/*"))
                }
                .padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("APK chuno", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                "File picker khulega. Analysis phone par hi hota hai — koi upload nahi.",
                fontSize = 10.5.sp,
                color = TextDim,
                textAlign = TextAlign.Center,
            )
        }

        when (state) {
            is AnalysisState.Running -> {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text(state.stage, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    ProgressBar(state.progress / 100f)
                    Spacer(Modifier.height(8.dp))
                    Text("${state.progress}%", fontSize = 10.sp, color = TextDim)
                }
            }

            is AnalysisState.Failed -> {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Analysis fail hua", color = Danger, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(state.message, fontSize = 10.5.sp, color = TextDim)
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton("Dobara try karo") { vm.resetAnalysis() }
                }
            }

            else -> {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Kya nikalta hai", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    listOf(
                        "Package name, version, minSdk",
                        "Saari permissions + risk level",
                        "Activities, services, receivers, providers",
                        "DEX count, native libraries, tech stack",
                        "SHA-256 fingerprint",
                    ).forEach {
                        Row(Modifier.padding(vertical = 3.dp)) {
                            Text("•  ", color = Accent, fontSize = 11.sp)
                            Text(it, color = TextDim, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        Text(
            "Sirf wahi APK analyze karo jo tumhari hai ya jiske liye permission hai.",
            fontSize = 9.5.sp,
            color = TextFaint,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun displayName(context: Context, uri: Uri): String {
    var name = "selected.apk"
    runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                name = cursor.getString(idx) ?: name
            }
        }
    }
    return name
}
