package io.github.alpaca233114514.iridium

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import java.io.File
import java.time.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="zh-rCN-w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val midnight = Instant.parse("2026-12-14T16:00:00Z")
    private val zone = ZoneId.of("Asia/Shanghai")
    private val birth = LocalDateTime.parse("2006-12-15T15:20")
    private fun open(instant: Instant, born: LocalDateTime = birth) {
        ui.runOnIdle {
            Journal(ui.activity).save(Book(Profile(born,zone)))
            ui.activity.clock = Clock.fixed(instant,zone)
            ui.activity.setContent { Iridium(ui.activity.clock) }
        }
        ui.waitForIdle()
    }
    private fun time(instant: Instant) {
        ui.runOnIdle { ui.activity.clock = Clock.fixed(instant,zone) }
        ui.waitForIdle()
    }
    private fun capture(name: String) {
        ui.waitForIdle()
        ui.runOnIdle {
            val view = ui.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            File("build/$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
    }
    @Test fun setupAndMenu() {
        ui.onNodeWithText("开始计时").assertIsNotEnabled()
        capture("setup")
        open(midnight.minusSeconds(4548542))
        ui.onNodeWithText("你生活了").assertIsDisplayed()
        capture("home")
        ui.onNodeWithContentDescription("菜单").performClick()
        ui.onNodeWithText("人生进度").performClick()
        ui.onNodeWithText("余下的时间").assertIsDisplayed()
        capture("remaining")
        ui.onNodeWithText("历").performClick()
        ui.onNodeWithText("人生周历").assertIsDisplayed()
        capture("weeks")
        ui.onNodeWithText("刻").performClick()
        ui.onNodeWithText("时间胶囊").performClick()
        ui.onNodeWithText("封存").assertIsNotEnabled()
        ui.onNodeWithText("标题").performTextInput("给明天")
        ui.onNodeWithText("给未来的自己").performTextInput("测试信件")
        ui.onNodeWithText("封存").performScrollTo().performClick()
        ui.onNodeWithText("给明天").assertIsDisplayed()
        ui.onNodeWithText("测试信件").assertDoesNotExist()
        time(midnight.minusSeconds(4548542-86400))
        ui.onNodeWithText("测试信件").assertIsDisplayed()
        ui.onNodeWithText("铱").performClick()
        ui.onNodeWithText("生日预演").performClick()
        ui.onNodeWithText("生 日 预 演").assertIsDisplayed()
        ui.onNodeWithText("结束预演").performClick()
        val life = Life(Profile(birth,zone),midnight)
        assertFalse(Journal(ui.activity).played(life))
    }

    @Test fun crossMidnightThenReopen() {
        open(midnight.minusSeconds(1))
        ui.onNodeWithContentDescription("19.99999 年").assertExists()
        time(midnight)
        ui.onNodeWithText("生 日 快 乐").assertIsDisplayed()
        ui.onNodeWithContentDescription("20 周岁").assertIsDisplayed()
        capture("birthday")
        ui.mainClock.advanceTimeBy(6000)
        ui.onNodeWithContentDescription("20.00000 年").assertExists()
        assertTrue(Journal(ui.activity).played(Life(Profile(birth,zone),midnight)))
        open(midnight.plusSeconds(4))
        ui.onNodeWithText("生 日 快 乐").assertDoesNotExist()
    }

    @Test fun firstRunAndBirthdayWithoutRestart() {
        ui.runOnIdle { ui.activity.clock = Clock.fixed(midnight.minusSeconds(1),zone) }
        ui.onNodeWithText("选择日期").performClick()
        ui.runOnIdle {
            val picker = org.robolectric.shadows.ShadowDialog.getLatestDialog() as android.app.DatePickerDialog
            picker.updateDate(2006,11,15)
            picker.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick()
        }
        ui.onNodeWithText("2006-12-15").assertExists()
        ui.onNodeWithText("开始计时").performScrollTo().performClick()
        ui.onNodeWithContentDescription("19.99999 年").assertExists()
        ui.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        ui.activityRule.scenario.onActivity { it.clock = Clock.fixed(midnight,zone) }
        ui.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        ui.onNodeWithText("生 日 快 乐").assertIsDisplayed()
        ui.mainClock.advanceTimeBy(6500)
        ui.onNodeWithContentDescription("20.00000 年").assertExists()
    }

    @Test fun unfinishedLetterSurvivesBirthday() {
        open(midnight.minusSeconds(2))
        ui.onNodeWithContentDescription("菜单").performClick()
        ui.onNodeWithText("纪念日与胶囊").performClick()
        ui.onNodeWithText("时间胶囊").performClick()
        ui.onNodeWithText("标题").performTextInput("保存草稿")
        time(midnight)
        ui.onNodeWithText("生 日 快 乐").assertIsDisplayed()
        ui.mainClock.advanceTimeBy(6500)
        ui.onNodeWithText("保存草稿").assertExists()
    }

    @Test fun backgroundDuringBirthday() {
        open(midnight.plusSeconds(3600))
        ui.onNodeWithText("生 日 快 乐").assertIsDisplayed()
        ui.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        ui.mainClock.advanceTimeBy(8000)
        ui.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        ui.onNodeWithText("生 日 快 乐").assertIsDisplayed()
        ui.mainClock.advanceTimeBy(6200)
        ui.onNodeWithText("你生活了").assertIsDisplayed()
    }

    @Test fun largeTextAndScaleSwitch() {
        val instant = midnight.plusSeconds(86400)
        ui.runOnIdle {
            Journal(ui.activity).save(Book(Profile(birth,zone)))
            ui.activity.setContent {
                val density = androidx.compose.ui.platform.LocalDensity.current
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density,1.8f)
                ) { Iridium(Clock.fixed(instant,zone)) }
            }
        }
        ui.onNodeWithText("你生活了").assertIsDisplayed().performClick()
        ui.onNodeWithText("出生至今",substring=true).performClick()
        ui.onNodeWithText("累计小时",substring=true).performClick()
        ui.onNodeWithText("累计秒数",substring=true).assertIsDisplayed()
        ui.onNodeWithText(digits(Life(Profile(birth,zone),instant).elapsed)).assertIsDisplayed()
    }

    @Test @Config(qualifiers="zh-rCN-w320dp-h568dp-mdpi")
    fun compactCentenarian() {
        open(midnight.plusSeconds(86400),birth.minusYears(80))
        ui.onNodeWithContentDescription("100.00273 年").assertIsDisplayed()
        capture("compact")
    }
}
