package io.github.alpaca233114514.iridium

import java.time.*
import java.time.temporal.ChronoUnit.DAYS
import java.time.temporal.ChronoUnit.MONTHS
import java.util.Locale
import kotlin.math.floor

data class Profile(
    val birth: LocalDateTime,
    val zone: ZoneId,
    val years: Int = 80,
    val blue: Boolean = true,
    val motion: Boolean = true
) {
    val date: LocalDate get() = birth.toLocalDate()
    val start: Instant get() = birth.atZone(zone).toInstant()
    val end: Instant get() = birth.plusYears(years.toLong()).atZone(zone).toInstant()
    val weeks: Int get() = ((DAYS.between(date, date.plusYears(years.toLong())) + 6) / 7).toInt()
    fun week(index: Int): LocalDate = date.plusWeeks(index.toLong())
    fun weekOf(day: LocalDate): Int = Math.floorDiv(DAYS.between(date, day), 7L).toInt()
    fun valid(now: Instant): Boolean = date.year >= 1 && start <= now &&
        years in 1..150 && zone.rules.isValidOffset(birth, birth.atZone(zone).offset)
}

data class Span(val years: Int, val months: Int, val days: Int, val hours: Int, val minutes: Int, val seconds: Int) {
    override fun toString() = "${years} 年 ${months} 月 ${days} 天  ${two(hours)}:${two(minutes)}:${two(seconds)}"
}

fun two(n: Int) = n.toString().padStart(2, '0')
fun digits(n: Long) = String.format(Locale.US, "%,d", n)

// 始终从原日期加月份，避免月底逐月漂移。 Anchor months to the original day.
fun span(start: Instant, end: Instant, zone: ZoneId): Span {
    val from = start.atZone(zone)
    val to = maxOf(start, end).atZone(zone)
    var months = MONTHS.between(YearMonth.from(from), YearMonth.from(to))
    if (from.plusMonths(months).isAfter(to)) months--
    val anchor = from.plusMonths(months)
    var days = DAYS.between(anchor.toLocalDate(), to.toLocalDate())
    if (anchor.plusDays(days).isAfter(to)) days--
    val rest = Duration.between(anchor.plusDays(days), to).seconds.toInt()
    return Span((months / 12).toInt(), (months % 12).toInt(), days.toInt(),
        rest / 3600, rest / 60 % 60, rest % 60)
}

class Life(val profile: Profile, val now: Instant) {
    val local = now.atZone(profile.zone)
    val today: LocalDate = local.toLocalDate()
    private val anniversary = profile.date.withYear(today.year)
    val age = (today.year - profile.date.year - if (today < anniversary) 1 else 0).coerceAtLeast(0)
    val birthday = age > 0 && today == anniversary
    val next = profile.date.plusYears(age + 1L)
    // 以相邻生日零点为边界，截断小数以免提前进位。 Truncate between civil birthdays.
    val fractionOfYear: Double get() {
        val start = if (age == 0) profile.start else profile.date.plusYears(age.toLong()).atStartOfDay(profile.zone).toInstant()
        val end = next.atStartOfDay(profile.zone).toInstant()
        return (Duration.between(start, now).toMillis().toDouble() /
            Duration.between(start, end).toMillis()).coerceIn(0.0, .999999999)
    }
    val decimals get() = (fractionOfYear * 100000).toInt().toString().padStart(5, '0')
    val birthdayKey = "${profile.date}/$age"
    val elapsed = Duration.between(profile.start, now).seconds.coerceAtLeast(0)
    val remaining = Duration.between(now, profile.end).seconds.coerceAtLeast(0)
    val fraction = (elapsed.toDouble() / Duration.between(profile.start, profile.end).seconds).coerceIn(0.0, 1.0)
    val week = profile.weekOf(today)
    val exact get() = span(profile.start, now, profile.zone)
    val left get() = span(now, profile.end, profile.zone)

    fun shouldCelebrate(played: Boolean) = birthday && !played

    fun scale(index: Int): Pair<String, String> = when (index) {
        1 -> "累计小时" to String.format(Locale.US, "%,.4f", elapsed / 3600.0)
        2 -> "累计秒数" to digits(elapsed)
        3 -> "地球公转 · 圈（约）" to String.format(Locale.US, "%.8f", elapsed / 31556952.0)
        4 -> "光行距离 · 千米（约）" to String.format(Locale.US, "%,.0f", elapsed * 299792.458)
        else -> "出生至今" to exact.toString()
    }
}

data class Glow(val number: Int, val power: Float)

fun ignition(age: Int, phase: Float): Glow {
    val t = phase.coerceIn(0f, 1f)
    return when {
        t < .32f -> Glow((age - 1).coerceAtLeast(0), 1 - t / .32f)
        t < .60f -> {
            val stage = (t - .32f) / .07f
            Glow((age + listOf(3, 7, 2, 5)[floor(stage).toInt().coerceIn(0, 3)]) %
                (if (age < 100) 100 else 1000), .42f * (1 - stage % 1f))
        }
        else -> Glow(age, ((t - .60f) / .24f).coerceIn(0f, 1f))
    }
}
