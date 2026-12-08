package com.example.adb

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.example.data.model.DiscoveredTv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

/**
 * Discovers Android TV / Google TV devices on local Wi-Fi using:
 * 1) Android NsdManager (mDNS) for _adb._tcp., _adb-tls-connect._tcp., and _adb-tls-pairing._tcp.
 * 2) Fast parallel subnet scan across port 5555 (200ms timeout) as fallback.
 */
class TvNetworkDiscovery(private val context: Context) {

    fun isWifiConnected(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        }.getOrDefault(getLocalIpv4Address() != null)
    }

    fun discoverViaMdns(): Flow<DiscoveredTv> = callbackFlow {
        val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val multicastLock = runCatching {
            wifiManager?.createMulticastLock("mytv_mdns_lock")?.apply {
                setReferenceCounted(true)
                acquire()
            }
        }.getOrNull()

        val listeners = mutableListOf<NsdManager.DiscoveryListener>()
        val serviceTypes = listOf("_adb._tcp.", "_adb-tls-connect._tcp.", "_adb-tls-pairing._tcp.")

        if (nsdManager != null) {
            for (serviceType in serviceTypes) {
                val listener = object : NsdManager.DiscoveryListener {
                    override fun onDiscoveryStarted(regType: String) = Unit
                    override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                    override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                    override fun onDiscoveryStopped(serviceType: String) = Unit
                    override fun onServiceLost(serviceInfo: NsdServiceInfo) = Unit

                    override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                        @Suppress("DEPRECATION")
                        runCatching {
                            nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                                override fun onServiceResolved(resolved: NsdServiceInfo) {
                                    @Suppress("DEPRECATION")
                                    val hostIp = resolved.host?.hostAddress ?: return
                                    val port = resolved.port.takeIf { it > 0 } ?: 5555
                                    val isTls = serviceType.contains("tls")
                                    val source = when {
                                        serviceType.contains("pairing") -> "Android 11+ Pairing Port"
                                        isTls -> "Android 11+ Wireless ADB"
                                        else -> "mDNS ADB"
                                    }
                                    trySend(
                                        DiscoveredTv(
                                            ipAddress = hostIp,
                                            port = port,
                                            name = resolved.serviceName.ifBlank { "Android TV ($hostIp)" },
                                            discoverySource = source,
                                            isTls = isTls
                                        )
                                    )
                                }
                            })
                        }
                    }
                }
                runCatching {
                    nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                    listeners.add(listener)
                }
            }
        }

        awaitClose {
            listeners.forEach { listener ->
                runCatching { nsdManager?.stopServiceDiscovery(listener) }
            }
            runCatching {
                if (multicastLock?.isHeld == true) multicastLock.release()
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun scanLocalSubnet(
        port: Int = 5555,
        onFound: (DiscoveredTv) -> Unit
    ): String? = withContext(Dispatchers.IO) {
        val localIp = getLocalIpv4Address() ?: return@withContext null
        val prefix = localIp.substringBeforeLast(".")
        val semaphore = Semaphore(48)

        coroutineScope {
            (1..254).map { hostOctet ->
                async {
                    val candidateIp = "$prefix.$hostOctet"
                    if (candidateIp == localIp) return@async
                    semaphore.withPermit {
                        if (isPortOpen(candidateIp, port, 200)) {
                            onFound(
                                DiscoveredTv(
                                    ipAddress = candidateIp,
                                    port = port,
                                    name = "Android TV ($candidateIp)",
                                    discoverySource = "Wi-Fi Subnet Scan",
                                    isTls = false
                                )
                            )
                        }
                    }
                }
            }.awaitAll()
        }
        "$prefix.0/24"
    }

    fun getLocalIpv4Address(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (ni in interfaces) {
                if (!ni.isUp || ni.isLoopback) continue
                for (addr in ni.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        return addr.hostAddress
                    }
                }
            }
            null
        }.getOrNull()
    }

    private fun isPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }
}
