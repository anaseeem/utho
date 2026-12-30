package com.nasu.utho

import android.content.Context
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.sin

object C {
    val Bg = Color(0xFF0A0E0D)
    val Card = Color(0xFF121816)
    val Card2 = Color(0xFF18201D)
    val Line = Color(0xFF24302B)
    val Text = Color(0xFFF4F1E8)
    val Muted = Color(0xFFA9B4AA)
    val Mint = Color(0xFF34D399)
    val MintDark = Color(0xFF06231A)
    val Hero = Color(0xFFD9EDE2)
    val HeroText = Color(0xFF0C1F18)
    val Amber = Color(0xFFF5B544)
    val AmberBg = Color(0xFF2A1E08)
    val Red = Color(0xFFFF7A6B)
    val Skin = Color(0xFFEFE6D2)
    val Far = Color(0xFF8FA398)
    val Pants = Color(0xFF3E5C50)
    val Prop = Color(0xFF2A3833)
    val Prop2 = Color(0xFF3B4D45)
}

data class LogEntry(val date: String, val type: String, val mins: Int, val xp: Int)
data class TestEntry(val date: String, val push: Int, val squat: Int, val plank: Int, val wall: Int)

class Store(ctx: Context) {
    private val p = ctx.getSharedPreferences("utho_native", Context.MODE_PRIVATE)
    var onboarded by mutableStateOf(p.getBoolean("onboarded", false))
    var startDay by mutableLongStateOf(p.getLong("startDay", LocalDate.now().toEpochDay()))
    var xp by mutableIntStateOf(p.getInt("xp", 0))
    var energy by mutableIntStateOf(p.getInt("energy", 2))
    var mode by mutableStateOf(p.getString("mode", "bed") ?: "bed")
    var voice by mutableStateOf(p.getBoolean("voice", true))
    var tempo by mutableIntStateOf(p.getInt("tempo", 3))
    var reminders by mutableStateOf(p.getBoolean("reminders", false))
    var remind1 by mutableStateOf(p.getString("remind1", "09:00") ?: "09:00")
    var remind2 by mutableStateOf(p.getString("remind2", "19:00") ?: "19:00")
    var logs by mutableStateOf(parseLogs(p.getString("logs", "") ?: ""))
    var tests by mutableStateOf(parseTests(p.getString("tests", "") ?: ""))
    var checksDate by mutableStateOf(p.getString("checksDate", "") ?: "")
    var checks by mutableStateOf((p.getString("checks", "") ?: "").split(",").filter { it.isNotEmpty() }.toSet())
    var careful by mutableStateOf(p.getBoolean("careful", false))
    var habitXpDate by mutableStateOf(p.getString("habitXpDate", "") ?: "")
    var habitXp by mutableStateOf((p.getString("habitXp", "") ?: "").split(",").filter { it.isNotEmpty() }.toSet())
    var easier by mutableStateOf((p.getString("easier", "") ?: "").split(",").filter { it.isNotEmpty() }.toSet())

    fun save() {
        p.edit()
            .putBoolean("onboarded", onboarded).putLong("startDay", startDay)
            .putInt("xp", xp).putInt("energy", energy).putString("mode", mode)
            .putBoolean("voice", voice).putInt("tempo", tempo)
            .putBoolean("reminders", reminders).putString("remind1", remind1).putString("remind2", remind2)
            .putString("logs", logs.joinToString(";") { "${it.date}|${it.type}|${it.mins}|${it.xp}" })
            .putString("tests", tests.joinToString(";") { "${it.date}|${it.push}|${it.squat}|${it.plank}|${it.wall}" })
            .putString("checksDate", checksDate).putString("checks", checks.joinToString(","))
            .putBoolean("careful", careful).putString("habitXpDate", habitXpDate).putString("habitXp", habitXp.joinToString(","))
            .putString("easier", easier.joinToString(","))
            .apply()
    }
    private fun parseLogs(s: String): List<LogEntry> =
        s.split(";").filter { it.isNotEmpty() }.mapNotNull {
            val a = it.split("|"); if (a.size == 4) LogEntry(a[0], a[1], a[2].toIntOrNull() ?: 0, a[3].toIntOrNull() ?: 0) else null
        }
    private fun parseTests(s: String): List<TestEntry> =
        s.split(";").filter { it.isNotEmpty() }.mapNotNull {
            val a = it.split("|"); if (a.size == 5) TestEntry(a[0], a[1].toIntOrNull() ?: 0, a[2].toIntOrNull() ?: 0, a[3].toIntOrNull() ?: 0, a[4].toIntOrNull() ?: 0) else null
        }
}

fun today(): String = LocalDate.now().toString()
fun dayNum(s: Store): Int = maxOf(1, (LocalDate.now().toEpochDay() - s.startDay + 1).toInt())
fun weekNum(s: Store): Int = minOf(12, (dayNum(s) - 1) / 7 + 1)
fun phase(s: Store): String = when { weekNum(s) <= 2 -> "Wake the body"; weekNum(s) <= 6 -> "Posture + base strength"; else -> "Get strong" }
fun doneToday(s: Store): Boolean = s.logs.any { it.date == today() }
fun rotation(s: Store): String = listOf("A", "B", "C")[s.logs.count { it.type.startsWith("strong") || it.type.startsWith("floor") } % 3]
fun streak(s: Store): Int {
    var n = 0; var d = LocalDate.now()
    if (!doneToday(s)) d = d.minusDays(1)
    while (s.logs.any { it.date == d.toString() }) { n++; d = d.minusDays(1) }
    return n
}
fun scaled(s: Store, ex: Exercise): Int {
    var a = ex.base; val w = weekNum(s)
    if (ex.unit == "reps") a += minOf(8, ((w - 1) * 1.2).toInt())
    if (ex.unit == "sec") a += minOf(25, (w - 1) * 3)
    if (ex.id in s.easier) a = maxOf(3, (a * 0.7).toInt())
    return a
}

class Voice(private val ctx: Context, private val store: Store) {
    private var player: MediaPlayer? = null
    fun say(name: String) {
        if (!store.voice) return
        try { player?.stop() } catch (e: Exception) { }
        try { player?.release() } catch (e: Exception) { }
        player = null
        try {
            val id = ctx.resources.getIdentifier(name, "raw", ctx.packageName)
            if (id == 0) return
            val mp = MediaPlayer.create(ctx, id) ?: return
            player = mp
            mp.setOnCompletionListener { it.release(); if (player === it) player = null }
            mp.start()
        } catch (e: Exception) { player = null }
    }
}

fun buzz(ctx: Context, ms: Long) {
    try {
        val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        else @Suppress("DEPRECATION") v.vibrate(ms)
    } catch (e: Exception) { }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(this)
        val voice = Voice(this, store)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = C.Bg, surface = C.Card, primary = C.Mint, onPrimary = C.MintDark, onBackground = C.Text, onSurface = C.Text)) {
                Surface(modifier = Modifier.fillMaxSize(), color = C.Bg) { App(store, voice) }
            }
        }
    }
    fun keepScreenOn(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
fun Figure(exId: String, modifier: Modifier = Modifier, animated: Boolean = true) {
    val ex = EXERCISES[exId] ?: return
    val pair = POSES[exId] ?: return
    val t: Float = if (animated) {
        val transition = rememberInfiniteTransition(label = "fig")
        val v by transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "t"
        )
        v
    } else 0.65f
    Box(modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF0D1210)).border(1.dp, C.Line, RoundedCornerShape(20.dp))) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(320f / 210f)) {
            val sx = size.width / 320f; val sy = size.height / 210f
            fun pt(p: Pair<Float, Float>) = Offset(p.first * sx, p.second * sy)
            fun lp(name: String): Offset? {
                val a = pair.a.points[name] ?: return null
                val b = pair.b.points[name] ?: a
                return pt(a.first + (b.first - a.first) * t to a.second + (b.second - a.second) * t)
            }
            fun line(a: String, b: String, w: Float, col: Color) {
                val pa = lp(a); val pb = lp(b)
                if (pa != null && pb != null) drawLine(col, pa, pb, strokeWidth = w * sx, cap = StrokeCap.Round)
            }
            fun rect(x: Float, y: Float, w: Float, h: Float, col: Color) =
                drawRoundRect(col, Offset(x * sx, y * sy), androidx.compose.ui.geometry.Size(w * sx, h * sy), androidx.compose.ui.geometry.CornerRadius(6f * sx))
            drawLine(C.Line, Offset(14f * sx, 186f * sy), Offset(306f * sx, 186f * sy), strokeWidth = 3f * sx, cap = StrokeCap.Round)
            when (ex.prop) {
                "bed" -> { rect(18f, 172f, 284f, 12f, C.Prop); rect(24f, 158f, 52f, 14f, C.Prop2) }
                "bedchair" -> { rect(18f, 172f, 220f, 12f, C.Prop); rect(24f, 158f, 52f, 14f, C.Prop2); rect(196f, 112f, 58f, 10f, C.Prop2); rect(244f, 112f, 8f, 72f, C.Prop) }
                "chair" -> { rect(112f, 126f, 70f, 10f, C.Prop2); rect(116f, 70f, 9f, 62f, C.Prop); rect(172f, 136f, 8f, 48f, C.Prop) }
                "chairback" -> { rect(66f, 118f, 66f, 10f, C.Prop2); rect(66f, 62f, 9f, 62f, C.Prop); rect(76f, 128f, 8f, 56f, C.Prop) }
                "table" -> { rect(70f, 60f, 200f, 11f, C.Prop2); rect(78f, 71f, 9f, 113f, C.Prop); rect(254f, 71f, 9f, 113f, C.Prop) }
                "wall" -> rect(104f, 6f, 112f, 180f, C.Prop.copy(alpha = 0.45f))
                "pillow" -> rect(118f, 168f, 58f, 14f, C.Prop2)
                "pack" -> lp("wri")?.let { w ->
                    drawRoundRect(C.Amber, Offset(w.x - 6f * sx, w.y), androidx.compose.ui.geometry.Size(34f * sx, 42f * sy), androidx.compose.ui.geometry.CornerRadius(9f * sx))
                }
            }
            line("hip", "kne2", 10f, C.Far); line("kne2", "ank2", 8f, C.Far)
            line("sho", "elb2", 8f, C.Far); line("elb2", "wri2", 7f, C.Far)
            line("hip", "kne", 12f, C.Pants); line("kne", "ank", 9f, C.Skin); line("ank", "toe", 9f, C.Skin)
            val mid = lp("mid"); val neck = lp("neck"); val hip = lp("hip")
            if (mid != null && neck != null && hip != null) {
                drawLine(C.Mint, neck, mid, strokeWidth = 14f * sx, cap = StrokeCap.Round)
                drawLine(C.Mint, mid, hip, strokeWidth = 14f * sx, cap = StrokeCap.Round)
            } else line("neck", "hip", 15f, C.Mint)
            line("sho", "elb", 9f, C.Skin); line("elb", "wri", 8f, C.Skin)
            lp("head")?.let { h ->
                drawCircle(C.Skin, 14f * sx, h)
                drawArc(Color(0xFF2B2118), 180f, 180f, false, Offset(h.x - 14f * sx, h.y - 14f * sy), androidx.compose.ui.geometry.Size(28f * sx, 28f * sy))
            }
            lp(ex.muscleJoint)?.let { j ->
                val g = Offset(j.x + ex.muscleDx * sx, j.y + ex.muscleDy * sy)
                val pulse = 24f + 5f * sin(t * PI).toFloat()
                drawCircle(C.Amber.copy(alpha = 0.20f), pulse * sx, g)
                drawCircle(C.Amber.copy(alpha = 0.35f), 13f * sx, g)
            }
            for (j in listOf("sho", "elb", "hip", "kne")) lp(j)?.let { p ->
                drawCircle(C.Bg, 4f * sx, p)
                drawCircle(C.Skin, 4f * sx, p, style = androidx.compose.ui.graphics.drawscope.Stroke(2f * sx))
            }
        }
        if (animated) {
            Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (t < 0.25f) "Start position" else if (t > 0.75f) "Finish position" else "Moving...", color = C.Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Watch the loop, then copy it", color = C.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun BigButton(text: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().height(62.dp),
        shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = C.Mint, contentColor = C.MintDark)) {
        Text(text, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun GhostButton(text: String, color: Color = C.Muted, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, C.Line)) {
        Text(text, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MuscleChips(ex: Exercise) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 10.dp)) {
        Box(Modifier.clip(RoundedCornerShape(50)).background(C.AmberBg).border(1.dp, Color(0xFF6B4D12), RoundedCornerShape(50)).padding(horizontal = 11.dp, vertical = 7.dp)) {
            Text("Target · ${ex.primary}", color = Color(0xFFFFD98A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.clip(RoundedCornerShape(50)).background(C.Card2).border(1.dp, C.Line, RoundedCornerShape(50)).padding(horizontal = 11.dp, vertical = 7.dp)) {
            Text("Also · ${ex.secondary}", color = C.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun Details(ex: Exercise) {
    var open by remember(ex.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Why, benefit and form details", color = C.Mint, fontWeight = FontWeight.ExtraBold)
            Text(if (open) "−" else "+", color = C.Muted, fontWeight = FontWeight.ExtraBold)
        }
        if (open) {
            val rows = listOf(
                "Why you do this" to ex.why,
                "Benefit" to ex.benefit,
                "Feel it here" to "${ex.feel}. Sharp joint pain means stop and use the easier version.",
                "Common mistake" to ex.mistake,
                "Easier" to ex.easy,
                "Harder, later" to ex.hard
            )
            rows.forEach { (h, b) ->
                Text(h, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(top = 12.dp))
                Text(b, color = C.Muted, modifier = Modifier.padding(top = 4.dp, bottom = 4.dp), lineHeight = 22.sp)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun Steps(ex: Exercise) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 12.dp)) {
        ex.steps.forEachIndexed { i, step ->
            Row {
                Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFF123B2F)), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", color = C.Mint, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.width(11.dp))
                Text(step, color = Color(0xFFDBE4D6), lineHeight = 22.sp)
            }
        }
    }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF211A0E)).border(1.dp, Color(0xFF4A3A16), RoundedCornerShape(16.dp)).padding(14.dp)) {
        Text("Form cue: ${ex.cue}", color = Color(0xFFF2D492), lineHeight = 22.sp)
    }
}

enum class Tab(val label: String, val icon: String) {
    Today("Today", "⌂"), Train("Train", "◆"), Fix("Posture", "↟"), Kegel("Kegel", "◎"), You("You", "●")
}

@Composable
fun App(store: Store, voice: Voice) {
    var tab by remember { mutableStateOf(Tab.Today) }
    var tutorial by remember { mutableStateOf<String?>(null) }
    var plan by remember { mutableStateOf<String?>(null) }
    var kegel by remember { mutableStateOf(false) }

    if (!store.onboarded) {
        Onboarding(store) { store.onboarded = true; store.startDay = LocalDate.now().toEpochDay(); store.mode = "bed"; store.energy = 2; store.save(); plan = "bed" }
        return
    }
    if (plan != null) { val safePlan = if (store.careful && plan != "bed" && plan != "posture") "bed" else plan!!; Player(store, voice, safePlan) { plan = null }; return }
    if (kegel) { KegelPlayer(store, voice) { kegel = false }; return }
    if (tutorial != null) { Tutorial(store, tutorial!!) { tutorial = null }; return }

    Scaffold(
        containerColor = C.Bg,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF080A08)) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t, onClick = { tab = t },
                        icon = { Text(t.icon, fontSize = 19.sp) },
                        label = { Text(t.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = C.Mint, selectedTextColor = C.Mint,
                            unselectedIconColor = C.Muted, unselectedTextColor = C.Muted,
                            indicatorColor = Color(0xFF12241D)
                        )
                    )
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Utho.", fontSize = 30.sp, fontWeight = FontWeight.Black)
                Box(Modifier.clip(RoundedCornerShape(50)).background(C.Card2).border(1.dp, C.Line, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text("Day ${dayNum(store)} · ${store.xp} XP", color = C.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            when (tab) {
                Tab.Today -> TodayScreen(store, { plan = it }, { tab = Tab.Kegel })
                Tab.Train -> TrainScreen(store, { plan = it }, { tutorial = it })
                Tab.Fix -> FixScreen(store, { plan = it }, { tutorial = it })
                Tab.Kegel -> KegelScreen { kegel = true }
                Tab.You -> YouScreen(store, voice)
            }
        }
    }
}

@Composable
fun Onboarding(store: Store, onStart: () -> Unit) {
    var pain by remember { mutableStateOf<Boolean?>(null) }
    Column(Modifier.fillMaxSize().padding(20.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.Center) {
        Text("Utho.", fontSize = 30.sp, fontWeight = FontWeight.Black)
        Text("From bed\nto strong.", fontSize = 44.sp, fontWeight = FontWeight.Black, lineHeight = 46.sp, modifier = Modifier.padding(vertical = 14.dp))
        Text("Made for a lazy person, honestly. No gym, no equipment, no money, no guilt. You start lying down, for two minutes.", color = C.Muted, lineHeight = 24.sp)
        Spacer(Modifier.height(18.dp))
        Column(Modifier.clip(RoundedCornerShape(22.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(22.dp)).padding(18.dp)) {
            Text("Before we start", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text("Do you have an injury, ongoing pain, or a condition a doctor told you to be careful with?", color = C.Muted, modifier = Modifier.padding(vertical = 10.dp), lineHeight = 23.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { pain = false }, modifier = Modifier.weight(1f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (pain == false) C.Mint else C.Line)) { Text("No, I am fine", color = C.Text) }
                OutlinedButton(onClick = { pain = true }, modifier = Modifier.weight(1f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (pain == true) C.Amber else C.Line)) { Text("Yes / not sure", color = C.Text) }
            }
            Text(
                when (pain) {
                    true -> "Okay. Stay with Bed Start and Posture only until a doctor or physio clears harder training."
                    false -> "Good. Still start tiny. Tendons and joints adapt slower than motivation."
                    null -> "Either way, week 1 is gentle. Sharp pain always means stop."
                }, color = C.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        if (pain == null) Text("Answer the question above first.", color = C.Amber, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
        BigButton(if (pain == null) "Answer above to start" else "Start Day 1 in bed →") { if (pain != null) { store.careful = pain == true; onStart() } }
        Text("Free forever · offline · your data stays on your phone", color = C.Muted, fontSize = 13.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
    }
}

@Composable
fun ModeCard(mins: Int, title: String, desc: String, selected: Boolean, recommended: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
        .background(if (selected) Color(0xFF12241D) else C.Card)
        .border(1.dp, if (selected) C.Mint else C.Line, RoundedCornerShape(22.dp))
        .clickable { onClick() }.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(74.dp)) {
            Text("$mins", fontSize = 30.sp, fontWeight = FontWeight.Black)
            Text("MIN", color = C.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                if (recommended) {
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF123B2F)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Text("FOR YOU TODAY", color = C.Mint, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Text(desc, color = C.Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 3.dp), lineHeight = 20.sp)
        }
    }
}

@Composable
fun TodayScreen(store: Store, startPlan: (String) -> Unit, goKegel: () -> Unit) {
    val rec = if (store.energy <= 2) "bed" else if (store.energy == 3) "floor" else "strong"
    val rot = rotation(store)
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(C.Hero).padding(22.dp)) {
                Text("WEEK ${weekNum(store)} OF 12 · ${phase(store).uppercase()}", color = Color(0xFF33544A), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text(if (doneToday(store)) "Done today.\nProud of you." else "Nasu, just\nstart tiny.",
                    color = C.HeroText, fontSize = 42.sp, fontWeight = FontWeight.Black, lineHeight = 44.sp, modifier = Modifier.padding(vertical = 10.dp))
                Text(if (doneToday(store)) "You showed up. That is the whole secret. Extra is bonus, rest is allowed."
                    else "You are lazy. Fine. This app is built for that. Two minutes in bed beats a perfect plan you never start.",
                    color = Color(0xFF33544A), lineHeight = 23.sp)
            }
        }
        item { WeekDots(store) }
        item {
            Text("How is your energy right now?", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                (1..5).forEach { i ->
                    val on = store.energy == i
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .background(if (on) C.Text else C.Card)
                        .border(1.dp, if (on) C.Text else C.Line, RoundedCornerShape(16.dp))
                        .clickable { store.energy = i; store.mode = if (i <= 2) "bed" else if (i == 3) "floor" else "strong"; store.save() }
                        .padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$i", color = if (on) Color(0xFF111111) else C.Muted, fontWeight = FontWeight.ExtraBold)
                        Text(listOf("dead", "low", "okay", "good", "beast")[i - 1], color = if (on) Color(0xFF111111) else C.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text("Recommended for energy ${store.energy}: ${if (rec == "bed") "Bed Start" else if (rec == "floor") "Floor $rot" else "Strong $rot"}. You can still pick any.",
                color = C.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
        }
        item { ModeCard(2, "Bed Start", "Still lying down. Wake up hips, neck, core, breath.", store.mode == "bed", rec == "bed") { store.mode = "bed"; store.save() } }
        item { ModeCard(8, "Floor $rot", PLANS["floor$rot"]!!.desc, store.mode == "floor", rec == "floor") { store.mode = "floor"; store.save() } }
        item { ModeCard(22, "Strong $rot", PLANS["strong$rot"]!!.desc, store.mode == "strong", rec == "strong") { store.mode = "strong"; store.save() } }
        item {
            if (store.careful && store.mode != "bed") Text("You told Utho to be careful. Stay with Bed Start and Posture until a doctor or physio clears harder training.", color = C.Amber, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
            BigButton("Start ${if (store.mode == "bed") "in bed" else store.mode} →") {
                startPlan(if (store.mode == "bed" || store.careful) "bed" else store.mode + rot)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("${streak(store)}", "day streak", Modifier.weight(1f))
                StatCard("${store.logs.filter { it.date == today() }.sumOf { it.mins }} min", "moved today", Modifier.weight(1f))
            }
        }
        item {
            Column(Modifier.clip(RoundedCornerShape(22.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(22.dp)).padding(18.dp)) {
                Text("The lazy rules", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                listOf(
                    "1. Two minutes counts. Full stop.",
                    "2. Never miss twice. Missed yesterday? Today is a 2-minute rescue.",
                    "3. Stop 2 reps before failure. Finish thinking you could do a bit more.",
                    "4. Pain is information, not weakness. Tap It hurts and the session stops."
                ).forEach { Text(it, color = C.Muted, modifier = Modifier.padding(top = 8.dp), lineHeight = 22.sp) }
            }
        }
        item { GhostButton("Add 6-min Posture Reset") { startPlan("posture") } }
        item { GhostButton("Kegel · private, 3 minutes", onClick = goKegel) }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(20.dp)).padding(16.dp)) {
        Text(value, fontSize = 30.sp, fontWeight = FontWeight.Black)
        Text(label, color = C.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun WeekDots(store: Store) {
    val now = LocalDate.now()
    val sunday = now.minusDays(now.dayOfWeek.value % 7L)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        (0..6).forEach { i ->
            val d = sunday.plusDays(i.toLong())
            val done = store.logs.any { it.date == d.toString() }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(listOf("S", "M", "T", "W", "T", "F", "S")[i], color = C.Muted, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                Box(Modifier.padding(top = 5.dp).size(38.dp).clip(CircleShape)
                    .background(if (done) C.Mint else C.Card)
                    .border(if (d == now) 2.dp else 1.dp, if (d == now) C.Amber else C.Line, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Text(if (done) "✓" else "${d.dayOfMonth}", color = if (done) C.MintDark else C.Muted, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PlanItems(store: Store, planId: String, tutorial: (String) -> Unit) {
    val plan = PLANS[planId] ?: return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        plan.items.forEach { (exId, sets) ->
            val ex = EXERCISES[exId]!!
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Card)
                .border(1.dp, C.Line, RoundedCornerShape(18.dp)).clickable { tutorial(exId) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Figure(exId, Modifier.width(84.dp), animated = false)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(ex.name, fontWeight = FontWeight.ExtraBold)
                    Text("${ex.target} · tap for tutorial", color = C.Muted, fontSize = 13.sp)
                }
                Text("$sets × ${scaled(store, ex)} ${ex.unit}", color = C.Mint, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun TrainScreen(store: Store, startPlan: (String) -> Unit, tutorial: (String) -> Unit) {
    val rot = rotation(store)
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Train at home.\nNo equipment.", fontSize = 40.sp, fontWeight = FontWeight.Black, lineHeight = 42.sp)
            Text("Three rotating sessions. A, B, C, repeat. Train hard every other day. On off days, Bed Start, posture, walk, or full rest.",
                color = C.Muted, modifier = Modifier.padding(top = 10.dp), lineHeight = 23.sp)
        }
        item {
            Column(Modifier.clip(RoundedCornerShape(22.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(22.dp)).padding(18.dp)) {
                Text("NEXT SESSION", color = C.Mint, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text(PLANS["strong$rot"]!!.title, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(vertical = 6.dp))
                Text(PLANS["strong$rot"]!!.desc, color = C.Muted)
                Spacer(Modifier.height(12.dp))
                PlanItems(store, "strong$rot", tutorial)
                Spacer(Modifier.height(14.dp))
                BigButton("Start Strong $rot") { startPlan("strong$rot") }
                Spacer(Modifier.height(8.dp))
                GhostButton("Short version · 8 minutes") { startPlan("floor$rot") }
            }
        }
        item {
            Text("Exercise library", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text("Tap any exercise. Animated illustration, step by step form, common mistake, easier and harder versions.",
                color = C.Muted, modifier = Modifier.padding(top = 6.dp), lineHeight = 22.sp)
        }
        item {
            val ids = EXERCISES.keys.toList()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ids.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { id ->
                            val ex = EXERCISES[id]!!
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(C.Card)
                                .border(1.dp, C.Line, RoundedCornerShape(20.dp)).clickable { tutorial(id) }.padding(10.dp)) {
                                Figure(id, animated = false)
                                Text(ex.name, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, modifier = Modifier.padding(top = 9.dp))
                                Text(ex.target, color = C.Muted, fontSize = 12.sp)
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            Text("12-week roadmap", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            listOf(
                "Weeks 1–2 · Wake the body" to "Bed starts daily. Floor sessions 2–3 times a week. Learn form.",
                "Weeks 3–6 · Posture + base" to "Strong A/B/C when energy allows. Reps rise a little each week. Posture reset daily.",
                "Weeks 7–12 · Get strong" to "Harder variations unlock. Add books to the backpack."
            ).forEach { (h, b) ->
                Column(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(18.dp)).background(C.Card)
                    .border(1.dp, C.Line, RoundedCornerShape(18.dp)).padding(15.dp)) {
                    Text(h, fontWeight = FontWeight.ExtraBold)
                    Text(b, color = C.Muted, modifier = Modifier.padding(top = 4.dp), lineHeight = 22.sp)
                }
            }
        }
        item { GhostButton("Sore today? Lazy Mobility · 7 min") { startPlan("mobility") } }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun FixScreen(store: Store, startPlan: (String) -> Unit, tutorial: (String) -> Unit) {
    val habits = listOf(
        "stand" to "Stand tall 30 seconds after waking",
        "walk" to "Walk 5 minutes after one meal",
        "phone" to "Phone at eye level, not in your lap",
        "sun" to "Daylight outside for 5 minutes",
        "protein" to "Protein at every meal"
    )
    LaunchedEffect(today()) { if (store.checksDate != today()) { store.checksDate = today(); store.checks = emptySet(); store.save() } }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Fix the\nphone hunch.", fontSize = 40.sp, fontWeight = FontWeight.Black, lineHeight = 42.sp)
            Text("Lying and scrolling all day shortens hip flexors and chest, and switches off glutes and upper back. This works against exactly that, gently and over time.",
                color = C.Muted, modifier = Modifier.padding(top = 10.dp), lineHeight = 23.sp)
        }
        item {
            Column(Modifier.clip(RoundedCornerShape(22.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(22.dp)).padding(18.dp)) {
                Text("DAILY · 6 MINUTES", color = C.Mint, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text("Posture Reset", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(vertical = 6.dp))
                PlanItems(store, "posture", tutorial)
                Spacer(Modifier.height(14.dp))
                BigButton("Start Posture Reset") { startPlan("posture") }
            }
        }
        item { Text("Today's posture habits", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold) }
        items(habits) { (id, label) ->
            val done = id in store.checks
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Card)
                .border(1.dp, C.Line, RoundedCornerShape(18.dp))
                .clickable {
                    if (!done) {
                        store.checks = store.checks + id
                        if (store.habitXpDate != today()) { store.habitXpDate = today(); store.habitXp = emptySet() }
                        if (id !in store.habitXp) { store.habitXp = store.habitXp + id; store.xp += 5 }
                    } else store.checks = store.checks - id
                    store.save()
                }.padding(15.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(label, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Box(Modifier.size(28.dp).clip(CircleShape).background(if (done) C.Mint else Color.Transparent)
                    .border(2.dp, if (done) C.Mint else C.Line, CircleShape), contentAlignment = Alignment.Center) {
                    if (done) Text("✓", color = C.MintDark, fontWeight = FontWeight.Black)
                }
            }
        }
        item {
            Column(Modifier.clip(RoundedCornerShape(22.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(22.dp)).padding(18.dp)) {
                Text("Weekly wall test", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text("Stand with heels, butt, and upper back on a wall. Can the back of your head touch without lifting your chin? Photo from the side once a week, same spot.",
                    color = C.Muted, modifier = Modifier.padding(top = 8.dp), lineHeight = 23.sp)
            }
        }
        if (store.careful) item {
            Column(Modifier.clip(RoundedCornerShape(22.dp)).background(C.Card).border(1.dp, C.Amber, RoundedCornerShape(22.dp)).padding(18.dp)) {
                Text("Careful mode is on", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text("Utho keeps you on Bed Start and Posture. Turn this off only when pain is gone or a doctor or physio cleared harder training.", color = C.Muted, modifier = Modifier.padding(vertical = 10.dp), lineHeight = 22.sp)
                GhostButton("I am cleared · turn off careful mode") { store.careful = false; store.save() }
            }
        }
        item {
            Box(Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFF1D100E)).border(1.dp, Color(0xFF4A211C), RoundedCornerShape(18.dp)).padding(15.dp)) {
                Text("Neck or back pain that spreads into an arm or leg, numbness, or pain that keeps getting worse needs a doctor or physio, not an app.",
                    color = Color(0xFFFFB4AA), lineHeight = 22.sp)
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun KegelScreen(start: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Kegel.\nPrivate. Powerful.", fontSize = 40.sp, fontWeight = FontWeight.Black, lineHeight = 42.sp)
            Text("Pelvic floor training for control, core support, and sexual health. Nobody can see you do it. In bed is perfect.",
                color = C.Muted, modifier = Modifier.padding(top = 10.dp), lineHeight = 23.sp)
        }
        item {
            Column(Modifier.clip(RoundedCornerShape(22.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(22.dp)).padding(18.dp)) {
                Text("Find the muscle first", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text("Imagine stopping urine mid-flow, or lifting your testicles up inside. That squeeze-and-lift is a kegel. Breathe normally. Butt, thighs, and abs stay soft.",
                    color = C.Muted, modifier = Modifier.padding(top = 8.dp), lineHeight = 23.sp)
                Text("Do not practise by actually stopping urine often. Once to find the muscle is enough.",
                    color = C.Muted, modifier = Modifier.padding(top = 8.dp), lineHeight = 23.sp)
            }
        }
        item {
            Column(Modifier.clip(RoundedCornerShape(22.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(22.dp)).padding(18.dp)) {
                Text("DAILY · ABOUT 3 MINUTES", color = C.Mint, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text("Slow holds + quick flicks", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(vertical = 6.dp))
                Text("8 slow holds, then 10 quick flicks, then 5 deep breaths to fully relax. Voice guides every squeeze and relax.", color = C.Muted, lineHeight = 23.sp)
                Spacer(Modifier.height(14.dp))
                BigButton("Start guided Kegel", start)
            }
        }
        item {
            Box(Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFF1D100E)).border(1.dp, Color(0xFF4A211C), RoundedCornerShape(18.dp)).padding(15.dp)) {
                Text("Stop if it hurts. Pain, trouble urinating, or pelvic pain needs a doctor. More is not better here.",
                    color = Color(0xFFFFB4AA), lineHeight = 22.sp)
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun Tutorial(store: Store, exId: String, back: () -> Unit) {
    BackHandler { back() }
    val ex = EXERCISES[exId] ?: return
    LazyColumn(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = back, border = androidx.compose.foundation.BorderStroke(1.dp, C.Line)) { Text("← Back", color = C.Text) }
                Text(ex.target, color = C.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Text(ex.name, fontSize = 36.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 14.dp))
            Text("Target: ${scaled(store, ex)} ${ex.unit} per set at your current week.", color = C.Muted, modifier = Modifier.padding(bottom = 10.dp))
            Figure(exId)
            MuscleChips(ex)
            Text("How to do it", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 10.dp))
            Steps(ex)
            Spacer(Modifier.height(12.dp))
            Details(ex)
            Spacer(Modifier.height(16.dp))
            BigButton("Got it", back)
            Spacer(Modifier.height(20.dp))
        }
    }
}

sealed class Step {
    data class Ex(val exId: String, val set: Int, val sets: Int) : Step()
    data class Rest(val sec: Int) : Step()
}

fun buildQueue(planId: String): List<Step> {
    val plan = PLANS[planId] ?: return emptyList()
    val base = mutableListOf<Step>()
    plan.items.forEach { (exId, sets) -> for (s in 1..sets) base.add(Step.Ex(exId, s, sets)) }
    if (!planId.startsWith("strong") && !planId.startsWith("floor")) return base
    val rest = if (planId.startsWith("strong")) 60 else 30
    val out = mutableListOf<Step>()
    base.forEachIndexed { i, step ->
        out.add(step)
        val next = base.getOrNull(i + 1)
        if (next is Step.Ex && step is Step.Ex && next.exId != step.exId) out.add(Step.Rest(rest))
        else if (next is Step.Ex && step is Step.Ex) out.add(Step.Rest(20))
    }
    return out
}

@Composable
fun Player(store: Store, voice: Voice, planId: String, close: () -> Unit) {
    val ctx = LocalContext.current
    val plan = PLANS[planId] ?: return
    val queue = remember(planId) { buildQueue(planId) }
    var index by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("idle") } // idle counting working paused done rest finished
    var count by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(0) }
    var autoStart by remember { mutableStateOf(false) }
    var skipped by remember { mutableIntStateOf(0) }
    var pausedFrom by remember { mutableStateOf("working") }
    var completed by remember { mutableIntStateOf(0) }
    BackHandler { close() }
    val startedAt = remember { System.currentTimeMillis() }

    DisposableEffect(Unit) {
        (ctx as? MainActivity)?.keepScreenOn(true)
        onDispose { (ctx as? MainActivity)?.keepScreenOn(false) }
    }

    fun finishWorkout() {
        val totalSets = queue.count { it is Step.Ex }
        if (completed * 2 < totalSets) { phase = "finished"; return }
        val mins = maxOf(1, ((System.currentTimeMillis() - startedAt) / 60000).toInt())
        val earned = maxOf(10, plan.xp - skipped * 5)
        store.logs = store.logs + LogEntry(today(), planId, minOf(mins, plan.mins + 10), earned)
        store.xp += earned; store.save()
        voice.say("workout_done"); buzz(ctx, 300)
        phase = "finished"
    }
    fun advance(auto: Boolean) {
        if (index >= queue.size - 1) finishWorkout()
        else { index++; count = 0; phase = "idle"; autoStart = auto }
    }

    val step = queue.getOrNull(index)
    LaunchedEffect(index) {
        val st = queue.getOrNull(index)
        if (st is Step.Rest) {
            left = st.sec; phase = "rest"; voice.say("stop_rest")
            while (left > 0) {
                delay(1000); left--
                if (left == 10) voice.say("ten_seconds")
                if (left == 3) voice.say("three"); if (left == 2) voice.say("two"); if (left == 1) voice.say("one")
            }
            voice.say("rest_over"); buzz(ctx, 200); delay(1200); advance(true)
        } else if (autoStart) {
            autoStart = false; delay(700); phase = "counting"
        }
    }
    LaunchedEffect(phase, index) {
        val st = queue.getOrNull(index) as? Step.Ex ?: return@LaunchedEffect
        val ex = EXERCISES[st.exId] ?: return@LaunchedEffect
        val amt = scaled(store, ex)
        if (phase == "counting") {
            voice.say("ready"); count = 3; delay(650)
            for (c in 3 downTo 1) {
                count = c
                voice.say(listOf("one", "two", "three")[c - 1]); buzz(ctx, 40); delay(950)
                if (phase != "counting") return@LaunchedEffect
            }
            voice.say("go"); buzz(ctx, 120)
            count = 0; if (ex.unit != "reps") left = if (ex.unit == "min") amt * 60 else amt
            phase = "working"
        } else if (phase == "working") {
            if (ex.unit == "reps") {
                while (count < amt) {
                    delay(store.tempo * 1000L)
                    if (phase != "working") return@LaunchedEffect
                    count++; voice.say("n${minOf(30, count)}"); buzz(ctx, 25)
                    if (count == (amt + 1) / 2 && amt >= 8) { delay(900); voice.say("halfway") }
                }
            } else {
                val total = left
                while (left > 0) {
                    delay(1000)
                    if (phase != "working") return@LaunchedEffect
                    left--
                    if (left == total / 2 && total >= 20) voice.say("halfway")
                    if (left == 10) voice.say("ten_seconds")
                    if (left == 3) voice.say("three"); if (left == 2) voice.say("two"); if (left == 1) voice.say("one")
                }
            }
            phase = "done"; completed++; buzz(ctx, 250)
            if (queue.getOrNull(index + 1) !is Step.Rest && index < queue.size - 1) voice.say("set_done")
            delay(1500); advance(true)
        }
    }

    if (phase == "hurt") {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center) {
            Text("Stop. Pain wins.", fontSize = 40.sp, fontWeight = FontWeight.Black)
            Text("Session stopped. That exercise is marked easier, and Utho will keep you on gentle work. If pain is sharp, new, or keeps returning, see a doctor or physio before training again.", color = C.Muted, modifier = Modifier.padding(vertical = 14.dp), lineHeight = 24.sp)
            BigButton("End session", close)
        }
        return
    }
    if (phase == "finished") {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("✓", fontSize = 76.sp, color = C.Mint)
            Text("You did it, Nasu.", fontSize = 40.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            Text("${plan.title} complete. ${streak(store)}-day streak.", color = C.Muted, modifier = Modifier.padding(vertical = 12.dp))
            Text("That is how strong is built. Not one heroic day. Many tiny honest days.", color = C.Muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            BigButton("Back to Today", close)
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.weight(1f).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = close, border = androidx.compose.foundation.BorderStroke(1.dp, C.Line)) { Text("← Leave", color = C.Text) }
                Text(plan.title, color = C.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { if (queue.isEmpty()) 0f else index.toFloat() / queue.size },
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp).height(8.dp).clip(RoundedCornerShape(50)),
                color = C.Mint, trackColor = Color(0xFF1C2622)
            )
        }
        if (step is Step.Rest) {
            item {
                Text("Rest.", fontSize = 44.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text("Shake it out. Sip water. Next set needs you fresh, not destroyed.", color = C.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(10.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(170.dp).clip(CircleShape).background(Color(0xFF12241D)).border(2.dp, C.Mint, CircleShape), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${left / 60}:${(left % 60).toString().padStart(2, '0')}", fontSize = 42.sp, fontWeight = FontWeight.Black)
                            Text("rest", color = C.Muted, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                BigButton("Ready · next →") { advance(true) }
            }
        } else if (step is Step.Ex) {
            val ex = EXERCISES[step.exId]!!
            val amt = scaled(store, ex)
            item {
                Text("Exercise ${queue.take(index + 1).count { it is Step.Ex }} of ${queue.count { it is Step.Ex }} · Set ${step.set} of ${step.sets} · ${ex.target}", color = C.Muted, fontSize = 13.sp)
                Text(ex.name, fontSize = 38.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(vertical = 6.dp))
                Figure(step.exId)
                MuscleChips(ex)
                if (phase == "counting") {
                    Text("Get ready · $count", fontSize = 44.sp, fontWeight = FontWeight.Black, color = C.Amber)
                    Text("Starting in a moment. Get into position.", color = C.Muted, fontSize = 13.sp)
                } else if (ex.unit == "reps") {
                    Text("$count / $amt reps", fontSize = 56.sp, fontWeight = FontWeight.Black)
                    Text("Voice counts each rep. Follow the count, slow and clean.", color = C.Muted, fontSize = 13.sp)
                } else {
                    val show = if (phase == "idle") (if (ex.unit == "min") amt * 60 else amt) else left
                    Text("${show / 60}:${(show % 60).toString().padStart(2, '0')}", fontSize = 56.sp, fontWeight = FontWeight.Black)
                    Text("Voice warns halfway and counts the last seconds.", color = C.Muted, fontSize = 13.sp)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = {
                        store.easier = store.easier + step.exId; store.save()
                    }, modifier = Modifier.weight(1f).height(52.dp), border = androidx.compose.foundation.BorderStroke(1.dp, C.Line)) {
                        Text("Too hard", color = C.Text, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = {
                        store.voice = !store.voice; store.save(); if (store.voice) voice.say("ready")
                    }, modifier = Modifier.weight(1f).height(52.dp), border = androidx.compose.foundation.BorderStroke(1.dp, C.Line)) {
                        Text(if (store.voice) "Voice on" else "Voice off", color = C.Text, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = {
                        store.easier = store.easier + step.exId; store.careful = true; store.save(); phase = "hurt"
                    }, modifier = Modifier.weight(1f).height(52.dp), border = androidx.compose.foundation.BorderStroke(1.dp, C.Line)) {
                        Text("It hurts", color = C.Red, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = { skipped++; advance(false) },
                        modifier = Modifier.weight(1f).height(52.dp), border = androidx.compose.foundation.BorderStroke(1.dp, C.Line)) {
                        Text("Skip", color = C.Text, fontWeight = FontWeight.Bold)
                    }
                }
                Steps(ex)
                Spacer(Modifier.height(12.dp))
                Details(ex)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    if (step is Step.Ex) {
        Column(Modifier.fillMaxWidth().background(Color(0xFF080A08)).padding(18.dp)) {
            BigButton(
                when (phase) {
                    "idle" -> "▶ Start set"
                    "counting", "working" -> "❚❚ Pause"
                    "paused" -> "▶ Resume"
                    else -> "✓ Done"
                }
            ) {
                when (phase) {
                    "idle" -> phase = "counting"
                    "counting", "working" -> { pausedFrom = phase; phase = "paused" }
                    "paused" -> phase = pausedFrom
                }
            }
        }
    }
    }
}

@Composable
fun KegelPlayer(store: Store, voice: Voice, close: () -> Unit) {
    val ctx = LocalContext.current
    val hold = if (weekNum(store) <= 2) 5 else if (weekNum(store) <= 6) 8 else 10
    data class KStep(val label: String, val sec: Int, val round: String, val on: Boolean)
    val seq = remember {
        val list = mutableListOf<KStep>()
        for (i in 1..8) { list.add(KStep("Squeeze + lift", hold, "Slow hold $i of 8", true)); list.add(KStep("Fully relax", 5, "Slow hold $i of 8", false)) }
        for (i in 1..10) { list.add(KStep("Quick squeeze", 1, "Flick $i of 10", true)); list.add(KStep("Release", 1, "Flick $i of 10", false)) }
        for (i in 1..5) list.add(KStep("Deep breath, let go", 6, "Relax $i of 5", false))
        list
    }
    var index by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(seq[0].sec) }
    var paused by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var kSkips by remember { mutableIntStateOf(0) }
    val startedAt = remember { System.currentTimeMillis() }
    BackHandler { close() }
    DisposableEffect(Unit) {
        (ctx as? MainActivity)?.keepScreenOn(true)
        onDispose { (ctx as? MainActivity)?.keepScreenOn(false) }
    }

    LaunchedEffect(index) {
        if (finished) return@LaunchedEffect
        val st = seq.getOrNull(index) ?: return@LaunchedEffect
        left = st.sec
        voice.say(if (st.on) "squeeze" else "relax"); buzz(ctx, if (st.on) 90 else 40)
        while (left > 0) {
            delay(250)
            if (!paused) { delay(750); if (!paused) left-- }
        }
        if (index >= seq.size - 1) {
            val mins = maxOf(1, ((System.currentTimeMillis() - startedAt) / 60000).toInt())
            if (kSkips <= seq.size / 4) {
                store.logs = store.logs + LogEntry(today(), "kegel", mins, 25)
                store.xp += 25; store.save()
            }
            voice.say("workout_done"); buzz(ctx, 300)
            finished = true
        } else index++
    }

    if (finished) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("✓", fontSize = 76.sp, color = C.Mint)
            Text("Kegel done.", fontSize = 40.sp, fontWeight = FontWeight.Black)
            Text("+25 XP. Private work, real strength.", color = C.Muted, modifier = Modifier.padding(vertical = 12.dp))
            BigButton("Back to Today", close)
        }
        return
    }
    val st = seq[index]
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = close, border = androidx.compose.foundation.BorderStroke(1.dp, C.Line)) { Text("← Leave", color = C.Text) }
            Text("Kegel · private", color = C.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(progress = { index.toFloat() / seq.size },
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp).height(8.dp).clip(RoundedCornerShape(50)),
            color = C.Mint, trackColor = Color(0xFF1C2622))
        Text(st.round, color = C.Muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(if (st.on) 190.dp else 170.dp).clip(CircleShape)
                .background(if (st.on) Color(0xFF123B2F) else Color(0xFF12241D)).border(2.dp, C.Mint, CircleShape),
                contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$left", fontSize = 42.sp, fontWeight = FontWeight.Black)
                    Text(st.label, color = C.Muted, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(if (st.on) "Squeeze and lift inside. Butt and thighs stay soft. Keep breathing."
            else "Let everything drop and soften. This part matters.",
            color = C.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(20.dp), lineHeight = 23.sp)
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { paused = !paused }, modifier = Modifier.weight(1f).height(52.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, C.Line)) { Text(if (paused) "▶ Resume" else "❚❚ Pause", color = C.Text, fontWeight = FontWeight.Bold) }
            OutlinedButton(onClick = { if (index < seq.size - 1) { kSkips++; index++ } }, modifier = Modifier.weight(1f).height(52.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, C.Line)) { Text("Skip", color = C.Text, fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.height(10.dp))
        BigButton("Next →") { if (index < seq.size - 1) { kSkips++; index++ } }
    }
}

@Composable
fun YouScreen(store: Store, voice: Voice) {
    val ctx = LocalContext.current
    val total = store.logs.sumOf { it.mins }
    val title = when {
        store.xp < 150 -> "Bed Potato, waking up"; store.xp < 450 -> "Moving Human"
        store.xp < 1000 -> "Consistent Nasu"; store.xp < 2000 -> "Getting Strong"; else -> "Strong Nasu"
    }
    var push by remember { mutableStateOf("") }
    var squat by remember { mutableStateOf("") }
    var plank by remember { mutableStateOf("") }
    var wall by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(title, fontSize = 38.sp, fontWeight = FontWeight.Black, lineHeight = 40.sp)
            Text("Day ${dayNum(store)} · Week ${weekNum(store)} · ${phase(store)}. Progress is showing up, then getting stronger.",
                color = C.Muted, modifier = Modifier.padding(top = 8.dp), lineHeight = 23.sp)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("${store.xp}", "XP", Modifier.weight(1f))
                StatCard("$total", "total minutes", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("${streak(store)}", "day streak", Modifier.weight(1f))
                StatCard("${store.logs.size}", "sessions done", Modifier.weight(1f))
            }
        }
        item {
            Column(Modifier.clip(RoundedCornerShape(22.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(22.dp)).padding(18.dp)) {
                Text("Last 14 days", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Row(Modifier.fillMaxWidth().height(110.dp).padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                    (13 downTo 0).forEach { back ->
                        val d = LocalDate.now().minusDays(back.toLong())
                        val m = store.logs.filter { it.date == d.toString() }.sumOf { it.mins }
                        Box(Modifier.weight(1f).height(maxOf(5, minOf(100, m * 4)).dp)
                            .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                            .background(if (m >= 8) C.Mint else Color(0xFF1E3A30)))
                    }
                }
                Text("Tall bar = 8+ minutes. A tiny bar still beats zero.", color = C.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            }
        }
        item {
            Column(Modifier.clip(RoundedCornerShape(22.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(22.dp)).padding(18.dp)) {
                Text("Monthly strength test", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                val last = store.tests.lastOrNull()
                Text(if (last != null) "Last test ${last.date}: ${last.push} push-ups · ${last.squat} squats · ${last.plank}s plank · ${last.wall}s wall sit"
                    else "Once a month, fresh and warmed up. No test yet, do one after your first week.",
                    color = C.Muted, modifier = Modifier.padding(vertical = 10.dp), lineHeight = 22.sp)
                listOf("Push-ups (clean set)" to push, "Squats in 60 seconds" to squat, "Plank seconds" to plank, "Wall sit seconds" to wall)
                    .forEachIndexed { i, (label, value) ->
                        OutlinedTextField(value = value, onValueChange = { v ->
                            when (i) { 0 -> push = v; 1 -> squat = v; 2 -> plank = v; else -> wall = v }
                        }, label = { Text(label) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                    }
                Spacer(Modifier.height(14.dp))
                BigButton("Save test") {
                    val vals = listOf(push, squat, plank, wall).map { it.toIntOrNull() }
                    if (vals.all { it != null && it >= 0 } && vals.any { (it ?: 0) > 0 }) {
                        val firstThisMonth = store.tests.none { it.date.startsWith(today().substring(0, 7)) }
                        store.tests = store.tests + TestEntry(today(), vals[0]!!, vals[1]!!, vals[2]!!, vals[3]!!)
                        if (firstThisMonth) store.xp += 30
                        store.save()
                    }
                }
            }
        }
        item {
            Column(Modifier.clip(RoundedCornerShape(22.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(22.dp)).padding(18.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Voice counting", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Text("Ready, 3, 2, 1, go. Counts reps, says stop, rest, start again.", color = C.Muted, fontSize = 13.sp)
                    }
                    Switch(checked = store.voice, onCheckedChange = { store.voice = it; store.save(); if (it) voice.say("ready") })
                }
                Text("Seconds per rep (voice count tempo)", color = C.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4, 5).forEach { t ->
                        val on = store.tempo == t
                        Box(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (on) C.Mint else C.Card2)
                            .border(1.dp, if (on) C.Mint else C.Line, RoundedCornerShape(14.dp))
                            .clickable { store.tempo = t; store.save() }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text("${t}s", color = if (on) C.MintDark else C.Muted, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.clip(RoundedCornerShape(22.dp)).background(C.Card).border(1.dp, C.Line, RoundedCornerShape(22.dp)).padding(18.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Daily nudges", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Text("Gentle reminders at ${store.remind1} and ${store.remind2}.", color = C.Muted, fontSize = 13.sp)
                    }
                    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
                    Switch(checked = store.reminders, onCheckedChange = {
                        store.reminders = it; store.save(); Reminders.schedule(ctx, it, store.remind1, store.remind2)
                        if (it && android.os.Build.VERSION.SDK_INT >= 33) notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    })
                }
            }
        }
        item {
            Box(Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFF1D100E)).border(1.dp, Color(0xFF4A211C), RoundedCornerShape(18.dp)).padding(15.dp)) {
                Text("This app is general fitness guidance, not medical care. Stop and get urgent help for chest pain, faintness, or sudden sharp pain.",
                    color = Color(0xFFFFB4AA), lineHeight = 22.sp)
            }
            Text("Utho. · Bed to Strong · native Kotlin · made for Nasu", color = C.Muted, fontSize = 13.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(18.dp))
        }
    }
}
