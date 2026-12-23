package studio.codex.ai.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.codex.ai.data.ApkInfo
import studio.codex.ai.data.ApkInspector
import studio.codex.ai.ui.components.*
import studio.codex.ai.ui.theme.*
import studio.codex.ai.vm.AppViewModel

private data class Layer(
    val key: String,
    val title: String,
    val color: Color,
    val tag: String,
    val body: (ApkInfo) -> String,
)

private val LAYERS = listOf(
    Layer("manifest", "Manifest", AccentLight, "id-card") { info ->
        "AndroidManifest.xml app ka id-card hai — package ${info.packageName ?: "?"}, version ${info.versionName ?: "?"}, " +
            "minSdk ${info.minSdk ?: "?"}. Isme saare components bhi likhe hote hain. Ye binary XML hota hai, " +
            "isliye normally padha nahi ja sakta."
    },
    Layer("dex", "Code", Ok, "bytecode") { info ->
        "${info.dexCount} DEX file. Yahan compiled bytecode hai, source code nahi. " +
            "Library ke naam isi ke andar milte hain: " +
            (if (info.tech.isEmpty()) "is app me koi pehchani hui library nahi mili." else info.tech.joinToString(", ") + ".")
    },
    Layer("res", "Resources", Teal, "assets") { info ->
        "${info.entryCount} ZIP entries — images, layouts, strings, fonts. " +
            "Total size ${ApkInspector.humanSize(info.sizeBytes)}. APK ka sabse bada hissa aksar yahi hota hai."
    },
    Layer("sig", "Signature", Warn, "trust") { info ->
        "Signing block APK ko tamper-proof banata hai. SHA-256: ${info.sha256.take(28)}… " +
            "File modify karte hi signature toot jaata hai."
    },
)

@Composable
fun ExplainScreen(vm: AppViewModel, projectId: String, onBack: () -> Unit, onAskAi: () -> Unit) {
    val info = remember(projectId) { vm.projectInfo(projectId) }
    var selected by remember { mutableStateOf("manifest") }

    if (info == null) {
        Column(Modifier.fillMaxSize().background(Bg).padding(18.dp)) {
            Text("Project nahi mila", color = TextPrimary)
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Wapas") { onBack() }
        }
        return
    }

    val layer = LAYERS.firstOrNull { it.key == selected } ?: LAYERS.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(title = "APK anatomy", label = "3D view") {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Surface2)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) { Text("←", color = TextPrimary, fontSize = 16.sp) }
        }

        Text(
            info.label ?: info.fileName,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )

        Stack3D(selected = selected, onSelect = { selected = it })

        ChipRow {
            LAYERS.forEach { l ->
                CodeXChip(
                    l.title,
                    if (l.key == selected) l.color else TextFaint,
                    Modifier.clickable { selected = l.key },
                )
            }
        }

        GlassCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(RoundedCornerShape(99.dp)).background(layer.color))
                Spacer(Modifier.width(8.dp))
                Text(layer.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                CodeXChip(layer.tag, layer.color)
            }
            Spacer(Modifier.height(10.dp))
            Text(layer.body(info), fontSize = 11.5.sp, color = TextPrimary, lineHeight = 19.sp)
        }

        PrimaryButton("AI se is app ke baare me poocho") { onAskAi() }
    }
}

@Composable
private fun Stack3D(selected: String, onSelect: (String) -> Unit) {
    val transition = rememberInfiniteTransition()
    val float by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.radialGradient(
                    listOf(Accent.copy(alpha = 0.16f), Color.Transparent),
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        LAYERS.forEachIndexed { index, layer ->
            val isSelected = layer.key == selected
            val lift by animateFloatAsState(
                targetValue = if (isSelected) 26f else 0f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 320f),
            )
            val bob = (float - 0.5f) * 8f * (index + 1) / 4f

            Box(
                modifier = Modifier
                    .width(232.dp)
                    .height(124.dp)
                    .offset(y = ((index - 1.5f) * 44).dp - lift.dp + bob.dp)
                    .graphicsLayer {
                        rotationX = 48f
                        cameraDistance = 18f * density
                        alpha = if (isSelected) 1f else 0.62f
                    }
                    .shadow(
                        elevation = if (isSelected) 26.dp else 6.dp,
                        shape = RoundedCornerShape(26.dp),
                        ambientColor = layer.color,
                        spotColor = layer.color,
                    )
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                layer.color.copy(alpha = 0.92f),
                                layer.color.copy(alpha = 0.34f),
                            )
                        )
                    )
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = Color.White.copy(alpha = if (isSelected) 0.65f else 0.16f),
                        shape = RoundedCornerShape(26.dp),
                    )
                    .clickable { onSelect(layer.key) },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        layer.title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        layer.tag.uppercase(),
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 8.5.sp,
                        letterSpacing = 1.4.sp,
                    )
                }
            }
        }
    }
}
