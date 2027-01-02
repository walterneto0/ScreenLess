package com.screenless

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Neither its name nor its address is read: only whether it has a password. */
class WifiReader(context: Context) {
    private val connections = context.getSystemService(ConnectivityManager::class.java)

    /** null: not on Wi-Fi. */
    @Suppress("DEPRECATION") // allNetworks: mobile data may be the active one while Wi-Fi is also on
    fun now(): Wifi? {
        val (network, can) = connections.allNetworks.firstNotNullOfOrNull { network ->
            connections.getNetworkCapabilities(network)?.takeIf {
                it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && it.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            }?.let { network to it }
        } ?: return null
        return Wifi(network.networkHandle, can.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) || open(can))
    }

    /** Android 11 does not tell: there, only the person's answer counts. */
    private fun open(can: NetworkCapabilities) = Build.VERSION.SDK_INT >= 31 &&
        (can.transportInfo as? WifiInfo)?.currentSecurityType in setOf(WifiInfo.SECURITY_TYPE_OPEN, WifiInfo.SECURITY_TYPE_OWE)
}

/** How far the person went in the restart step. Only in memory: leaving the screen keeps it, closing the app asks again. */
object RestartProgress {
    /** The reason was read. */
    var read by mutableStateOf(false)
    var started by mutableStateOf(false)
    /** Xiaomi's extra option: an app cannot read it, so the person's word counts. */
    var security by mutableStateOf(false)
    var trust by mutableStateOf<Trust?>(null)
}
