package studio.codex.ai.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.codex.ai.ui.components.*
import studio.codex.ai.ui.theme.*
import studio.codex.ai.vm.AppViewModel

private data class Lesson(
    val id: String,
    val title: String,
    val subtitle: String,
    val body: String,
)

private data class LessonUnit(
    val title: String,
    val subtitle: String,
    val color: Color,
    val lessons: List<Lesson>,
)

private val UNITS = listOf(
    LessonUnit(
        "Unit 1 · APK ki buniyad", "Andar kya hota hai", Accent,
        listOf(
            Lesson(
                "l1", "APK ke andar kya hai", "ZIP · DEX · resources",
                "APK ek ZIP archive hai. Andar classes.dex (compiled code), res/ (images, layouts), " +
                    "AndroidManifest.xml (id-card), lib/ (native libraries) aur META-INF/ (signature) hota hai. " +
                    "Source code nahi hota — DEX bytecode hota hai.",
            ),
            Lesson(
                "l2", "Manifest padhna", "Package · version · components",
                "Manifest batata hai app kaun hai: package name, version, minSdk, permissions aur components — " +
                    "Activity (screen), Service (background), Receiver (events), Provider (data).",
            ),
            Lesson(
                "l3", "Permissions aur risk", "Kaunsi khatarnak hai",
                "Har permission ek darwaza hai. INTERNET normal hai. SMS, contacts, location, INSTALL_PACKAGES " +
                    "sensitive hain. Declaration dekh kar intent confirm nahi hota.",
            ),
        ),
    ),
    LessonUnit(
        "Unit 2 · App ko samajhna", "Tech aur flow", Teal,
        listOf(
            Lesson(
                "l4", "DEX aur libraries", "App kis tech par bani",
                "DEX me library ke class names milte hain — Lkotlin/, Lretrofit2/, Landroidx/compose/. " +
                    "Inhe scan karke pata chalta hai app kis stack par bani hai.",
            ),
            Lesson(
                "l5", "MVVM flow", "Screen se data tak",
                "Screen input leti hai, ViewModel decide karta hai, Repository data laata hai. " +
                    "Yahi MVVM hai — kisi bhi app ka structure isi pattern par milta hai.",
            ),
            Lesson(
                "l6", "Ethics aur legal", "Kya allowed hai",
                "Apni app analyze karna theek hai. Open-source app padhna theek hai. " +
                    "Kisi ki paid app ka DRM todna ya repackage karke bechna galat hai.",
            ),
        ),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademyScreen(vm: AppViewModel) {
    var openLesson by remember { mutableStateOf<Lesson?>(null) }
    val sheetState = rememberModalBottomSheetState()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Bg),
        contentPadding = PaddingValues(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Spacer(Modifier.height(10.dp))
            ScreenHeader(title = "Academy", label = "Learning path")
            Spacer(Modifier.height(10.dp))
        }

        item { StatsCard(vm) }

        UNITS.forEach { unit ->
            item {
                Spacer(Modifier.height(14.dp))
                UnitBanner(unit)
                Spacer(Modifier.height(6.dp))
            }
            item {
                UnitPath(
                    unit = unit,
                    completed = vm.completed,
                    onOpen = { openLesson = it },
                )
            }
        }

        item { Spacer(Modifier.height(30.dp)) }
    }

    val lesson = openLesson
    if (lesson != null) {
        ModalBottomSheet(
            onDismissRequest = { openLesson = null },
            sheetState = sheetState,
            containerColor = Surface1,
        ) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 30.dp)) {
                SectionLabel("Lesson")
                Spacer(Modifier.height(8.dp))
                Text(lesson.title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(lesson.subtitle, color = TextDim, fontSize = 11.sp)
                Spacer(Modifier.height(18.dp))
                Text(lesson.body, color = TextPrimary, fontSize = 12.5.sp, lineHeight = 21.sp)
                Spacer(Modifier.height(22.dp))
                if (lesson.id in vm.completed) {
                    Text("Complete ✓", color = Ok, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                } else {
                    PrimaryButton("Complete karo · +20 XP") {
                        vm.completeLesson(lesson.id)
                        openLesson = null
                    }
                }
            }
        }
    }
}

/* ---------------- header stats ---------------- */

@Composable
private fun StatsCard(vm: AppViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(Teal.copy(alpha = 0.22f), Surface2, Accent.copy(alpha = 0.26f))
                )
            )
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionLabel("Level ${vm.xp / 200 + 1}")
                Spacer(Modifier.height(6.dp))
                Text("${vm.xp} XP", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
            }
            Column(horizontalAlignment = Alignment.End) {
                CodeXChip("${vm.streak} day streak", Warn)
                Spacer(Modifier.height(6.dp))
                CodeXChip("${vm.completed.size} lessons", Ok)
            }
        }
        Spacer(Modifier.height(14.dp))
        ProgressBar(vm.xp % 200 / 200f)
        Spacer(Modifier.height(8.dp))
        Text("Agla level ${(vm.xp / 200 + 1) * 200} XP par", fontSize = 10.sp, color = TextDim)
    }
}

/* ---------------- unit banner ---------------- */

@Composable
private fun UnitBanner(unit: LessonUnit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(unit.color.copy(alpha = 0.16f))
            .border(1.dp, unit.color.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(unit.title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            Text(unit.subtitle, color = TextDim, fontSize = 10.sp)
        }
        CodeXChip("${unit.lessons.size} lessons", unit.color)
    }
}

/* ---------------- winding path ---------------- */

@Composable
private fun UnitPath(
    unit: LessonUnit,
    completed: Set<String>,
    onOpen: (Lesson) -> Unit,
) {
    val rowHeight = 104.dp
    val count = unit.lessons.size

    Box(
        Modifier
            .fillMaxWidth()
            .height(rowHeight * count),
    ) {
        // dashed path behind the nodes
        Canvas(Modifier.matchParentSize()) {
            val rowPx = rowHeight.toPx()
            val amplitude = size.width * 0.20f
            val cx = size.width / 2f

            val points = List(count) { i ->
                Offset(
                    x = cx + if (i % 2 == 0) -amplitude else amplitude,
                    y = rowPx * i + rowPx / 2f,
                )
            }

            for (i in 0 until points.size - 1) {
                drawLine(
                    color = Color.White.copy(alpha = 0.13f),
                    start = points[i],
                    end = points[i + 1],
                    strokeWidth = 7f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 18f), 0f),
                )
            }
        }

        unit.lessons.forEachIndexed { index, lesson ->
            val done = lesson.id in completed
            val unlocked = index == 0 || unit.lessons[index - 1].id in completed
            val current = unlocked && !done

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .offset(y = rowHeight * index)
                    .padding(horizontal = 26.dp),
                contentAlignment = if (index % 2 == 0) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (current) {
                        StartBubble(unit.color)
                        Spacer(Modifier.height(4.dp))
                    }
                    PathNode(
                        number = index + 1,
                        done = done,
                        unlocked = unlocked,
                        current = current,
                        color = unit.color,
                        onClick = { if (unlocked) onOpen(lesson) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StartBubble(color: Color) {
    val transition = rememberInfiniteTransition()
    val bounce by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
    )

    Box(
        Modifier
            .offset(y = (-6 * bounce).dp)
            .clip(RoundedCornerShape(10.dp))
            .background(color)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            "START",
            color = Bg,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
        )
    }
}

@Composable
private fun PathNode(
    number: Int,
    done: Boolean,
    unlocked: Boolean,
    current: Boolean,
    color: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 900f),
    )

    val base = when {
        done -> Ok
        unlocked -> color
        else -> Surface3
    }

    Box(
        modifier = Modifier
            .size(84.dp)
            .scale(pressScale)
            .clickable(
                enabled = unlocked,
                interactionSource = interaction,
                indication = null,
            ) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        // 3D bottom edge (squashed ellipse)
        Box(
            Modifier
                .size(72.dp)
                .offset(y = if (pressed) 2.dp else 7.dp)
                .clip(CircleShape)
                .background(base.copy(alpha = if (unlocked) 0.55f else 0.3f)),
        )
        // main disc
        Box(
            Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            base.copy(alpha = if (unlocked) 1f else 0.5f),
                            base.copy(alpha = if (unlocked) 0.7f else 0.3f),
                        )
                    )
                )
                .border(
                    2.dp,
                    Color.White.copy(alpha = if (unlocked) 0.24f else 0.08f),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (done) "✓" else if (unlocked) number.toString() else "•",
                color = if (unlocked) Bg else TextFaint,
                fontSize = if (done) 28.sp else 21.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
        }
        if (current) {
            Box(
                Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .border(2.dp, color.copy(alpha = 0.45f), CircleShape),
            )
        }
    }
}
