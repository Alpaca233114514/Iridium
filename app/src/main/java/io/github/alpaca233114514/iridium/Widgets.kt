package io.github.alpaca233114514.iridium

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.*
import androidx.core.graphics.createBitmap
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import java.time.Instant
import java.util.Locale

class AgeWidget : DialWidget(0)
class ProgressWidget : DialWidget(1)
class ElapsedWidget : DialWidget(2)
class CalendarWidget : DialWidget(3)

fun refreshWidgets(context: Context) {
    val manager = AppWidgetManager.getInstance(context) ?: return
    for (provider in listOf(AgeWidget(),ProgressWidget(),ElapsedWidget(),CalendarWidget())) {
        val ids = manager.getAppWidgetIds(ComponentName(context,provider.javaClass))
        if (ids.isNotEmpty()) provider.onUpdate(context,manager,ids)
    }
}

open class DialWidget(private val mode: Int) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val profile = Journal(context).read()?.profile
        val life = profile?.let { Life(it,Instant.now()) }
        val views = RemoteViews(context.packageName,R.layout.widget)
        val launch = PendingIntent.getActivity(context,0,Intent(context,MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        views.setOnClickPendingIntent(R.id.root,launch)
        views.setImageViewBitmap(R.id.face,render(life))
        val description = when {
            life == null -> "打开铱，设置出生日期"
            mode == 0 -> "${life.age}.${life.decimals} 年"
            mode == 1 -> "人生进度 ${(life.fraction*100).toInt()}%"
            mode == 2 -> "累计时长，时分秒"
            else -> "第 ${life.week+1} 周"
        }
        views.setContentDescription(R.id.face,description)
        if (mode == 2 && life != null) {
            views.setViewVisibility(R.id.counter,View.VISIBLE)
            views.setChronometer(R.id.counter,SystemClock.elapsedRealtime()-life.elapsed*1000,null,true)
        }
        manager.updateAppWidget(ids,views)
    }

    fun render(life: Life?): Bitmap {
        val h = when (mode) { 0 -> 220; 3 -> 600; else -> 134 }
        val bitmap = createBitmap(600,h)
        val c = Canvas(bitmap)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(224,237,249)
            textSize = 31f
            textAlign = Paint.Align.CENTER
        }
        when {
            life == null -> c.drawText("打开铱 · 设置出生日期",300f,h/2f+10,p)
            mode == 0 -> Nixie.draw(c,600f,h.toFloat(),Glow(life.age,1f),life.decimals)
            mode == 1 -> {
                c.drawText(String.format(Locale.US,"人生进度    %.4f %%",life.fraction*100),300f,58f,p)
                p.color = Color.DKGRAY
                c.drawRect(42f,90f,558f,95f,p)
                p.color = Color.WHITE
                c.drawRect(42f,90f,42f+516f*life.fraction.toFloat(),95f,p)
            }
            mode == 2 -> {
                c.drawText("你已生活了 ${digits(life.elapsed / 86400)} 天",300f,64f,p)
                p.textSize = 22f
                c.drawText("累计小时  /  分  /  秒",300f,112f,p)
            }
            else -> {
                c.drawText("第 ${life.week+1} 周   /   ${life.profile.weeks}",300f,52f,p)
                val total = life.profile.weeks
                val columns = kotlin.math.ceil(kotlin.math.sqrt(total.toDouble())).toInt()
                val step = 502f/columns
                for (i in 0 until total) {
                    p.color = when {
                        i == life.week -> Color.WHITE
                        i < life.week -> Color.rgb(148,180,206)
                        else -> Color.rgb(45,52,61)
                    }
                    val x = 49f+i%columns*step
                    val y = 74f+i/columns*step
                    c.drawRect(x,y,x+step*.73f,y+step*.73f,p)
                }
            }
        }
        return bitmap
    }
}
