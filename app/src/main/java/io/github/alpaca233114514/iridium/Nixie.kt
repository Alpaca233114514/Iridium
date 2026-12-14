package io.github.alpaca233114514.iridium

import android.graphics.*
import androidx.core.graphics.withTranslation
import androidx.core.graphics.withClip
import kotlin.math.roundToInt

// 灯丝使用独立的单线轮廓。 Each cathode follows one continuous wire.
object Nixie {
    private val wires = List(10) { n ->
        Path().apply {
            when (n) {
                0 -> addOval(24f, 27f, 76f, 111f, Path.Direction.CW)
                1 -> { moveTo(32f, 46f); lineTo(52f, 27f); lineTo(52f, 111f) }
                2 -> {
                    moveTo(25f, 49f); cubicTo(30f, 11f, 86f, 25f, 72f, 56f)
                    cubicTo(66f, 70f, 31f, 90f, 24f, 110f); lineTo(76f, 110f)
                }
                3 -> {
                    moveTo(26f, 29f); lineTo(73f, 29f); lineTo(43f, 64f)
                    cubicTo(86f, 53f, 87f, 110f, 51f, 111f); quadTo(32f, 112f, 24f, 95f)
                }
                4 -> { moveTo(61f, 111f); lineTo(61f, 27f); lineTo(20f, 86f); lineTo(79f, 86f) }
                5 -> {
                    moveTo(73f, 29f); lineTo(31f, 29f); lineTo(28f, 66f)
                    cubicTo(60f, 42f, 86f, 73f, 71f, 99f); cubicTo(63f, 115f, 34f, 116f, 24f, 96f)
                }
                6 -> {
                    moveTo(66f, 27f); cubicTo(35f, 43f, 13f, 79f, 31f, 102f)
                    cubicTo(49f, 124f, 83f, 105f, 74f, 78f); cubicTo(66f, 55f, 36f, 58f, 25f, 80f)
                }
                7 -> { moveTo(24f, 29f); lineTo(76f, 29f); quadTo(43f, 76f, 39f, 111f) }
                8 -> {
                    moveTo(50f, 66f); cubicTo(8f, 49f, 30f, 27f, 50f, 27f)
                    cubicTo(74f, 27f, 87f, 52f, 50f, 66f)
                    cubicTo(6f, 83f, 25f, 111f, 50f, 111f); cubicTo(76f, 111f, 93f, 84f, 50f, 66f)
                }
                9 -> {
                    moveTo(36f, 111f); cubicTo(71f, 87f, 86f, 55f, 68f, 35f)
                    cubicTo(50f, 15f, 18f, 34f, 26f, 59f); cubicTo(34f, 83f, 64f, 81f, 74f, 59f)
                }
            }
        }
    }

    private val mesh = Path().apply {
        for (row in 0..24) for (col in 0..11) {
            val x = col * 9f + (row % 2) * 4.5f
            val y = row * 5.196f
            moveTo(x - 1.5f, y - 2.598f); lineTo(x - 3f, y)
            lineTo(x - 1.5f, y + 2.598f); lineTo(x + 1.5f, y + 2.598f)
        }
    }

    fun draw(canvas: Canvas, width: Float, height: Float, glow: Glow, decimals: String? = null) {
        val digits = two(glow.number) + if (decimals == null) "" else ".$decimals"
        val units = digits.length * 100f - if (decimals == null) 0f else 60f
        val scale = minOf(width / units, height / 164f)
        canvas.withTranslation((width - scale * units) / 2, (height - 164 * scale) / 2) {
            canvas.scale(scale, scale)
            for (digit in digits) {
                if (digit == '.') {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG)
                    p.shader = RadialGradient(20f,105f,25f,0xFFFFAD28.toInt(),0x00FF6600,Shader.TileMode.CLAMP)
                    p.alpha = (255 * glow.power).roundToInt()
                    canvas.drawCircle(20f,105f,25f,p)
                    p.shader = null
                    p.color = 0xFFFFE9A5.toInt()
                    p.alpha = (255 * glow.power).roundToInt()
                    canvas.drawCircle(20f,105f,7f,p)
                    canvas.translate(40f,0f)
                    continue
                }
                tube(canvas, digit.digitToInt(), glow.power)
                canvas.translate(100f, 0f)
            }
        }
    }

    private fun tube(c: Canvas, digit: Int, power: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        fun gradient(left: Float, right: Float, vararg colors: Int) =
            LinearGradient(left, 0f, right, 0f, colors, null, Shader.TileMode.CLAMP)
        fun stroke(path: Path, color: Long, width: Float, opacity: Float = 1f) {
            p.shader = null
            p.style = Paint.Style.STROKE
            p.strokeCap = Paint.Cap.ROUND
            p.strokeJoin = Paint.Join.ROUND
            p.color = color.toInt()
            p.alpha = (p.alpha * opacity).roundToInt()
            p.strokeWidth = width
            c.drawPath(path, p)
        }
        val glass = Path().apply {
            moveTo(9f, 133f); lineTo(9f, 41f); cubicTo(9f,-6f,91f,-6f,91f,41f)
            lineTo(91f,133f); quadTo(50f,140f,9f,133f); close()
        }
        p.shader = gradient(9f, 91f, 0xff32373b.toInt(), 0xff101214.toInt(),
            0xff050607.toInt(), 0xff101214.toInt(), 0xff23272c.toInt())
        c.drawPath(glass, p)
        c.withClip(glass) {
            p.shader = null
            p.color = 0xff454344.toInt()
            for (x in listOf(17f,83f)) {
                c.drawRect(x, 25f, x+1.2f,135f,p)
                for (y in listOf(35f,66f,98f,120f)) c.drawCircle(x+.6f,y,1.6f,p)
            }
            for (wire in wires) stroke(wire, 0x324C4642, 1.2f)
            p.style = Paint.Style.FILL
            p.shader = RadialGradient(50f, 73f, 69f, 0x55ff8409, 0x00ff3900, Shader.TileMode.CLAMP)
            p.alpha = (255 * power).roundToInt()
            c.drawRect(0f,0f,100f,140f,p)
            val cathode = wires[digit]
            stroke(cathode, 0x0FFF3300, 26f, power)
            stroke(cathode, 0x24FF3300, 17f, power)
            stroke(cathode, 0x4AFF4400, 10f, power)
            stroke(cathode, 0xA0FF7600, 6f, power)
            stroke(cathode, 0xFFFFA820, 3.6f, power)
            stroke(cathode, 0xFFFFEDA8, 2.1f, power)
            stroke(mesh, 0x50434443, .52f)
            p.style = Paint.Style.FILL
            p.color = Color.WHITE
            p.shader = gradient(9f,91f,0x09ffffff,0x28f1ffff,0x00ffffff,0,0,0,0x0effffff,0)
            c.drawPath(glass,p)
        }
        stroke(glass, 0x60768996, .85f)
        stroke(Path().apply { moveTo(15f, 55f); lineTo(15f, 39f); quadTo(16f, 13f, 44f, 11f) },0x50e6f3ff,1.9f)
        stroke(Path().apply { moveTo(87f, 69f); lineTo(87f, 108f) },0x34f1ffff,1f)
        p.style = Paint.Style.FILL
        p.color = Color.WHITE
        p.shader = gradient(6f,94f,0xff101315.toInt(),0xff45484c.toInt(),0xff171819.toInt(),
            0xff282a2c.toInt(),0xff101113.toInt(),0xff363b3e.toInt(),0xff0d0e10.toInt())
        c.drawRoundRect(6f,130f,94f,154f,5f,5f,p)
        p.shader = null
        p.color = 0xff08090a.toInt()
        c.drawRect(6f,136f,94f,137.5f,p)
        c.drawRect(6f,150f,94f,151f,p)
        p.color = 0x80b7bdc0.toInt()
        c.drawRect(10f,130f,90f,130.8f,p)
        for (i in 0..4) c.drawRect(28f + i*10,154f,31f+i*10,159f,p)
    }
}
