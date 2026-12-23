package com.tclmac.launcher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("mac", Context.MODE_PRIVATE)

    var wallpaper by mutableStateOf(sp.getInt("wall", 0))
        private set
    var dockSize by mutableStateOf(sp.getInt("dockSize", 64))
        private set
    var magnify by mutableStateOf(sp.getBoolean("magnify", true))
        private set
    var glass by mutableStateOf(sp.getFloat("glass", 0.18f))
        private set
    var clock24 by mutableStateOf(sp.getBoolean("clock24", true))
        private set
    var widget by mutableStateOf(sp.getBoolean("widget", true))
        private set
    var dock by mutableStateOf<List<String>?>(sp.getString("dock", null)?.split(",")?.filter { it.isNotBlank() })
        private set
    var showWifi by mutableStateOf(sp.getBoolean("showWifi", true))
        private set
    var showVpn by mutableStateOf(sp.getBoolean("showVpn", true))
        private set
    var showCell by mutableStateOf(sp.getBoolean("showCell", true))
        private set
    // Элементы верхней капсулы и быстрых карточек (включить/выключить можно в настройках)
    var showClock by mutableStateOf(sp.getBoolean("showClock", true))
        private set
    var showDate by mutableStateOf(sp.getBoolean("showDate", true))
        private set
    var showQuickCard by mutableStateOf(sp.getBoolean("showQuickCard", true))
        private set
    var showNetCard by mutableStateOf(sp.getBoolean("showNetCard", true))
        private set
    var accent by mutableStateOf(sp.getInt("accent", 0))
        private set
    var recents by mutableStateOf(sp.getString("recents", "")!!.split(",").filter { it.isNotBlank() })
        private set
    var liveSky by mutableStateOf(sp.getBoolean("liveSky", true))
        private set
    var weatherEnabled by mutableStateOf(sp.getBoolean("weatherEnabled", true))
        private set
    var lens by mutableStateOf(sp.getBoolean("lens", false))
        private set

    fun saveWallpaper(v: Int) { wallpaper = v; sp.edit().putInt("wall", v).apply() }
    fun saveDockSize(v: Int) { dockSize = v; sp.edit().putInt("dockSize", v).apply() }
    fun saveMagnify(v: Boolean) { magnify = v; sp.edit().putBoolean("magnify", v).apply() }
    fun saveGlass(v: Float) { glass = v; sp.edit().putFloat("glass", v).apply() }
    fun saveClock24(v: Boolean) { clock24 = v; sp.edit().putBoolean("clock24", v).apply() }
    fun saveWidget(v: Boolean) { widget = v; sp.edit().putBoolean("widget", v).apply() }
    fun saveDock(v: List<String>?) {
        dock = v
        val e = sp.edit()
        if (v == null) e.remove("dock") else e.putString("dock", v.joinToString(","))
        e.apply()
    }
    fun saveShowWifi(v: Boolean) { showWifi = v; sp.edit().putBoolean("showWifi", v).apply() }
    fun saveShowVpn(v: Boolean) { showVpn = v; sp.edit().putBoolean("showVpn", v).apply() }
    fun saveShowCell(v: Boolean) { showCell = v; sp.edit().putBoolean("showCell", v).apply() }
    fun saveShowClock(v: Boolean) { showClock = v; sp.edit().putBoolean("showClock", v).apply() }
    fun saveShowDate(v: Boolean) { showDate = v; sp.edit().putBoolean("showDate", v).apply() }
    fun saveShowQuickCard(v: Boolean) { showQuickCard = v; sp.edit().putBoolean("showQuickCard", v).apply() }
    fun saveShowNetCard(v: Boolean) { showNetCard = v; sp.edit().putBoolean("showNetCard", v).apply() }
    fun saveAccent(v: Int) { accent = v; sp.edit().putInt("accent", v).apply() }
    fun saveLiveSky(v: Boolean) { liveSky = v; sp.edit().putBoolean("liveSky", v).apply() }
    fun saveWeatherEnabled(v: Boolean) { weatherEnabled = v; sp.edit().putBoolean("weatherEnabled", v).apply() }
    fun saveLens(v: Boolean) { lens = v; sp.edit().putBoolean("lens", v).apply() }
    fun pushRecent(pkg: String) {
        val list = (listOf(pkg) + recents.filter { it != pkg }).take(10)
        recents = list
        sp.edit().putString("recents", list.joinToString(",")).apply()
    }
    fun clearRecents() { recents = emptyList(); sp.edit().remove("recents").apply() }
}
