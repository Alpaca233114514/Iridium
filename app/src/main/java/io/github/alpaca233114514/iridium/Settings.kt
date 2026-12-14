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
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.*

fun pickDay(context: Context, initial: LocalDate, result: (LocalDate) -> Unit) {
    DatePickerDialog(context, { _,y,m,d -> result(LocalDate.of(y,m+1,d)) },
        initial.year, initial.monthValue-1, initial.dayOfMonth).show()
}

@Composable
fun LineItem(label: String, value: String, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(Panel).background(MaterialTheme.colorScheme.surface)
        .clickable(onClick = action).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Text(value, color = accent, fontFamily = Mono)
        Text("  ›", color = Mist, fontSize = 20.sp)
    }
}

@Composable
fun Setup(old: Profile?, now: Instant, accept: (Profile) -> Unit, cancel: (() -> Unit)?,
          journal: Journal, save: (Book) -> Unit) {
    val context = LocalContext.current
    val zone = remember { old?.zone ?: ZoneId.systemDefault() }
    val today = now.atZone(zone).toLocalDate()
    var day by rememberSaveable { mutableStateOf(old?.date) }
    var time by rememberSaveable { mutableStateOf(old?.birth?.toLocalTime() ?: LocalTime.MIDNIGHT) }
    var years by rememberSaveable { mutableStateOf((old?.years ?: 80).toString()) }
    val profile = day?.let { Profile(it.atTime(time), zone, years.toIntOrNull() ?: 0,
        old?.blue ?: true, old?.motion ?: true) }
    Column(Modifier.fillMaxSize().widthIn(max = 500.dp).verticalScroll(rememberScrollState())
        .padding(horizontal = Edge, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (old == null) {
            Image(androidx.compose.ui.res.painterResource(R.drawable.iridium),null,
                Modifier.size(100.dp).align(Alignment.CenterHorizontally))
            Text("铱  ·  IRIDIUM", Modifier.align(Alignment.CenterHorizontally),
                fontSize = 19.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
        }
        Heading(if (old == null) "从哪一刻开始？" else "时间设置", "出生时间按 ${zone.id} 计算")
        LineItem("出生日期", day?.toString() ?: "选择日期") {
            pickDay(context, day ?: today.minusYears(20)) { day = it }
        }
        LineItem("出生时间", time.toString()) {
            TimePickerDialog(context, { _,h,m -> time = LocalTime.of(h,m) },time.hour,time.minute,true).show()
        }
        OutlinedTextField(years, { if (it.length <= 3 && it.all(Char::isDigit)) years = it },
            Modifier.fillMaxWidth(), label = { Text("人生标尺（岁）") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = years.toIntOrNull() !in 1..150)
        if (years.toIntOrNull() !in 1..150) Text("请填写 1 至 150 岁", color = accent)
        else if (profile != null && !profile.valid(now)) Text("请选择真实存在且不晚于现在的时间", color = accent)
        Button({ profile?.let(accept) },Modifier.fillMaxWidth().height(54.dp),
            enabled = profile?.valid(now) == true) { Text(if (old == null) "开始计时" else "保存设置") }
        if (cancel != null) TextButton(cancel) { Text("取消") }
        else {
            Text("只保存在这台设备上。", Modifier.align(Alignment.CenterHorizontally), color = Mist, fontSize = 14.sp)
            Backup(null,journal,now,save)
        }
    }
}

@Composable
fun Settings(life: Life, book: Book, journal: Journal, save: (Book) -> Unit, preview: () -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val profile = book.profile
    androidx.activity.compose.BackHandler(editing) { editing = false }
    if (editing) {
        Setup(profile,life.now,{ save(book.copy(profile=it)); editing=false },{ editing=false },journal,save)
        return
    }
    Page {
        Heading("铱", "时间流逝，铱然如故。")
        LineItem("出生与标尺", "${profile.date} · ${profile.years} 岁") { editing=true }
        LineItem("主题", if (profile.blue) "冰蓝" else "纯黑") {
            save(book.copy(profile=profile.copy(blue=!profile.blue)))
        }
        LineItem("生日动效", if(profile.motion) "开启" else "关闭") {
            save(book.copy(profile=profile.copy(motion=!profile.motion)))
        }
        OutlinedButton(preview,Modifier.fillMaxWidth()) { Text("生日预演") }
        Text("生日当天零点换岁。若当时未打开，当天首次进入会补播。预演不会影响正式播放。", color=Mist, fontSize=14.sp)
        HorizontalDivider(color=Line)
        Backup(book,journal,life.now,save)
        Text("Iridium  ·  77    /    0.1.0", fontFamily=Mono, color=accent)
        Text("送给自己的生日礼物。\n本地运行，无广告，无联网权限。", color=Mist, fontSize=14.sp)
    }
}

@Composable
private fun Backup(book: Book?, journal: Journal, now: Instant, save: (Book) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun tell(message: String) = Toast.makeText(context,message,Toast.LENGTH_LONG).show()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && book != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    checkNotNull(context.contentResolver.openOutputStream(uri,"wt")).bufferedWriter().use { it.write(book.encode()) }
                }
                tell("备份已导出")
            } catch (_: Exception) { tell("导出失败，请检查保存位置") }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    checkNotNull(context.contentResolver.openInputStream(uri)).bufferedReader().use { it.readText() }
                }
                save(journal.merge(raw,now))
                tell("备份已导入")
            } catch (_: Exception) { tell("无法读取有效的铱备份") }
        }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.SpaceEvenly) {
        if (book != null) TextButton({ export.launch("Iridium-${now.epochSecond}.json") }) { Text("导出备份") }
        TextButton({ import.launch(arrayOf("application/json","text/plain")) }) {
            Text(if (book == null) "从备份恢复" else "合并导入")
        }
    }
    if (book != null) Text("备份为明文，包含未解锁的信件。合并时保留本机设置和已有记录。", color=Mist, fontSize=14.sp)
}
