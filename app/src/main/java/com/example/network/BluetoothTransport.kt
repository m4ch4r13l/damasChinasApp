package com.example.network

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

data class BluetoothPeerDevice(
    val name: String,
    val address: String,
    val isPaired: Boolean
)

private class BluetoothStreamEndpoint(
    private val socket: BluetoothSocket,
    override val label: String
) : StreamEndpoint {
    override val inputStream: InputStream = socket.inputStream
    override val outputStream: OutputStream = socket.outputStream
    override fun close() {
        runCatching { socket.close() }
    }
}

object BluetoothPermissionHelper {
    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE
            )
        } else {
            arrayOf(
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        }
    }

    fun hasAllPermissions(context: Context): Boolean {
        return requiredPermissions().all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }
}

/**
 * Manages real Bluetooth Classic RFCOMM multiplayer: server accept loop (multi-peer),
 * paired device listing, nearby device discovery, and RFCOMM client connections.
 */
class BluetoothTransport(private val context: Context) {

    companion object {
        private const val SERVICE_NAME = "DamasChinasBT"
        val APP_UUID: UUID = UUID.fromString("8f2c4a10-6b3e-4d9a-9c71-5e2a8f4d1b63")
    }

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private var serverSocket: BluetoothServerSocket? = null
    private var acceptJob: Job? = null
    private var discoveryReceiver: BroadcastReceiver? = null

    fun isSupported(): Boolean = adapter != null

    fun isEnabled(): Boolean = adapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun getDeviceDisplayName(): String {
        if (!BluetoothPermissionHelper.hasAllPermissions(context)) return "Este dispositivo"
        return runCatching { adapter?.name }.getOrNull().orEmpty().ifBlank { "Este dispositivo" }
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothPeerDevice> {
        if (!BluetoothPermissionHelper.hasAllPermissions(context)) return emptyList()
        val btAdapter = adapter ?: return emptyList()
        return runCatching {
            btAdapter.bondedDevices.orEmpty().map { device ->
                BluetoothPeerDevice(
                    name = device.name?.takeIf { it.isNotBlank() } ?: "Dispositivo Bluetooth",
                    address = device.address,
                    isPaired = true
                )
            }.sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    fun startHostServer(
        scope: CoroutineScope,
        onClientConnected: (StreamEndpoint) -> Unit,
        onReady: (deviceName: String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopHostServer()
        if (!BluetoothPermissionHelper.hasAllPermissions(context)) {
            onError("Faltan permisos de Bluetooth.")
            return
        }
        val btAdapter = adapter
        if (btAdapter == null) {
            onError("Este dispositivo no cuenta con Bluetooth.")
            return
        }
        if (!btAdapter.isEnabled) {
            onError("Activa el Bluetooth en tu dispositivo para crear la sala.")
            return
        }

        acceptJob = scope.launch(Dispatchers.IO) {
            try {
                val srv = btAdapter.listenUsingRfcommWithServiceRecord(SERVICE_NAME, APP_UUID)
                serverSocket = srv
                onReady(getDeviceDisplayName())

                while (isActive) {
                    val socket = srv.accept()
                    val remoteName = runCatching { socket.remoteDevice?.name }.getOrNull()
                        ?: "Jugador Bluetooth"
                    onClientConnected(BluetoothStreamEndpoint(socket, remoteName))
                }
            } catch (e: Exception) {
                if (isActive && serverSocket != null) {
                    onError("No se pudo escuchar por Bluetooth: ${e.localizedMessage ?: "error de conexión"}")
                }
            }
        }
    }

    fun stopHostServer() {
        acceptJob?.cancel()
        acceptJob = null
        val srv = serverSocket
        serverSocket = null
        runCatching { srv?.close() }
    }

    @SuppressLint("MissingPermission")
    fun startScan(
        onDeviceFound: (BluetoothPeerDevice) -> Unit,
        onScanFinished: () -> Unit,
        onError: (String) -> Unit
    ) {
        stopScan()
        if (!BluetoothPermissionHelper.hasAllPermissions(context)) {
            onError("Concede los permisos de Bluetooth para buscar dispositivos.")
            return
        }
        val btAdapter = adapter
        if (btAdapter == null || !btAdapter.isEnabled) {
            onError("Activa el Bluetooth antes de buscar salas.")
            return
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                        if (device != null && device.address != null) {
                            val name = runCatching { device.name }.getOrNull()
                            if (!name.isNullOrBlank()) {
                                onDeviceFound(
                                    BluetoothPeerDevice(
                                        name = name,
                                        address = device.address,
                                        isPaired = device.bondState == BluetoothDevice.BOND_BONDED
                                    )
                                )
                            }
                        }
                    }
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                        onScanFinished()
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        discoveryReceiver = receiver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }

        runCatching {
            if (btAdapter.isDiscovering) {
                btAdapter.cancelDiscovery()
            }
            if (!btAdapter.startDiscovery()) {
                onError("No se pudo iniciar la búsqueda Bluetooth.")
                onScanFinished()
            }
        }.onFailure {
            onError("No se pudo buscar dispositivos Bluetooth.")
            onScanFinished()
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        val receiver = discoveryReceiver
        discoveryReceiver = null
        if (receiver != null) {
            runCatching { context.unregisterReceiver(receiver) }
        }
        if (BluetoothPermissionHelper.hasAllPermissions(context)) {
            runCatching {
                if (adapter?.isDiscovering == true) {
                    adapter?.cancelDiscovery()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun connectToDevice(address: String): Result<StreamEndpoint> = withContext(Dispatchers.IO) {
        runCatching {
            if (!BluetoothPermissionHelper.hasAllPermissions(context)) {
                error("Faltan permisos de Bluetooth.")
            }
            val btAdapter = adapter ?: error("Bluetooth no disponible en este equipo.")
            if (!btAdapter.isEnabled) {
                error("El Bluetooth está apagado.")
            }
            if (btAdapter.isDiscovering) {
                btAdapter.cancelDiscovery()
            }
            val device = btAdapter.getRemoteDevice(address)
            val socket = device.createRfcommSocketToServiceRecord(APP_UUID)
            socket.connect()
            val label = runCatching { device.name }.getOrNull() ?: address
            BluetoothStreamEndpoint(socket, label)
        }
    }
}
