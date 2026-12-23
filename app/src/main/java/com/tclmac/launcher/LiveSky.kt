package com.tclmac.launcher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.*

data class GeoPoint(val lat: Double, val lon: Double)

data class SkyWeather(
    val code: Int,
    val isDay: Boolean,
    val fetchedAt: Long,
    val lat: Double,
    val lon: Double,
    val temperatureC: Double = 18.0,
    val humidity: Double = 55.0,
    val precipitationMm: Double = 0.0,
    val cloudCover: Double = 35.0,
    val windKmh: Double = 9.0,
    val visibilityM: Double = 20000.0,
    val windDirectionDeg: Double = 270.0
)

/** Искусственная погода для ручной проверки всех эффектов «Живого неба». */
data class WeatherPreset(
    val key: String,
    val label: String,
    val code: Int,
    val isDay: Boolean,
    val elevation: Float,
    val solarT: Float,
    val moonT: Float,
    val cloudCover: Double,
    val windKmh: Double,
    val precipitationMm: Double,
    val humidity: Double,
    val visibilityM: Double
) {
    fun toWeather(): SkyWeather = SkyWeather(
        code = code,
        isDay = isDay,
        fetchedAt = System.currentTimeMillis(),
        lat = 0.0,
        lon = 0.0,
        temperatureC = 18.0,
        humidity = humidity,
        precipitationMm = precipitationMm,
        cloudCover = cloudCover,
        windKmh = windKmh,
        visibilityM = visibilityM,
        windDirectionDeg = 270.0
    )
}

/** Выбранный в настройках режим проверки (только в памяти, после перезапуска — авто). */
object SkyTest {
    val presets = listOf(
        WeatherPreset("clear", "Ясный день", 0, true, 58f, 0.48f, 0f, 10.0, 9.0, 0.0, 42.0, 30000.0),
        WeatherPreset("sunset", "Золотой закат", 1, true, 7f, 0.90f, 0f, 28.0, 12.0, 0.0, 55.0, 24000.0),
        WeatherPreset("night", "Звёздная ночь", 0, false, -24f, 0f, 0.38f, 6.0, 6.0, 0.0, 50.0, 30000.0),
        WeatherPreset("overcast", "Пасмурно", 3, true, 38f, 0.50f, 0f, 88.0, 16.0, 0.0, 78.0, 12000.0),
        WeatherPreset("drizzle", "Морось", 51, true, 30f, 0.55f, 0f, 92.0, 14.0, 0.6, 88.0, 9000.0),
        WeatherPreset("rain", "Дождь", 61, true, 26f, 0.55f, 0f, 98.0, 24.0, 3.2, 92.0, 7000.0),
        WeatherPreset("downpour", "Ливень", 65, true, 20f, 0.55f, 0f, 100.0, 46.0, 12.0, 96.0, 4500.0),
        WeatherPreset("storm", "Гроза", 95, true, 16f, 0.60f, 0f, 100.0, 62.0, 8.0, 95.0, 4000.0),
        WeatherPreset("snow", "Снег", 73, true, 22f, 0.48f, 0f, 94.0, 18.0, 3.5, 90.0, 5500.0),
        WeatherPreset("fog", "Туман", 45, true, 25f, 0.50f, 0f, 72.0, 4.0, 0.0, 98.0, 900.0),
        WeatherPreset("wind", "Сильный ветер", 3, true, 44f, 0.45f, 0f, 62.0, 72.0, 0.0, 60.0, 18000.0)
    )

    var selectedKey by mutableStateOf("")
        private set

    fun select(key: String) {
        selectedKey = if (presets.any { it.key == key }) key else ""
    }

    fun active(): WeatherPreset? = presets.firstOrNull { it.key == selectedKey }
}

enum class SkyScene(val key: String) {
    CITY_DAY("city_day"),
    CITY_NIGHT("city_night"),
    FOREST("forest"),
    RAIN("rain"),
    SNOW("snow")
}

object LiveSkyRepo {
    private var cached: SkyWeather? = null
    private const val CACHE_MS = 10 * 60 * 1000L

    fun hasLocationPermission(ctx: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun lastKnownPoint(ctx: Context): GeoPoint? {
        if (!hasLocationPermission(ctx)) return null
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        return runCatching {
            val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            val best = providers.mapNotNull { p ->
                runCatching inner@{
                    if (!lm.isProviderEnabled(p)) return@inner null
                    @Suppress("MissingPermission")
                    lm.getLastKnownLocation(p)
                }.getOrNull()
            }.maxByOrNull { it.time } ?: return@runCatching null
            GeoPoint(best.latitude, best.longitude)
        }.getOrNull()
    }

    suspend fun getWeather(@Suppress("UNUSED_PARAMETER") ctx: Context, point: GeoPoint, force: Boolean = false): SkyWeather? {
        val now = System.currentTimeMillis()
        val c = cached
        if (!force && c != null && now - c.fetchedAt < CACHE_MS && distanceKm(c.lat, c.lon, point.lat, point.lon) < 30.0) return c
        return withContext(Dispatchers.IO) {
            runCatching {
                val lat = String.format(Locale.US, "%.4f", point.lat)
                val lon = String.format(Locale.US, "%.4f", point.lon)
                val url = URL(
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                        "&current=weather_code,is_day,temperature_2m,relative_humidity_2m,precipitation," +
                        "cloud_cover,wind_speed_10m,wind_direction_10m,visibility&timezone=auto"
                )
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val cur = JSONObject(body).getJSONObject("current")
                    val isDayRaw = cur.opt("is_day")
                    val isDay = when (isDayRaw) {
                        is Number -> isDayRaw.toInt() == 1
                        is String -> isDayRaw == "1"
                        else -> sunElevationDeg(point.lat, point.lon, System.currentTimeMillis()) > -4.0
                    }
                    val w = SkyWeather(
                        code = optNum(cur, "weather_code", -1.0).toInt(),
                        isDay = isDay,
                        fetchedAt = System.currentTimeMillis(),
                        lat = point.lat,
                        lon = point.lon,
                        temperatureC = optNum(cur, "temperature_2m", 18.0),
                        humidity = optNum(cur, "relative_humidity_2m", 55.0),
                        precipitationMm = optNum(cur, "precipitation", 0.0),
                        cloudCover = optNum(cur, "cloud_cover", 35.0),
                        windKmh = optNum(cur, "wind_speed_10m", 9.0),
                        visibilityM = optNum(cur, "visibility", 20000.0),
                        windDirectionDeg = optNum(cur, "wind_direction_10m", 270.0)
                    )
                    cached = w
                    w
                } finally {
                    conn.disconnect()
                }
            }.getOrNull() ?: cached
        }
    }

    private fun optNum(cur: JSONObject, key: String, default: Double): Double {
        val v = when (val raw = cur.opt(key)) {
            is Number -> raw.toDouble()
            is String -> raw.toDoubleOrNull() ?: return default
            else -> return default
        }
        return if (v.isFinite()) v else default
    }

    fun resolveScene(point: GeoPoint?, weather: SkyWeather?, nowMillis: Long = System.currentTimeMillis()): SkyScene {
        val code = weather?.code ?: -1
        if (code in 71..77 || code in 85..86) return SkyScene.SNOW
        if (code in 51..67 || code in 80..82 || code in 95..99) return SkyScene.RAIN

        val isDay = when {
            weather != null -> weather.isDay
            point != null -> sunElevationDeg(point.lat, point.lon, nowMillis) > -6.0
            else -> localIsDay(nowMillis)
        }
        if (!isDay) return SkyScene.CITY_NIGHT
        // Clear-ish daytime: show forest scene, otherwise city day.
        return if (code == 0 || code == 1 || code == 2) SkyScene.FOREST else SkyScene.CITY_DAY
    }

    fun localIsDay(nowMillis: Long): Boolean {
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply { timeInMillis = nowMillis }
        val h = cal.get(Calendar.HOUR_OF_DAY)
        return h in 7..19
    }

    fun sunElevationDeg(lat: Double, lon: Double, nowMillis: Long): Double {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0 + cal.get(Calendar.SECOND) / 3600.0
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR).toDouble()
        val decl = Math.toRadians(-23.44) * cos(Math.toRadians(360.0 / 365.0 * (dayOfYear + 10.0)))
        val eqTime = 229.18 * (0.000075 + 0.001868 * cos(rad(360.0 / 365.0 * (dayOfYear - 81.0))) - 0.032077 * sin(rad(360.0 / 365.0 * (dayOfYear - 81.0))) - 0.014615 * cos(2 * rad(360.0 / 365.0 * (dayOfYear - 81.0))) - 0.040849 * sin(2 * rad(360.0 / 365.0 * (dayOfYear - 81.0))))
        val solarMinutes = (((hour * 60.0 + eqTime + 4.0 * lon) % 1440.0) + 1440.0) % 1440.0
        val hourAngle = Math.toRadians(solarMinutes / 4.0 - 180.0)
        val latRad = Math.toRadians(lat)
        val sinElev = sin(latRad) * sin(decl) + cos(latRad) * cos(decl) * cos(hourAngle)
        return Math.toDegrees(asin(sinElev.coerceIn(-1.0, 1.0)))
    }

    private fun rad(deg: Double) = Math.toRadians(deg)

    private fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = rad(lat2 - lat1)
        val dLon = rad(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) + cos(rad(lat1)) * cos(rad(lat2)) * sin(dLon / 2).pow(2.0)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }
}

// ---------------------------------------------------------------------------
// Художественные фоны и детерминированные данные анимации
// ---------------------------------------------------------------------------

private enum class ArtBackdrop(val resName: String, val wallFallback: Int) {
    DAY("wall_art_day", 3),
    SUNSET("wall_art_sunset", 1),
    NIGHT("wall_art_night", 0),
    OVERCAST("wall_art_overcast", 4)
}

private data class StarSpec(val x: Float, val y: Float, val r: Float, val phase: Float, val speed: Float)
private data class PuffSpec(val dx: Float, val dy: Float, val bucket: Int)
private data class CloudSpec(val x0: Float, val y: Float, val speed: Float, val puffs: List<PuffSpec>)
private data class DropSpec(val x0: Float, val y0: Float, val len: Float, val speed: Float, val alpha: Float)
private data class FlakeSpec(val x0: Float, val y0: Float, val r: Float, val speed: Float, val sway: Float, val phase: Float)

private data class SkyState(
    val art: ArtBackdrop,
    val elevation: Float,
    val solarT: Float,
    val moonT: Float,
    val cover: Float,
    val windKmh: Float,
    val windSign: Float,
    val humidity: Float,
    val visibilityM: Float,
    val rain: Boolean,
    val snow: Boolean,
    val storm: Boolean,
    val clouds: List<CloudSpec>,
    val stars: List<StarSpec>,
    val drops: List<DropSpec>,
    val flakes: List<FlakeSpec>
)

/** Радиусы «пуфов» облаков в сетке 1280×720 (умножаются на unit). */
private val CLOUD_RADII = floatArrayOf(24f, 34f, 46f, 60f, 76f)

/** Детерминированный псевдослучайный генератор без Random и без аллокаций. */
private fun h01(seed: Int): Float {
    var x = (seed * 0x45D9F3B) xor 0x9E3779B9.toInt()
    x = x xor (x ushr 16)
    x = x * 0x45D9F3B
    x = x xor (x ushr 16)
    return ((x and 0x7FFFFFFF).toFloat()) / 2147483647f
}

private fun modf(a: Float, n: Float): Float = ((a % n) + n) % n
private fun modd(a: Double, n: Double): Double = ((a % n) + n) % n

private data class SolarWindow(val sunriseUtcMin: Double, val sunsetUtcMin: Double)

private fun solarWindow(lat: Double, lon: Double, nowMillis: Long): SolarWindow? {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = nowMillis }
    val doy = cal.get(Calendar.DAY_OF_YEAR).toDouble()
    val a = Math.toRadians(360.0 / 365.0 * (doy - 81.0))
    val decl = Math.toRadians(-23.44) * cos(Math.toRadians(360.0 / 365.0 * (doy + 10.0)))
    val eqTime = 229.18 * (0.000075 + 0.001868 * cos(a) - 0.032077 * sin(a) - 0.014615 * cos(2 * a) - 0.040849 * sin(2 * a))
    val noon = 720.0 - eqTime - 4.0 * lon
    val latR = Math.toRadians(lat)
    val denom = cos(latR) * cos(decl)
    if (abs(denom) < 1e-4) return null
    val cosH = (sin(Math.toRadians(-4.0)) - sin(latR) * sin(decl)) / denom
    if (cosH < -1.0 || cosH > 1.0) return null
    val halfDay = Math.toDegrees(acos(cosH.coerceIn(-1.0, 1.0))) * 4.0
    return SolarWindow(noon - halfDay, noon + halfDay)
}

private fun makeStars(): List<StarSpec> = (0 until 72).map { i ->
    val s = i * 2654435761L.toInt()
    StarSpec(
        x = h01(s + 1),
        y = 0.02f + h01(s + 2) * 0.56f,
        r = 0.7f + h01(s + 3) * 1.6f,
        phase = h01(s + 4) * 6.28318f,
        speed = 0.6f + h01(s + 5) * 1.9f
    )
}

private fun makeClouds(cover: Float, code: Int): List<CloudSpec> {
    val count = (7 + (cover * 5f).roundToInt() + (if (code in 95..99) 1 else 0)).coerceIn(7, 12)
    return (0 until count).map { i ->
        val s = i * 131 + 17 + code * 7
        val puffCount = 3 + (h01(s + 3) * 3f).toInt() // 3..5
        val sizeIdx = (h01(s + 4) * CLOUD_RADII.size).toInt().coerceIn(0, CLOUD_RADII.lastIndex)
        val spread = CLOUD_RADII[sizeIdx] * 1.05f
        val puffs = (0 until puffCount).map { p ->
            val ps = s + 100 + p * 29
            val dx = (p - (puffCount - 1) / 2f) * spread * (0.72f + h01(ps) * 0.55f)
            val dy = (h01(ps + 1) - 0.5f) * CLOUD_RADII[sizeIdx] * 0.48f
            val bucket = (sizeIdx + (h01(ps + 2) * 3f).toInt() - 1).coerceIn(0, CLOUD_RADII.lastIndex)
            PuffSpec(dx, dy, bucket)
        }
        CloudSpec(
            x0 = h01(s + 1),
            y = 0.08f + h01(s + 2) * 0.54f,
            speed = 0.65f + h01(s + 5) * 0.75f,
            puffs = puffs
        )
    }
}

private fun makeDrops(precipitationMm: Float): List<DropSpec> {
    val count = (44 + precipitationMm * 26f).toInt().coerceIn(44, 130)
    return (0 until count).map { i ->
        val s = i * 977 + 31
        DropSpec(
            x0 = h01(s + 1),
            y0 = h01(s + 2),
            len = 13f + h01(s + 3) * 18f,
            speed = 0.78f + h01(s + 4) * 0.55f,
            alpha = 0.22f + h01(s + 5) * 0.34f
        )
    }
}

private fun makeFlakes(precipitationMm: Float): List<FlakeSpec> {
    val count = (46 + precipitationMm * 22f).toInt().coerceIn(46, 110)
    return (0 until count).map { i ->
        val s = i * 613 + 79
        FlakeSpec(
            x0 = h01(s + 1),
            y0 = h01(s + 2),
            r = 1.5f + h01(s + 3) * 2.8f,
            speed = 0.70f + h01(s + 4) * 0.65f,
            sway = 0.55f + h01(s + 5) * 1.1f,
            phase = h01(s + 6) * 6.28318f
        )
    }
}

private fun buildSkyState(
    point: GeoPoint?,
    weather: SkyWeather?,
    nowMillis: Long,
    preset: WeatherPreset? = null
): SkyState {
    val w = preset?.toWeather() ?: weather
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = nowMillis }
    val nowUtcMin = utcCal.get(Calendar.HOUR_OF_DAY) * 60.0 + utcCal.get(Calendar.MINUTE) + utcCal.get(Calendar.SECOND) / 60.0
    val localCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val localHour = localCal.get(Calendar.HOUR_OF_DAY) + localCal.get(Calendar.MINUTE) / 60.0

    val elevation = preset?.elevation ?: (point?.let { LiveSkyRepo.sunElevationDeg(it.lat, it.lon, nowMillis) }
        ?: (sin(((localHour - 6.0) / 12.0) * Math.PI) * 60.0)).toFloat()

    val win = point?.let { solarWindow(it.lat, it.lon, nowMillis) }
    val sunrise = win?.sunriseUtcMin ?: 360.0
    val sunset = win?.sunsetUtcMin ?: 1080.0
    val dayLen = max(120.0, sunset - sunrise)
    val nightLen = max(120.0, modd(sunrise + 1440.0 - sunset, 1440.0))
    val solarT = preset?.solarT ?: (modd(nowUtcMin - sunrise, 1440.0) / dayLen).coerceIn(0.0, 1.0).toFloat()
    val moonT = preset?.moonT ?: (modd(nowUtcMin - sunset, 1440.0) / nightLen).coerceIn(0.0, 1.0).toFloat()

    val afterSunrise = modd(nowUtcMin - sunrise, 1440.0) <= 65.0
    val beforeSunset = modd(sunset - nowUtcMin, 1440.0) <= 65.0
    val golden = if (preset != null) (elevation in -4f..18f)
    else (elevation in -4f..18f) || afterSunrise || beforeSunset

    val code = w?.code ?: -1
    val rain = w != null && (code in 51..67 || code in 80..82 || code in 95..99)
    val snow = w != null && (code in 71..77 || code in 85..86)
    val storm = w != null && code in 95..99

    val cover = (w?.cloudCover?.toFloat() ?: 32f).coerceIn(0f, 100f) / 100f
    val windKmh = (w?.windKmh?.toFloat() ?: 9f).coerceIn(0f, 90f)
    val humidity = (w?.humidity?.toFloat() ?: 55f).coerceIn(0f, 100f)
    val visibilityM = (w?.visibilityM?.toFloat() ?: 20000f).coerceIn(0f, 50000f)
    val precipitationMm = (w?.precipitationMm?.toFloat() ?: 0f).coerceIn(0f, 50f)
    // Метеорологическое направление — откуда дует ветер; вектор движения = dir + 180.
    val windSign = (-sin(Math.toRadians(w?.windDirectionDeg ?: 270.0))).toFloat().let {
        when {
            it > 0.18f -> 1f
            it < -0.18f -> -1f
            else -> 1f
        }
    }

    val isNight = elevation < -4f || w?.isDay == false
    val overcast = w != null && (rain || snow || w.cloudCover > 65.0 || w.visibilityM < 8000.0)
    val art = when {
        isNight -> ArtBackdrop.NIGHT
        golden -> ArtBackdrop.SUNSET
        overcast -> ArtBackdrop.OVERCAST
        else -> ArtBackdrop.DAY
    }

    return SkyState(
        art = art,
        elevation = elevation,
        solarT = solarT,
        moonT = moonT,
        cover = cover,
        windKmh = windKmh,
        windSign = windSign,
        humidity = humidity,
        visibilityM = visibilityM,
        rain = rain,
        snow = snow,
        storm = storm,
        clouds = makeClouds(cover, code),
        stars = makeStars(),
        drops = if (rain) makeDrops(precipitationMm) else emptyList(),
        flakes = if (snow) makeFlakes(precipitationMm) else emptyList()
    )
}

// ---------------------------------------------------------------------------
// Composable
// ---------------------------------------------------------------------------

@Composable
fun LiveSkyWallpaper(prefs: Prefs, modifier: Modifier = Modifier.fillMaxSize()) {
    val ctx = LocalContext.current
    val density = LocalDensity.current.density
    var point by remember { mutableStateOf<GeoPoint?>(null) }
    var weather by remember { mutableStateOf<SkyWeather?>(null) }
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var frameNanos by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        point = LiveSkyRepo.lastKnownPoint(ctx)
    }

    // Обновление реальной погоды: кеш 10 минут, таймаут 5 секунд, fallback на кеш.
    LaunchedEffect(prefs.weatherEnabled, point?.lat, point?.lon) {
        while (true) {
            val p = point ?: LiveSkyRepo.lastKnownPoint(ctx)?.also { point = it }
            weather = if (prefs.weatherEnabled && p != null) {
                LiveSkyRepo.getWeather(ctx, p)
            } else {
                null
            }
            delay(10 * 60 * 1000L)
        }
    }

    // Раз в минуту пересчитываем положение солнца / смену сцены без сети.
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            tick = System.currentTimeMillis()
            if (point == null) point = LiveSkyRepo.lastKnownPoint(ctx)
        }
    }

    // Один кадровый источник времени для всего живого слоя (только draw-фаза).
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { nano -> frameNanos = nano }
        }
    }

    val activeWeather = if (prefs.weatherEnabled) weather else null
    val testKey = SkyTest.selectedKey
    val sky = remember(point, activeWeather, tick, testKey) {
        buildSkyState(point, activeWeather, tick, SkyTest.active())
    }

    Box(modifier.clipToBounds()) {
        Crossfade(
            targetState = sky.art,
            animationSpec = tween(1400),
            label = "artBackdropFade",
            modifier = Modifier.fillMaxSize()
        ) { art ->
            // Лёгкий параллакс и «дыхание» базового пейзажа от ветра (4..10 px в сетке 1280×720).
            ArtBackdropImage(
                art = art,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val t = frameNanos / 1_000_000_000f
                        val amp = (4f + sky.windKmh * 0.28f).coerceIn(4f, 10f)
                        translationX = sin(t * 0.22f) * amp * density
                        scaleX = 1.045f
                        scaleY = 1.045f
                    }
            )
        }

        // Живой атмосферный слой поверх художественного фона.
        Canvas(Modifier.fillMaxSize()) {
            val t = frameNanos / 1_000_000_000f
            val u = size.width / 1280f
            drawLiveAtmosphere(sky, t, u)
        }

        // Мягкий вертикальный vignette для читаемости MenuBar и Dock.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(0.24f),
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(0.30f)
                        )
                    )
                )
        )
    }
}

@Composable
private fun ArtBackdropImage(art: ArtBackdrop, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val resId = remember(art) {
        ctx.resources.getIdentifier(art.resName, "drawable", ctx.packageName)
    }
    if (resId != 0) {
        Image(
            painter = painterResource(resId),
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        Wallpaper(art.wallFallback, modifier)
    }
}

// ---------------------------------------------------------------------------
// Отрисовка живого слоя: солнце/луна, звёзды, облака, осадки, туман, гроза
// ---------------------------------------------------------------------------

private fun DrawScope.drawLiveAtmosphere(s: SkyState, t: Float, u: Float) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.66f
    val breathe = 0.93f + 0.07f * sin(t * 0.55f)

    // Звёзды ночью
    if (s.art == ArtBackdrop.NIGHT) {
        val strength = ((-s.elevation + 2f) / 8f).coerceIn(0.35f, 1f)
        for (st in s.stars) {
            val twinkle = 0.55f + 0.45f * sin(t * st.speed + st.phase)
            drawCircle(
                color = Color(0xFFF2F6FF).copy(alpha = strength * twinkle * 0.85f),
                radius = st.r * u,
                center = Offset(st.x * w, st.y * h)
            )
        }
    }

    drawCelestial(s, t, u, horizonY, breathe)
    drawClouds(s, t, u, horizonY)
    drawHaze(s, t, u, horizonY, breathe)

    if (s.rain) drawRain(s, t, u)
    if (s.snow) drawSnow(s, t, u)

    // Редкие мягкие вспышки при грозе (детерминированный цикл ~17 сек)
    if (s.storm) {
        val phase = modf(t, 17f) / 17f
        val flash = when {
            phase < 0.016f -> 0.20f
            phase in 0.028f..0.042f -> 0.11f
            else -> 0f
        }
        if (flash > 0f) {
            drawRect(Color.White.copy(flash))
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFEAF2FF).copy(flash * 0.8f), Color.Transparent),
                    center = Offset(w * 0.62f, h * 0.12f),
                    radius = w * 0.55f
                )
            )
        }
    }
}

private fun DrawScope.drawCelestial(s: SkyState, t: Float, u: Float, horizonY: Float, breathe: Float) {
    val w = size.width
    val h = size.height

    if (s.art != ArtBackdrop.NIGHT) {
        val sunX = w * (0.08f + 0.84f * s.solarT)
        val height = (s.elevation / 65f).coerceIn(0.015f, 1f)
        val sunY = (horizonY - height * h * 0.52f).coerceIn(h * 0.08f, horizonY)
        val warm = s.art == ArtBackdrop.SUNSET
        val dim = s.art == ArtBackdrop.OVERCAST
        val glow = when {
            warm -> Color(0xFFFF8E5A)
            dim -> Color(0xFFFFE3B8)
            else -> Color(0xFFFFD98A)
        }
        val core = if (warm) Color(0xFFFFD4A3) else Color(0xFFFFF6D6)
        val center = Offset(sunX, sunY)
        val outerR = 220f * u
        val innerR = 92f * u
        val a = (if (dim) 0.22f else 0.42f) * breathe

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glow.copy(a), glow.copy(a * 0.35f), Color.Transparent),
                center = center,
                radius = outerR
            ),
            radius = outerR,
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(core.copy(alpha = (if (dim) 0.22f else 0.60f) * breathe), Color.Transparent),
                center = center,
                radius = innerR
            ),
            radius = innerR,
            center = center
        )
        drawCircle(
            color = core.copy(alpha = (if (dim) 0.38f else 0.95f) * breathe),
            radius = 24f * u,
            center = center
        )
    } else {
        val moonX = w * (0.10f + 0.80f * s.moonT)
        val moonElev = sin(PI * s.moonT).toFloat() * 55f
        val moonY = (horizonY - (moonElev / 65f) * h * 0.52f).coerceIn(h * 0.08f, horizonY * 0.90f)
        val center = Offset(moonX, moonY)
        val haloR = 115f * u

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFCADCFF).copy(0.18f * breathe), Color.Transparent),
                center = center,
                radius = haloR
            ),
            radius = haloR,
            center = center
        )
        drawCircle(Color(0xFFF5F7FF).copy(0.92f), 20f * u, center)
        drawCircle(Color(0xFFC5D2EA).copy(0.22f), 4.2f * u, Offset(moonX - 5f * u, moonY - 3f * u))
        drawCircle(Color(0xFFC5D2EA).copy(0.16f), 3.0f * u, Offset(moonX + 6f * u, moonY + 5f * u))
    }
}

private fun DrawScope.drawClouds(s: SkyState, t: Float, u: Float, horizonY: Float) {
    val color: Color
    val baseAlpha: Float
    when {
        s.storm -> {
            color = Color(0xFF5E6A7D); baseAlpha = 0.72f
        }
        s.rain || s.snow -> {
            color = Color(0xFF8591A3); baseAlpha = 0.66f
        }
        s.art == ArtBackdrop.NIGHT -> {
            color = Color(0xFF94A6C8); baseAlpha = 0.28f
        }
        s.art == ArtBackdrop.SUNSET -> {
            color = Color(0xFFFFC0A0); baseAlpha = 0.54f
        }
        s.art == ArtBackdrop.OVERCAST -> {
            color = Color(0xFFBAC4D0); baseAlpha = 0.66f
        }
        else -> {
            color = Color(0xFFFFFBEF); baseAlpha = 0.56f
        }
    }
    val alpha = (baseAlpha * (0.35f + 0.65f * s.cover)).coerceIn(0.10f, 0.82f)

    // 5 градиентов на кадр вместо десятков: кисть строится вокруг (0,0), а облако двигается translate.
    val brushes = Array(CLOUD_RADII.size) { i ->
        val r = CLOUD_RADII[i] * u
        Brush.radialGradient(
            colors = listOf(color.copy(alpha), color.copy(alpha * 0.58f), Color.Transparent),
            center = Offset.Zero,
            radius = r
        )
    }

    val margin = CLOUD_RADII.last() * 2.2f * u
    val span = size.width + margin * 2f
    val drift = (5f + s.windKmh * 1.8f) * u * s.windSign

    for (c in s.clouds) {
        val raw = c.x0 * span + t * drift * c.speed
        val x = modf(raw, span) - margin
        val y = c.y * horizonY + sin(t * 0.25f + c.speed * 4f) * 2.5f * u
        for (p in c.puffs) {
            val r = CLOUD_RADII[p.bucket] * u
            translate(x + p.dx * u, y + p.dy * u) {
                drawCircle(brush = brushes[p.bucket], radius = r, center = Offset.Zero)
            }
        }
    }
}

private fun DrawScope.drawHaze(s: SkyState, t: Float, u: Float, horizonY: Float, breathe: Float) {
    val w = size.width
    val h = size.height
    val hazeColor = when (s.art) {
        ArtBackdrop.NIGHT -> Color(0xFF233256)
        ArtBackdrop.SUNSET -> Color(0xFFFFB994)
        ArtBackdrop.OVERCAST -> Color(0xFFA7B3C0)
        ArtBackdrop.DAY -> Color(0xFFD9EBFF)
    }
    val fog = (
        0.06f +
            ((s.humidity - 68f) / 32f).coerceIn(0f, 1f) * 0.28f +
            ((11000f - s.visibilityM) / 8000f).coerceIn(0f, 1f) * 0.52f
        ).coerceIn(0.06f, 0.75f)

    // Всегда лёгкая атмосферная дымка у горизонта для глубины, усиливается при влажности/низкой видимости.
    val top = horizonY - h * 0.18f
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                hazeColor.copy(fog * 0.85f * breathe),
                hazeColor.copy(fog * 0.55f),
                Color.Transparent
            ),
            startY = top,
            endY = h
        ),
        topLeft = Offset(0f, top),
        size = Size(w, h - top)
    )

    // Мягкий передний слой: лёгкое покачивание от ветра («дыхание» nature / tree sway).
    val sway = sin(t * 0.50f) * (3f + s.windKmh * 0.35f).coerceAtMost(11f) * u
    val fg = if (s.art == ArtBackdrop.NIGHT) Color(0xFF0E1A33) else Color(0xFF1F3A30)
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(fg.copy(0.11f), Color.Transparent),
            center = Offset(w * 0.20f + sway, h * 0.96f),
            radius = w * 0.46f
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(fg.copy(0.09f), Color.Transparent),
            center = Offset(w * 0.84f - sway * 0.7f, h * 0.94f),
            radius = w * 0.42f
        )
    )
}

private fun DrawScope.drawRain(s: SkyState, t: Float, u: Float) {
    val w = size.width
    val h = size.height
    val pad = 60f * u
    val spanX = w + pad * 2f
    val spanY = h + pad * 2f
    val fall = (320f + s.windKmh * 11f) * u
    val driftX = s.windSign * (18f + s.windKmh * 2.5f) * u
    val slant = s.windSign * (0.10f + (s.windKmh / 55f).coerceIn(0f, 1f) * 0.65f)
    val dropColor = Color(0xFFDCEBFF)

    for (d in s.drops) {
        val y = modf(d.y0 * spanY + t * fall * d.speed, spanY) - pad
        val x = modf(d.x0 * spanX + t * driftX * d.speed, spanX) - pad
        val len = d.len * u
        drawLine(
            color = dropColor.copy(d.alpha),
            start = Offset(x, y),
            end = Offset(x + slant * len, y + len),
            strokeWidth = (1.1f + d.alpha * 1.6f) * u,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSnow(s: SkyState, t: Float, u: Float) {
    val w = size.width
    val h = size.height
    val pad = 30f * u
    val spanX = w + pad * 2f
    val spanY = h + pad * 2f
    val fall = (28f + s.windKmh * 1.2f) * u
    val drift = s.windSign * (8f + s.windKmh * 1.6f) * u
    val flakeColor = Color(0xFFF6FAFF)

    for (f in s.flakes) {
        val y = modf(f.y0 * spanY + t * fall * f.speed, spanY) - pad
        val swayX = sin(t * 1.1f * f.sway + f.phase) * (7f + s.windKmh * 0.35f) * u
        val x = modf(f.x0 * spanX + t * drift * f.speed + swayX, spanX) - pad
        drawCircle(flakeColor.copy(0.72f), f.r * u, Offset(x, y))
    }
}
