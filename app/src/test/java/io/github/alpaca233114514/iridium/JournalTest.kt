package io.github.alpaca233114514.iridium

import android.graphics.Bitmap
import android.graphics.Canvas
import java.time.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class JournalTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val profile = Profile(LocalDateTime.parse("2006-12-15T13:10"), ZoneId.of("Asia/Shanghai"))
    private val now = Instant.parse("2026-12-14T16:00:00Z")

    @Test fun completionSurvivesReopening() {
        val journal = Journal(context)
        val life = Life(profile, now)
        journal.save(Book(profile))
        assertTrue(life.shouldCelebrate(journal.played(life)))
        journal.finish(life)
        val opened = Journal(context)
        assertEquals(profile, opened.read()?.profile)
        assertFalse(life.shouldCelebrate(opened.played(life)))
        val next = Life(profile, now.plus(Duration.ofDays(365)))
        assertTrue(next.shouldCelebrate(opened.played(next)))
    }

    @Test fun mergeDoesNotOverwriteEntries() {
        val journal = Journal(context)
        val day = LocalDate.of(2027, 2, 1)
        val letter = Entry(Kind.LETTER,day,"未来","生日快乐")
        val date = Entry(Kind.DATE, LocalDate.of(2024, 2, 29), "日子", yearly = true)
        assertTrue(letter.locked(day.minusDays(1)))
        assertFalse(letter.locked(day))
        assertEquals(LocalDate.of(2027, 2, 28), date.occurrence(day))
        journal.save(Book(profile,listOf(date)))
        val merged = journal.merge(Book(profile.copy(years = 90),listOf(letter,date.copy(title="xx"))).encode(),now)
        assertEquals(Book(profile,listOf(date,letter)),merged)
        assertThrows(Exception::class.java) { journal.merge("{}",now) }
        assertEquals(Book(profile,listOf(date)), journal.read())
    }

    @Test fun widgetsAndLauncherIcon() {
        val life = Life(profile,now)
        val icon = context.getDrawable(R.mipmap.ic_launcher)!!
        val bitmap = Bitmap.createBitmap(320,320,Bitmap.Config.ARGB_8888)
        icon.setBounds(0,0,320,320)
        icon.draw(Canvas(bitmap))
        java.io.File("build/icon.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        for ((i,widget) in listOf(AgeWidget(),ProgressWidget(),ElapsedWidget(),CalendarWidget()).withIndex()) {
            val empty = widget.render(null)
            val face = widget.render(life)
            assertFalse(face.sameAs(empty))
            java.io.File("build/widget$i.png").outputStream().use { face.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
    }

    @Test fun renderCathodes() {
        val bitmap = Bitmap.createBitmap(1100, 360, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        for (n in 0..4) {
            Nixie.draw(canvas,220f,360f,Glow(n*22+1,1f))
            canvas.translate(220f,0f)
        }
        java.io.File("build/tubes.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        assertNotEquals(0, bitmap.getPixel(50,120))
    }
}
