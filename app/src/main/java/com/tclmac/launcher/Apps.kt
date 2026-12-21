package com.tclmac.launcher

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

data class AppEntry(val pkg: String, val label: String, val icon: ImageBitmap)

fun loadApps(ctx: Context): List<AppEntry> {
    val pm = ctx.packageManager
    val seen = HashSet<String>()
    val out = ArrayList<AppEntry>()
    for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
        val i = Intent(Intent.ACTION_MAIN).addCategory(cat)
        for (ri in pm.queryIntentActivities(i, 0)) {
            val pkg = ri.activityInfo.packageName
            if (pkg == ctx.packageName || !seen.add(pkg)) continue
            try {
                val label = ri.loadLabel(pm).toString()
                val bmp = ri.loadIcon(pm).toBitmap(160, 160).asImageBitmap()
                out += AppEntry(pkg, label, bmp)
            } catch (_: Throwable) {
            }
        }
    }
    return out.sortedBy { it.label.lowercase() }
}

fun defaultDock(apps: List<AppEntry>): List<String> {
    val pref = listOf(
        "com.google.android.youtube.tv", "com.netflix.ninja", "com.android.vending",
        "ru.kinopoisk", "com.amediateka", "tv.okko.androidtv", "ru.more.play",
        "com.google.android.youtube", "com.android.chrome"
    )
    val have = apps.map { it.pkg }.toSet()
    val sel = pref.filter { it in have }.take(7)
    return if (sel.size >= 4) sel else sel + apps.map { it.pkg }.filter { it !in sel }.take(7 - sel.size)
}

fun launchApp(ctx: Context, pkg: String) {
    val pm = ctx.packageManager
    val i = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg) ?: return
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { ctx.startActivity(i) } catch (_: Exception) {}
}

fun openSettings(ctx: Context, action: String) {
    try {
        ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        try {
            ctx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {}
    }
}

fun requestDefaultLauncher(ctx: Context) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = ctx.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                ctx.startActivity(rm.createRequestRoleIntent(RoleManager.ROLE_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            }
        }
    } catch (_: Exception) { }
    openSettings(ctx, Settings.ACTION_HOME_SETTINGS)
}

fun isOnline(ctx: Context): Boolean = try {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val c = cm.getNetworkCapabilities(cm.activeNetwork)
    c != null && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
} catch (_: Exception) { false }

fun isWifi(ctx: Context): Boolean = try {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val c = cm.getNetworkCapabilities(cm.activeNetwork)
    c != null && c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
} catch (_: Exception) { false }

fun isEthernet(ctx: Context): Boolean = try {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val c = cm.getNetworkCapabilities(cm.activeNetwork)
    c != null && c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
} catch (_: Exception) { false }

/** Сотовая сеть (5G / 4G). На Android TV её может не быть — тогда индикатор приглушён. */
fun isCellular(ctx: Context): Boolean = try {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val c = cm.getNetworkCapabilities(cm.activeNetwork)
    c != null && c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
} catch (_: Exception) { false }

fun isVpnActive(ctx: Context): Boolean {
    return try {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val n = cm.activeNetwork ?: return false
        val c = cm.getNetworkCapabilities(n) ?: return false
        c.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    } catch (_: Exception) {
        false
    }
}

fun networkLabel(ctx: Context): String = when {
    isVpnActive(ctx) && isWifi(ctx) -> "Wi-Fi + VPN"
    isVpnActive(ctx) && isEthernet(ctx) -> "Ethernet + VPN"
    isVpnActive(ctx) -> "VPN подключён"
    isWifi(ctx) -> "Wi-Fi подключён"
    isEthernet(ctx) -> "Ethernet подключён"
    isOnline(ctx) -> "Сеть подключена"
    else -> "Нет сети"
}

fun isDefaultLauncher(ctx: Context): Boolean = try {
    val rm = ctx.getSystemService(RoleManager::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
        rm.isRoleHeld(RoleManager.ROLE_HOME)
    } else {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val r = ctx.packageManager.resolveActivity(i, 0)
        r?.activityInfo?.packageName == ctx.packageName
    }
} catch (_: Exception) { false }

