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
}
