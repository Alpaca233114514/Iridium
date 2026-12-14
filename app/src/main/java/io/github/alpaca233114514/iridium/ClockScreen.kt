package io.github.alpaca233114514.iridium

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import java.time.*
import java.time.temporal.ChronoUnit.DAYS
import java.util.Locale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

import kotlin.math.*

@Composable
fun Home(life: Life, navigate: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var detail by rememberSaveable { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(detail) { detail = false }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val dial = minOf(maxWidth * .90f, maxHeight * .88f, 470.dp)
        val light = accent
        Canvas(Modifier.size(dial)) {
            val r = size.minDimension * .47f
            drawCircle(Brush.radialGradient(listOf(light.copy(.065f), light.copy(.018f), Color.Transparent),
                radius = r), r)
            for (start in listOf(20f,200f)) drawArc(light.copy(.14f), start,140f,false,
                center - Offset(r,r), androidx.compose.ui.geometry.Size(r*2,r*2),style = Stroke(.65.dp.toPx()))
            for (i in 0 until 120) {
                if (i in 24..36 || i in 84..96) continue
                val major = i % 10 == 0
                rotate(i * 3f) {
                    val y = center.y - r
                    drawLine(light.copy(if (major) .40f else .16f), Offset(center.x,y),
                        Offset(center.x,y + r * if (major) .054f else .022f), .8.dp.toPx())
                }
            }
            val a = (200 + life.fractionOfYear * 140) / 180 * PI
            val spot = center + Offset(cos(a).toFloat()*r,sin(a).toFloat()*r)
            drawCircle(Brush.radialGradient(listOf(light.copy(.5f),Color.Transparent), spot,14.dp.toPx()),14.dp.toPx(),spot)
            drawCircle(light,3.dp.toPx(),spot)
        }
        Column(Modifier.fillMaxWidth().clickable(
            interactionSource = null, indication = null, onClickLabel = if (detail) "返回年龄" else "查看精确时长"
        ) { detail = !detail }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("你生活了", color = Mist, fontSize = 17.sp, letterSpacing = 4.sp)
            Spacer(Modifier.height(dial * .06f))
            if (detail) {
                Details(life, dial)
            } else {
                Tubes(Glow(life.age, 1f), Modifier.fillMaxWidth(.956f).heightIn(max = 126.dp).aspectRatio(4.5f)
                    .clearAndSetSemantics { contentDescription = "${life.age}.${life.decimals} 年" }, life.decimals)
                Spacer(Modifier.height(dial * .04f))
                Text("年", color = Mist, fontSize = 18.sp)
            }
        }
        Box(Modifier.align(Alignment.TopEnd).padding(12.dp)) {
            IconButton({ expanded = true }) {
                Canvas(Modifier.size(24.dp).semantics { contentDescription = "菜单" }) {
                    for (i in 1..3) drawCircle(Mist,1.7.dp.toPx(),Offset(size.width * i / 4,center.y))
                }
            }
            DropdownMenu(expanded, { expanded = false }) {
                listOf("精确时长","人生进度","人生周历","纪念日与胶囊","设置与生日预演").forEachIndexed { index, label ->
                    DropdownMenuItem(text = { Text(label) }, onClick = {
                        expanded = false
                        if (index == 0) detail = true else navigate(index)
                    })
                }
            }
        }
    }
}

@Composable
private fun Details(life: Life, dial: Dp) {
    var scale by rememberSaveable { mutableIntStateOf(0) }
    val (title,value) = life.scale(scale)
    val size = with(LocalDensity.current) { (dial * if (scale == 0) .046f else .063f).toSp() }
    Text(value, fontSize = size, fontFamily = Mono)
    TextButton({ scale = (scale+1) % 5 }) { Text("$title  ›") }
}

@Composable
fun Remaining(life: Life, edit: () -> Unit) {
    Page {
        Heading("余下的时间", "以 ${life.profile.years} 岁为标尺")
        Spacer(Modifier.height(8.dp))
        Text(String.format(Locale.US, "%.5f %%",life.fraction*100), fontFamily = Mono, fontSize = 39.sp)
        val light = accent
        Canvas(Modifier.fillMaxWidth().height(28.dp)) {
            for (i in 0..60) {
                val x = size.width * i / 60
                drawLine(Mist.copy(.5f),Offset(x,0f),Offset(x, if(i%10==0) 12.dp.toPx() else 5.dp.toPx()))
            }
            val y = size.height - 4.dp.toPx()
            val point = Offset(size.width*life.fraction.toFloat(),y)
            drawLine(Line,Offset(0f,y),Offset(size.width,y),2.dp.toPx())
            drawLine(Paper,Offset(0f,y),point,2.dp.toPx())
            drawCircle(light,4.dp.toPx(),point)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(life.profile.date.toString(), color = Mist, fontFamily = Mono)
            Text(life.profile.end.atZone(life.profile.zone).toLocalDate().toString(), color = Mist, fontFamily = Mono)
        }
        HorizontalDivider(color = Line)
        listOf("已经度过" to life.exact.toString(), "剩余时间" to life.left.toString(),
            "总计" to "${digits(life.elapsed)} 秒", "下个生日" to "${life.next}  ·  还有 ${DAYS.between(life.today,life.next)} 天").forEach { (k,v) ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(k, fontSize = 13.sp, color = Mist)
                Text(v, fontSize = 17.sp, fontFamily = Mono)
            }
        }
        OutlinedButton(edit) { Text("调整时间标尺") }
    }
}
