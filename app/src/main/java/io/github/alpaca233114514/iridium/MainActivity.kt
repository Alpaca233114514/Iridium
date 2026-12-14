package io.github.alpaca233114514.iridium

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.time.*
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    internal var clock by mutableStateOf(Clock.systemUTC())
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { Iridium(clock) }
    }
}

val Ink = Color(0xFF07090C)
val Steel = Color(0xFF11161C)
val Mist = Color(0xFFA0ADB9)
val Ice = Color(0xFFB1DCFA)
val Paper = Color(0xFFEDF3F8)
val Line = Color(0xFF283039)
val Mono = FontFamily.Monospace
val Panel = RoundedCornerShape(22.dp)
val Edge = 22.dp
val accent: Color @Composable get() = MaterialTheme.colorScheme.primary

@Composable
fun Iridium(clock: Clock) {
    val context = LocalContext.current
    val journal = remember { Journal(context) }
    var book by remember { mutableStateOf(journal.read()) }
    val profile = book?.profile
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var now by remember(clock) { mutableStateOf(clock.instant()) }
    var active by remember { mutableStateOf(false) }
    LaunchedEffect(clock, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                active = true
                while (true) {
                    now = clock.instant()
                    delay(1000L - now.nano / 1_000_000)
                }
            } finally { active = false }
        }
    }
    val save: (Book) -> Unit = {
        journal.save(it)
        book = it
        refreshWidgets(context)
    }
    val blue = profile?.blue != false
    val colors = darkColorScheme(
        primary = if (blue) Ice else Paper, onPrimary = Ink,
        background = if (blue) Ink else Color.Black, onBackground = Paper,
        surface = if (blue) Steel else Color(0xFF161616), onSurface = Paper,
        onSurfaceVariant = Mist, outline = Line, surfaceContainerHigh = Steel
    )
    MaterialTheme(colorScheme = colors) {
        Surface(Modifier.fillMaxSize(), color = colors.background) {
            Box(Modifier.safeDrawingPadding().imePadding().fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                val current = book
                if (current == null) {
                    Setup(null, now, { save(Book(it)) }, null, journal, save)
                } else {
                    val life = Life(current.profile, now)
                    var tab by rememberSaveable { mutableIntStateOf(0) }
                    var preview by remember { mutableStateOf(false) }
                    var done by remember(life.birthdayKey, life.birthday) { mutableStateOf(journal.played(life)) }
                    val real = life.shouldCelebrate(done)
                    BackHandler(tab != 0 && !real && !preview) { tab = 0 }
                    val pages = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                    if (real || preview) {
                        val age = if (real || life.birthday) life.age else life.age + 1
                        BackHandler { if (!real) preview = false }
                        key(real, age) {
                            Birthday(age, real, active, current.profile.motion) {
                                if (real) {
                                    journal.finish(life)
                                    done = true
                                    refreshWidgets(context)
                                }
                                preview = false
                            }
                        }
                    } else {
                        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
                            if (tab != 0) Masthead(life.local)
                            Box(Modifier.weight(1f)) {
                                pages.SaveableStateProvider(tab) {
                                    when (tab) {
                                        0 -> Home(life) { tab = it }
                                        1 -> Remaining(life) { tab = 4 }
                                        2 -> Weeks(life, current, save)
                                        3 -> Moments(life, current, save)
                                        else -> Settings(life, current, journal, save) { preview = true }
                                    }
                                }
                            }
                            if (tab != 0) Navigation(tab) { tab = it }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Masthead(local: ZonedDateTime? = null) {
    Row(Modifier.fillMaxWidth().height(66.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.iridium), null, Modifier.size(54.dp))
        Text("IRIDIUM", fontWeight = FontWeight.SemiBold, letterSpacing = 3.sp, fontSize = 14.sp)
        Spacer(Modifier.weight(1f))
        local?.let {
            Text(it.format(DateTimeFormatter.ofPattern("uuuu.MM.dd")), color = Mist,
                fontSize = 13.sp, fontFamily = Mono, modifier = Modifier.padding(end = 10.dp))
        }
    }
}

@Composable
fun Page(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
        .padding(horizontal = Edge).padding(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp), content = content)
}

@Composable
fun Heading(title: String, caption: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontSize = 29.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp)
        Text(caption, color = Mist, fontSize = 14.sp)
    }
}

@Composable
fun Tubes(glow: Glow, modifier: Modifier = Modifier, decimals: String? = null) {
    Canvas(modifier.semantics { contentDescription = "${glow.number} 周岁" }) {
        drawIntoCanvas { Nixie.draw(it.nativeCanvas, size.width, size.height, glow, decimals) }
    }
}

@Composable
private fun Birthday(age: Int, real: Boolean, active: Boolean, motion: Boolean, onEnd: () -> Unit) {
    val phase = remember { Animatable(if (motion || !real) 0f else 1f) }
    val end by rememberUpdatedState(onEnd)
    LaunchedEffect(active) {
        if (active) {
            if (phase.value < 1f) phase.animateTo(1f, tween(((1 - phase.value) * 3200).toInt(), easing = LinearEasing))
            delay(2300)
            end()
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(if (real) "生 日 快 乐" else "生 日 预 演", color = accent, fontSize = 17.sp, letterSpacing = 4.sp)
        Spacer(Modifier.height(26.dp))
        Tubes(ignition(age, phase.value), Modifier.fillMaxWidth().height(258.dp))
        Spacer(Modifier.height(28.dp))
        Text("又一次公转完成。", fontSize = 23.sp)
        Spacer(Modifier.height(10.dp))
        Text("愿你依然对这个世界充满好奇。", color = Mist)
        if (!real) TextButton(onEnd, Modifier.padding(top = 24.dp)) { Text("结束预演") }
    }
}

private val sections = listOf("生", "余", "历", "刻", "铱")

@Composable
private fun Navigation(selected: Int, onSelect: (Int) -> Unit) {
    HorizontalDivider(color = Line)
    Row(Modifier.fillMaxWidth().height(74.dp)) {
        sections.forEachIndexed { index, label ->
            val chosen = index == selected
            val color = if (chosen) accent else Mist
            Column(Modifier.weight(1f).fillMaxHeight().clickable(role = Role.Tab) { onSelect(index) }
                .semantics { this.selected = chosen }, horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)) {
                Canvas(Modifier.size(22.dp)) {
                    val u = size.width / 24f
                    val stroke = Stroke(1.65f*u, cap = StrokeCap.Round)
                    fun line(x: Int, y: Int, a: Int, b: Int) = drawLine(color,Offset(x*u,y*u),Offset(a*u,b*u),stroke.width, StrokeCap.Round)
                    when (index) {
                        0 -> {
                            drawCircle(color, 9.6f*u, style = stroke)
                            line(12,6,12,12); line(12,12,16,14)
                        }
                        1 -> {
                            drawArc(color, -90f, 270f, false, Offset(2*u,2*u), androidx.compose.ui.geometry.Size(20*u,20*u),style=stroke)
                            line(12,2,12,12); line(12,12,22,12)
                        }
                        2 -> for (i in 0..8) drawCircle(color, 1.95f*u, Offset((5+i%3*7)*u,(5+i/3*7)*u))
                        3 -> {
                            line(5,3,19,3); line(5,3,5,21); line(19,3,19,21)
                            line(5,21,12,16); line(12,16,19,21)
                        }
                        4 -> {
                            for (i in listOf(7,17)) line(3,i,21,i)
                            drawCircle(Ink,3*u,Offset(9*u,7*u)); drawCircle(color,3*u,Offset(9*u,7*u),style=stroke)
                            drawCircle(Ink,3*u,Offset(15*u,17*u)); drawCircle(color,3*u,Offset(15*u,17*u),style=stroke)
                        }
                    }
                }
                Text(label, fontSize = 13.sp, color = color, fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}
