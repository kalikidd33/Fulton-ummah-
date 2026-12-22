package com.example.notifications

import android.icu.util.IslamicCalendar
import com.example.data.DailyPrayerSchedule
import com.example.data.PrayerMethod
import com.example.data.PrayerName
import com.example.data.PrayerTimeEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Astronomical prayer time calculator calibrated for Fulton, Missouri (Callaway County).
 * Works completely offline with automatic America/Chicago DST handling.
 */
object PrayerTimeCalculator {
    const val FULTON_LAT = 38.8467
    const val FULTON_LNG = -91.9480
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LNG = 39.8262
    private val fultonTz: TimeZone = TimeZone.getTimeZone("America/Chicago")

    private val islamicMonths = arrayOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    fun calculateQiblaBearing(
        latDeg: Double = FULTON_LAT,
        lngDeg: Double = FULTON_LNG
    ): Double {
        val phi1 = Math.toRadians(latDeg)
        val phi2 = Math.toRadians(KAABA_LAT)
        val deltaLambda = Math.toRadians(KAABA_LNG - lngDeg)
        val y = sin(deltaLambda)
        val x = cos(phi1) * tan(phi2) - sin(phi1) * cos(deltaLambda)
        var bearing = Math.toDegrees(atan2(y, x))
        bearing = (bearing + 360.0) % 360.0
        return bearing
    }

    fun calculateSchedule(
        nowMillis: Long = System.currentTimeMillis(),
        method: PrayerMethod = PrayerMethod.ISNA,
        asrHanafi: Boolean = false
    ): DailyPrayerSchedule {
        val cal = Calendar.getInstance(fultonTz).apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val tzOffsetHours = fultonTz.getOffset(nowMillis) / 3_600_000.0

        val times = computeTimesHours(year, month, day, FULTON_LAT, FULTON_LNG, tzOffsetHours, method, asrHanafi)
        val timeFmt = SimpleDateFormat("h:mm a", Locale.US).apply { timeZone = fultonTz }
        val dateFmt = SimpleDateFormat("EEEE, MMM d", Locale.US).apply { timeZone = fultonTz }

        val rawList = listOf(
            PrayerName.FAJR to times.fajr,
            PrayerName.SUNRISE to times.sunrise,
            PrayerName.DHUHR to times.dhuhr,
            PrayerName.ASR to times.asr,
            PrayerName.MAGHRIB to times.maghrib,
            PrayerName.ISHA to times.isha
        )

        val entriesWithMillis = rawList.map { (name, hours) ->
            val millis = hoursToEpochMillis(cal, hours)
            Triple(name, millis, timeFmt.format(Date(millis)))
        }

        val firstUpcomingIdx = entriesWithMillis.indexOfFirst { (name, millis, _) ->
            name != PrayerName.SUNRISE && millis > nowMillis
        }

        val entries: List<PrayerTimeEntry>
        val nextEntry: PrayerTimeEntry

        if (firstUpcomingIdx >= 0) {
            entries = entriesWithMillis.mapIndexed { idx, (name, millis, fmt) ->
                PrayerTimeEntry(
                    prayer = name,
                    formattedTime = fmt,
                    epochMillis = millis,
                    passed = millis <= nowMillis,
                    nextPrayer = idx == firstUpcomingIdx
                )
            }
            nextEntry = entries[firstUpcomingIdx]
        } else {
            // After Isha — next prayer is tomorrow's Fajr
            val tomorrow = Calendar.getInstance(fultonTz).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val tOffset = fultonTz.getOffset(tomorrow.timeInMillis) / 3_600_000.0
            val tTimes = computeTimesHours(
                tomorrow.get(Calendar.YEAR),
                tomorrow.get(Calendar.MONTH) + 1,
                tomorrow.get(Calendar.DAY_OF_MONTH),
                FULTON_LAT,
                FULTON_LNG,
                tOffset,
                method,
                asrHanafi
            )
            val tomorrowFajrMillis = hoursToEpochMillis(tomorrow, tTimes.fajr)
            entries = entriesWithMillis.map { (name, millis, fmt) ->
                PrayerTimeEntry(
                    prayer = name,
                    formattedTime = fmt,
                    epochMillis = millis,
                    passed = true,
                    nextPrayer = false
                )
            }
            nextEntry = PrayerTimeEntry(
                prayer = PrayerName.FAJR,
                formattedTime = timeFmt.format(Date(tomorrowFajrMillis)),
                epochMillis = tomorrowFajrMillis,
                passed = false,
                nextPrayer = true
            )
        }

        return DailyPrayerSchedule(
            locationLabel = "Fulton, Missouri",
            coordinatesLabel = "38.85° N, 91.95° W • CST/CDT",
            hijriDate = formatHijriDate(nowMillis),
            gregorianDate = dateFmt.format(Date(nowMillis)),
            qiblaBearingDegrees = calculateQiblaBearing(),
            method = method,
            entries = entries,
            nextEntry = nextEntry
        )
    }

    fun formatCountdown(targetEpochMillis: Long, nowMillis: Long): String {
        val diff = (targetEpochMillis - nowMillis).coerceAtLeast(0L)
        val totalSeconds = diff / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%dh %02dm %02ds", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02dm %02ds", minutes, seconds)
        }
    }

    private fun formatHijriDate(nowMillis: Long): String {
        return try {
            val hijri = IslamicCalendar(Date(nowMillis))
            val day = hijri.get(IslamicCalendar.DAY_OF_MONTH)
            val monthIdx = hijri.get(IslamicCalendar.MONTH).coerceIn(0, 11)
            val year = hijri.get(IslamicCalendar.YEAR)
            "$day ${islamicMonths[monthIdx]} $year AH"
        } catch (_: Exception) {
            "Hijri Calendar"
        }
    }

    private fun hoursToEpochMillis(baseCal: Calendar, hours: Double): Long {
        val normalized = fixHour(hours)
        val h = floor(normalized).toInt()
        val m = floor((normalized - h) * 60.0 + 0.5).toInt()
        return (baseCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private data class PrayerHours(
        val fajr: Double,
        val sunrise: Double,
        val dhuhr: Double,
        val asr: Double,
        val maghrib: Double,
        val isha: Double
    )

    private fun computeTimesHours(
        year: Int,
        month: Int,
        day: Int,
        lat: Double,
        lng: Double,
        tzOffset: Double,
        method: PrayerMethod,
        asrHanafi: Boolean
    ): PrayerHours {
        val jd = julianDate(year, month, day) - lng / (15.0 * 24.0)
        val d = jd - 2451545.0

        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = datan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val decl = dasin(dsin(e) * dsin(l))
        val eqt = q / 15.0 - fixHour(ra)

        val dhuhr = fixHour(12.0 + tzOffset - lng / 15.0 - eqt)
        val sunriseDiff = sunAngleTimeDiff(lat, decl, 0.833)
        val sunrise = dhuhr - sunriseDiff
        val sunset = dhuhr + sunriseDiff

        val fajr = dhuhr - sunAngleTimeDiff(lat, decl, method.fajrAngle)

        val asrFactor = if (asrHanafi) 2.0 else 1.0
        val asrAngle = -darccot(asrFactor + dtan(abs(lat - decl)))
        val asr = dhuhr + sunAngleTimeDiff(lat, decl, -asrAngle)

        val maghrib = sunset
        val isha = if (method.ishaFixedMinutes != null) {
            maghrib + method.ishaFixedMinutes / 60.0
        } else {
            dhuhr + sunAngleTimeDiff(lat, decl, method.ishaAngle)
        }

        return PrayerHours(fajr, sunrise, dhuhr, asr, maghrib, isha)
    }

    private fun sunAngleTimeDiff(lat: Double, decl: Double, angle: Double): Double {
        val numerator = -dsin(angle) - dsin(lat) * dsin(decl)
        val denominator = dcos(lat) * dcos(decl)
        val cosH = (numerator / denominator).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(cosH)) / 15.0
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun dsin(d: Double) = sin(Math.toRadians(d))
    private fun dcos(d: Double) = cos(Math.toRadians(d))
    private fun dtan(d: Double) = tan(Math.toRadians(d))
    private fun dasin(x: Double) = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun datan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
    private fun darccot(x: Double) = Math.toDegrees(atan(1.0 / x))

    private fun fixAngle(a: Double): Double {
        var res = a % 360.0
        if (res < 0) res += 360.0
        return res
    }

    private fun fixHour(h: Double): Double {
        var res = h % 24.0
        if (res < 0) res += 24.0
        return res
    }
}
