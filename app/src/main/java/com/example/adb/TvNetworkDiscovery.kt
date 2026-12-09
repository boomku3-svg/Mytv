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
 * Discovers Android TV / Google TV devices on local Wi-Fi, Ethernet, OR Phone Hotspot using:
 * 1) Android NsdManager (mDNS) for _adb._tcp., _adb-tls-connect._tcp., and _adb-tls-pairing._tcp.
 * 2) Fast parallel subnet scan across all active LAN/Hotspot /24 interfaces on port 5555.
 */
class TvNetworkDiscovery(private val context: Context) {

    /**
     * Returns true when the phone has a usable local network for reaching a TV:
     * Wi-Fi, Ethernet, OR an active Phone Hotspot (ap0 / wlan / swlan / softap / rndis)
     * even when cellular mobile data is the primary active internet transport.
     */
    fun isWifiConnected(): Boolean {
        val cmWifiOrEth = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val active = cm.activeNetwork
            val activeCaps = active?.let { cm.getNetworkCapabilities(it) }
            if (activeCaps != null &&
                (activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
            ) {
                true
            } else {
                cm.allNetworks.any { net ->
                    val c = cm.getNetworkCapabilities(net)
                    c != null && (c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
                }
            }
        }.getOrDefault(false)
        if (cmWifiOrEth) return true
        return getAllLocalLanIpv4Addresses().isNotEmpty()
    }

    fun getConnectionLabel(): String {
        val lanIps = getAllLocalLanIpv4Addresses()
        val ip = lanIps.firstOrNull() ?: return "No Wi-Fi / Hotspot"
        val isHotspotOnly = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val activeCaps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
            activeCaps != null &&
                !activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                !activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        }.getOrDefault(false)
        return if (isHotspotOnly) "$ip (Hotspot)" else ip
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
        val localIps = getAllLocalLanIpv4Addresses()
        if (localIps.isEmpty()) return@withContext null

        val scannedPrefixes = mutableListOf<String>()
        val semaphore = Semaphore(48)

        for (localIp in localIps.take(2)) {
            val prefix = localIp.substringBeforeLast(".")
            if (prefix in scannedPrefixes) continue
            scannedPrefixes.add(prefix)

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
                                        discoverySource = "Wi-Fi / Hotspot Scan",
                                        isTls = false
                                    )
                                )
                            }
                        }
                    }
                }.awaitAll()
            }
        }
        scannedPrefixes.joinToString(", ") { "$it.0/24" }
    }

    fun getLocalIpv4Address(): String? = getAllLocalLanIpv4Addresses().firstOrNull()

    fun getAllLocalLanIpv4Addresses(): List<String> {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            val prioritized = mutableListOf<Pair<Int, String>>()
            for (ni in interfaces) {
                if (!ni.isUp || ni.isLoopback) continue
                val name = ni.name.lowercase()
                // Skip cellular carrier & VPN tunnel interfaces so we only scan LAN/Wi-Fi/Hotspot
                if (name.startsWith("rmnet") || name.startsWith("ccmni") ||
                    name.startsWith("tun") || name.startsWith("ppp") || name.startsWith("v4-rmnet")
                ) continue

                val priority = when {
                    name.startsWith("wlan") -> 1
                    name.startsWith("ap") || name.startsWith("swlan") || name.startsWith("softap") -> 2
                    name.startsWith("eth") -> 3
                    name.startsWith("rndis") || name.startsWith("usb") -> 4
                    else -> 5
                }
                for (addr in ni.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        addr.hostAddress?.let { prioritized.add(priority to it) }
                    }
                }
            }
            prioritized.sortedBy { it.first }.map { it.second }.distinct()
        }.getOrDefault(emptyList())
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

    /**
     * Sends a standard 102-byte IEEE 802.3 Wake-on-LAN (WoL) Magic Packet (6x 0xFF + 16x 6-byte MAC)
     * over UDP port 9 and port 7 to wake a sleeping Android TV / Sony Bravia / Mi TV over LAN/Wi-Fi.
     */
    suspend fun sendWakeOnLanMagicPacket(
        macAddress: String,
        targetIpOrBroadcast: String = "255.255.255.255"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanHex = macAddress.trim().replace(":", "").replace("-", "").replace(".", "")
            require(cleanHex.length == 12 && cleanHex.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
                "Invalid MAC address format ($macAddress). Expected AA:BB:CC:DD:EE:FF"
            }
            val macBytes = ByteArray(6) { i ->
                cleanHex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
            val magicPacket = ByteArray(6 + 16 * 6)
            for (i in 0 until 6) {
                magicPacket[i] = 0xFF.toByte()
            }
            for (rep in 0 until 16) {
                System.arraycopy(macBytes, 0, magicPacket, 6 + rep * 6, 6)
            }

            val targets = buildSet {
                add("255.255.255.255")
                if (targetIpOrBroadcast.isNotBlank()) {
                    add(targetIpOrBroadcast)
                    val prefix = targetIpOrBroadcast.substringBeforeLast(".", "")
                    if (prefix.count { it == '.' } == 2) {
                        add("$prefix.255")
                    }
                }
            }

            java.net.DatagramSocket().use { socket ->
                socket.broadcast = true
                for (host in targets) {
                    val addr = java.net.InetAddress.getByName(host)
                    for (port in listOf(9, 7)) {
                        val packet = java.net.DatagramPacket(magicPacket, magicPacket.size, addr, port)
                        socket.send(packet)
                    }
                }
            }
            "Sent 102-byte Wake-on-LAN Magic Packet to $macAddress (${targets.joinToString()})"
        }
    }

    /**
     * Probes common ADB and Android 11–14 dynamic wireless debugging ports on a target TV IP.
     */
    suspend fun scanTvOpenAdbPort(
        ipAddress: String,
        extraPorts: List<Int> = emptyList()
    ): Int? = withContext(Dispatchers.IO) {
        val primaryCandidates = (listOf(5555, 5556, 5554, 62001) + extraPorts).distinct()
        for (port in primaryCandidates) {
            if (isPortOpen(ipAddress, port, 220)) return@withContext port
        }
        null
    }

    /**
     * Generates the official Android 11–14 Wireless Debugging QR pairing payload string:
     * WIFI:T:ADB;S:<serviceName>;P:<6digitOrPassword>;;
     */
    fun buildWirelessPairingQrPayload(
        serviceName: String = "studio-mytv",
        pairingCode: String
    ): String {
        val safeCode = pairingCode.trim().ifBlank { "000000" }
        return "WIFI:T:ADB;S:$serviceName;P:$safeCode;;"
    }
}
