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
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.geometry.Size

@Composable
fun Weeks(life: Life, book: Book, save: (Book) -> Unit) {
    val total = book.profile.weeks
    var selected by rememberSaveable { mutableIntStateOf(life.week.coerceIn(0,total-1)) }
    var editor by rememberSaveable { mutableStateOf<Entry?>(null) }
    editor?.let { EditEntry(it,life.today,book,save) { editor=null } }
    if (editor != null) return
    val records = remember(book) { book.entries.groupBy { book.profile.weekOf(it.day) } }
    Page {
        Heading("人生周历", "第 ${life.week + 1} 周  /  共 ${digits(total.toLong())} 周")
        val light = accent
        val rows = (total + 51) / 52
        val pulse = rememberInfiniteTransition(label="week").animateFloat(.45f,1f,
            infiniteRepeatable(tween(1650),RepeatMode.Reverse),label="pulse")
        Canvas(Modifier.fillMaxWidth().aspectRatio(52f/rows)
            .semantics { contentDescription="每格一周，已选第 ${selected+1} 周" }
            .pointerInput(total) {
                detectTapGestures { point ->
                    val step = size.width / 52f
                    selected = ((point.y/step).toInt()*52 + (point.x/step).toInt()).coerceIn(0,total-1)
                }
            }) {
            val step = size.width / 52
            for (i in 0 until total) {
                val p = Offset((i%52+.5f)*step, (i/52+.5f)*step)
                val color = when {
                    i == life.week -> light.copy(alpha = pulse.value)
                    i in records -> light
                    i < life.week -> Color(0xFF8795A2)
                    else -> Line
                }
                drawRect(color, p-Offset(step*.36f,step*.36f), Size(step*.72f,step*.72f))
                if (i in records) drawCircle(Paper,step*.29f,p)
                if (i == selected) drawCircle(Paper, step*1.05f,p,style=androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
            }
        }
        val start = book.profile.week(selected)
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
            TextButton({selected--},enabled=selected>0) { Text("上一周") }
            TextButton({selected=life.week.coerceIn(0,total-1)}) { Text("回到本周") }
            TextButton({selected++},enabled=selected<total-1) { Text("下一周") }
        }
        Text("第 ${selected+1} 周  ·  $start — ${start.plusDays(6)}",fontSize=15.sp)
        records[selected].orEmpty().forEach { item ->
            EntryCard(item,life.today) { editor=item }
        }
        Button({editor=Entry(Kind.WEEK,start,"")},Modifier.fillMaxWidth()) { Text("写下这一周") }
    }

}

@Composable
fun Moments(life: Life, book: Book, save: (Book) -> Unit) {
    var editor by rememberSaveable { mutableStateOf<Entry?>(null) }
    editor?.let { EditEntry(it,life.today,book,save) { editor=null } }
    if (editor != null) return
    val sorted = remember(book,life.today) {
        book.entries.sortedBy { kotlin.math.abs(DAYS.between(life.today,it.occurrence(life.today))) }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding=PaddingValues(horizontal=Edge,vertical=16.dp),
        verticalArrangement=Arrangement.spacedBy(16.dp)) {
        item { Heading("时刻", "纪念过去，也给未来留一封信。") }
        item {
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Button({ editor=Entry(Kind.DATE,life.today,"") },Modifier.weight(1f)) { Text("＋ 纪念日") }
                OutlinedButton({ editor=Entry(Kind.LETTER,life.today.plusDays(1),"") },Modifier.weight(1f)) { Text("时间胶囊") }
            }
        }
        if (sorted.isEmpty()) item {
            Text("还没有记录。选一个值得记住的日子吧。",color=Mist,modifier=Modifier.padding(top=45.dp))
        }
        items(sorted,key={it.id}) { item -> EntryCard(item,life.today) { editor=item } }
    }

}

@Composable
private fun EntryCard(item: Entry, today: LocalDate, edit: () -> Unit) {
    val locked = item.locked(today)
    val day = item.occurrence(today)
    val count = DAYS.between(today,day)
    val status = when {
        locked -> "$count 天后解锁"
        item.kind == Kind.LETTER -> "可阅读"
        count == 0L -> "今天"
        count > 0L -> "还有 $count 天"
        else -> "已过 ${-count} 天"
    }
    Column(Modifier.fillMaxWidth().clip(Panel).background(MaterialTheme.colorScheme.surface)
        .clickable(enabled=!locked,onClick=edit).padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text("${item.kind.label}  ·  $day    $status",color=accent,fontSize=14.sp)
        Text(item.title,fontSize=20.sp)
        if (!locked && item.body.isNotBlank()) Text(item.body,color=Mist)
    }
}

@Composable
private fun EditEntry(entry: Entry, today: LocalDate, book: Book, save: (Book) -> Unit, close: () -> Unit) {
    val context = LocalContext.current
    val exists = entry in book.entries
    var title by rememberSaveable { mutableStateOf(entry.title) }
    var body by rememberSaveable { mutableStateOf(entry.body) }
    var day by rememberSaveable { mutableStateOf(entry.day) }
    var annual by rememberSaveable { mutableStateOf(entry.yearly) }
    var deleting by remember { mutableStateOf(false) }
    val letter = entry.kind == Kind.LETTER
    val valid = title.isNotBlank() && (!letter || (body.isNotBlank() && (exists || day > today)))
    if (deleting) {
        AlertDialog(onDismissRequest={deleting=false}, title={Text("删除「${entry.title}」？")},
            text={Text("这条记录将从本机移除。")}, confirmButton={
                TextButton({ save(book.copy(entries=book.entries-entry)); close() }) { Text("确认删除") }
            },dismissButton={TextButton({deleting=false}) { Text("取消") }})
        return
    }
    androidx.activity.compose.BackHandler(onBack=close)
    Page {
        Text(entry.kind.label, fontSize=26.sp)
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(title,{if(it.length<=60) title=it},Modifier.fillMaxWidth(),label={Text("标题")}, singleLine=true)
            if (entry.kind != Kind.WEEK) {
                LineItem(if(letter) "解锁日" else "日期",day.toString()) { pickDay(context,day) {day=it} }
            }
            if (entry.kind == Kind.DATE) Row(verticalAlignment=Alignment.CenterVertically) {
                Checkbox(annual,{annual=it}); Text("每年纪念")
            }
            OutlinedTextField(body,{if(it.length<=8000) body=it},Modifier.fillMaxWidth(),label={Text(if(letter)"给未来的自己" else "内容")}, minLines=3,maxLines=8)
            if (letter && !exists) Text("选择未来的日期。封存后按本地日期解锁，内容不加密。",color=Mist)
            if (exists) TextButton({deleting=true}) { Text("删除记录") }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(16.dp)) {
        Button({
            val updated = entry.copy(day=day,title=title.trim(),body=body,yearly=annual)
            save(book.copy(entries=book.entries-entry+updated))
            close()
        },enabled=valid) { Text(if(letter && !exists) "封存" else "保存") }
        TextButton(close) { Text("取消") }
        }
    }
}
