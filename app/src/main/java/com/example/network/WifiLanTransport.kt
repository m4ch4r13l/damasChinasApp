package com.example.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket

data class DiscoveredWifiRoom(
    val serviceName: String,
    val hostAddress: String,
    val port: Int
)

private class TcpStreamEndpoint(
    private val socket: Socket,
    override val label: String
) : StreamEndpoint {
    override val inputStream: InputStream = socket.getInputStream()
    override val outputStream: OutputStream = socket.getOutputStream()
    override fun close() {
        runCatching { socket.close() }
    }
}

/**
 * Manages real on-device TCP ServerSocket hosting, client Socket connections, local IPv4
 * detection (for Wi-Fi & Mobile Hotspot), and Android NSD (mDNS) room auto-discovery.
 */
class WifiLanTransport(private val context: Context) {

    companion object {
        const val DEFAULT_PORT = 45678
        const val SERVICE_TYPE = "_damaschinas._tcp."
    }

    private val nsdManager: NsdManager? =
        context.getSystemService(Context.NSD_SERVICE) as? NsdManager

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    fun getLocalIpAddresses(): List<String> {
        val preferred = mutableListOf<String>()
        val secondary = mutableListOf<String>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                val name = iface.name.lowercase()
                val isWifiOrHotspot = name.startsWith("wlan") ||
                    name.startsWith("ap") ||
                    name.startsWith("swlan") ||
                    name.startsWith("softap") ||
                    name.startsWith("eth")
                for (addr in iface.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (isWifiOrHotspot) preferred.add(ip) else secondary.add(ip)
                    }
                }
            }
        }
        return (preferred + secondary).distinct()
    }

    fun startServer(
        scope: CoroutineScope,
        hostName: String,
        preferredPort: Int = DEFAULT_PORT,
        onClientConnected: (StreamEndpoint) -> Unit,
        onServerStarted: (ip: String, port: Int) -> Unit,
        onError: (String) -> Unit
    ) {
        stopServer()
        acceptJob = scope.launch(Dispatchers.IO) {
            try {
                val socket = try {
                    ServerSocket(preferredPort)
                } catch (_: Exception) {
                    ServerSocket(0)
                }
                serverSocket = socket
                val boundPort = socket.localPort
                val detectedIp = getLocalIpAddresses().firstOrNull() ?: "127.0.0.1"

                registerNsdService(hostName = hostName, port = boundPort)
                onServerStarted(detectedIp, boundPort)

                while (isActive && !socket.isClosed) {
                    val clientSocket = socket.accept()
                    clientSocket.tcpNoDelay = true
                    val remoteLabel = clientSocket.inetAddress?.hostAddress ?: "Cliente Wi-Fi"
                    onClientConnected(TcpStreamEndpoint(clientSocket, remoteLabel))
                }
            } catch (e: Exception) {
                if (isActive && serverSocket?.isClosed != true) {
                    onError("Error al iniciar servidor Wi-Fi: ${e.localizedMessage ?: "puerto no disponible"}")
                }
            }
        }
    }

    suspend fun connectToServer(
        hostIp: String,
        port: Int,
        timeoutMs: Int = 6000
    ): Result<StreamEndpoint> = withContext(Dispatchers.IO) {
        runCatching {
            val socket = Socket()
            socket.tcpNoDelay = true
            socket.connect(InetSocketAddress(hostIp.trim(), port), timeoutMs)
            TcpStreamEndpoint(socket, "$hostIp:$port")
        }
    }

    fun startDiscovery(
        onRoomsUpdated: (List<DiscoveredWifiRoom>) -> Unit,
        onError: (String) -> Unit
    ) {
        stopDiscovery()
        val manager = nsdManager ?: run {
            onError("Descubrimiento automático NSD no disponible en este dispositivo.")
            return
        }
        val discovered = LinkedHashMap<String, DiscoveredWifiRoom>()

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!serviceInfo.serviceType.contains("damaschinas")) return
                @Suppress("DEPRECATION")
                manager.resolveService(
                    serviceInfo,
                    object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            @Suppress("DEPRECATION")
                            val host = resolved.host?.hostAddress ?: return
                            val port = resolved.port
                            if (port <= 0) return
                            val key = "$host:$port"
                            synchronized(discovered) {
                                discovered[key] = DiscoveredWifiRoom(
                                    serviceName = resolved.serviceName.removePrefix("DamasChinas-"),
                                    hostAddress = host,
                                    port = port
                                )
                                onRoomsUpdated(discovered.values.toList())
                            }
                        }
                    }
                )
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                synchronized(discovered) {
                    val cleanName = serviceInfo.serviceName.removePrefix("DamasChinas-")
                    discovered.entries.removeAll { it.value.serviceName == cleanName }
                    onRoomsUpdated(discovered.values.toList())
                }
            }

            override fun onDiscoveryStopped(serviceType: String) = Unit

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { manager.stopServiceDiscovery(this) }
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { manager.stopServiceDiscovery(this) }
            }
        }
        discoveryListener = listener
        runCatching {
            manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    fun stopDiscovery() {
        val listener = discoveryListener ?: return
        discoveryListener = null
        runCatching { nsdManager?.stopServiceDiscovery(listener) }
    }

    fun stopServer() {
        acceptJob?.cancel()
        acceptJob = null
        unregisterNsdService()
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun registerNsdService(hostName: String, port: Int) {
        val manager = nsdManager ?: return
        unregisterNsdService()
        val safeName = hostName.replace(Regex("[^A-Za-z0-9 _-]"), "").take(16).ifBlank { "Mesa" }
        val info = NsdServiceInfo().apply {
            serviceName = "DamasChinas-$safeName"
            serviceType = SERVICE_TYPE
            setPort(port)
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
        }
        registrationListener = listener
        runCatching {
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsdService() {
        val listener = registrationListener ?: return
        registrationListener = null
        runCatching { nsdManager?.unregisterService(listener) }
    }
}
