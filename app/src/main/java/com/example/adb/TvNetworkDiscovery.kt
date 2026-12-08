package com.example.adb

import android.content.Context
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
 * 1) Android NsdManager (mDNS) for _adb._tcp. and _adb-tls-connect._tcp.
 * 2) Fast parallel subnet scan across port 5555 (200ms timeout) as fallback.
 */
class TvNetworkDiscovery(private val context: Context) {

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
        val serviceTypes = listOf("_adb._tcp.", "_adb-tls-connect._tcp.")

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
                                    trySend(
                                        DiscoveredTv(
                                            ipAddress = hostIp,
                                            port = port,
                                            name = resolved.serviceName.ifBlank { "Android TV ($hostIp)" },
                                            discoverySource = if (isTls) "mDNS Wireless Debugging" else "mDNS ADB",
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

    /**
     * Scans local /24 subnet on TCP port 5555 with 200ms timeout to catch TVs that don't broadcast mDNS.
     */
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
