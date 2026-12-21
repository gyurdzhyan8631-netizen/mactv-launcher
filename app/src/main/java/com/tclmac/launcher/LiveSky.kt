package com.tclmac.launcher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

data class GeoPoint(val lat: Double, val lon: Double)

data class SkyWeather(
    val code: Int,
    val isDay: Boolean,
    val fetchedAt: Long,
    val lat: Double,
    val lon: Double
)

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
                val url = URL(
                    "https://api.open-meteo.com/v1/forecast?latitude=${point.lat}&longitude=${point.lon}&current=weather_code,is_day&timezone=auto"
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
                    val w = SkyWeather(
                        code = cur.optInt("weather_code", -1),
                        isDay = cur.optInt("is_day", 1) == 1,
                        fetchedAt = System.currentTimeMillis(),
                        lat = point.lat,
                        lon = point.lon
                    )
                    cached = w
                    w
                } finally {
                    conn.disconnect()
                }
            }.getOrNull() ?: cached
        }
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

@Composable
fun LiveSkyWallpaper(prefs: Prefs, modifier: Modifier = Modifier.fillMaxSize()) {
    val ctx = LocalContext.current
    var point by remember { mutableStateOf<GeoPoint?>(null) }
    var weather by remember { mutableStateOf<SkyWeather?>(null) }
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        point = LiveSkyRepo.lastKnownPoint(ctx)
    }

    // Refresh weather periodically; also reacts when location becomes available.
    LaunchedEffect(prefs.weatherEnabled, point?.lat, point?.lon) {
        while (true) {
            val p = point ?: LiveSkyRepo.lastKnownPoint(ctx)?.also { point = it }
            if (prefs.weatherEnabled && p != null) {
                weather = LiveSkyRepo.getWeather(ctx, p)
            } else if (!prefs.weatherEnabled) {
                weather = null
            }
            delay(10 * 60 * 1000L)
        }
    }

    // Tick for sun-position transitions (sunrise/sunset) without network.
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            tick = System.currentTimeMillis()
            if (point == null) point = LiveSkyRepo.lastKnownPoint(ctx)
        }
    }

    val scene = remember(prefs.weatherEnabled, weather, point, tick) {
        LiveSkyRepo.resolveScene(point, if (prefs.weatherEnabled) weather else null, tick)
    }

    val transition = rememberInfiniteTransition(label = "skyMotion")
    val drift by transition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    val zoom by transition.animateFloat(
        initialValue = 1.02f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Reverse),
        label = "zoom"
    )
    val hazeAlpha by transition.animateFloat(
        initialValue = 0.04f,
        targetValue = 0.10f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "haze"
    )

    Crossfade(targetState = scene, animationSpec = tween(1200), label = "sceneFade", modifier = modifier) { s ->
        Box(Modifier.fillMaxSize()) {
            SkySceneImage(
                scene = s,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = drift
                    }
            )
            // Subtle moving haze to make scene feel alive; cheap (no bitmap work).
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val x = w * (0.30f + drift / 180f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = hazeAlpha), Color.Transparent),
                        center = Offset(x, h * 0.28f),
                        radius = w * 0.55f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFB3E5FC).copy(alpha = hazeAlpha * 0.7f), Color.Transparent),
                        center = Offset(w - x, h * 0.72f),
                        radius = w * 0.45f
                    )
                )
            }
            // Soft vignette for readability of UI over bright scenes.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(0.10f), Color.Transparent, Color.Black.copy(0.18f))
                        )
                    )
            )
        }
    }
}

@Composable
private fun SkySceneImage(scene: SkyScene, modifier: Modifier = Modifier) {
    val resId = sceneDrawableId(scene.key)
    if (resId != 0) {
        Image(
            painter = painterResource(resId),
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        // Fallback if Agent 1 hasn't added drawables yet.
        val wallIndex = when (scene) {
            SkyScene.CITY_DAY -> 3
            SkyScene.CITY_NIGHT -> 0
            SkyScene.FOREST -> 4
            SkyScene.RAIN -> 2
            SkyScene.SNOW -> 1
        }
        Wallpaper(wallIndex, modifier)
    }
}

@Composable
private fun sceneDrawableId(key: String): Int {
    val ctx = LocalContext.current
    return remember(key) {
        ctx.resources.getIdentifier("wall_$key", "drawable", ctx.packageName)
    }
}

