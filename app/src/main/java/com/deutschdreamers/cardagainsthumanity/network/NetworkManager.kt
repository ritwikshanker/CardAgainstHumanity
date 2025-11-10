package com.deutschdreamers.cardagainsthumanity.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket

class NetworkManager(private val context: Context) {

    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val serviceType = "_cah-game._tcp."
    private val serviceName = "CardAgainstHumanity"

    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    private val _discoveredServices = MutableStateFlow<List<NsdServiceInfo>>(emptyList())
    val discoveredServices: StateFlow<List<NsdServiceInfo>> = _discoveredServices

    private val _gameEvents = MutableSharedFlow<GameEvent>()
    val gameEvents: SharedFlow<GameEvent> = _gameEvents

    private val networkScope = CoroutineScope(Job() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private val connectedClients = mutableListOf<Socket>()

    fun startBroadcasting() {
        networkScope.launch {
            serverSocket = ServerSocket(0) // 0 means a random available port
            val port = serverSocket!!.localPort

            registrationListener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
                    Log.d("NetworkManager", "Service registered: ${serviceInfo.serviceName}")
                }

                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    Log.e("NetworkManager", "Service registration failed: $errorCode")
                }

                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {
                    Log.d("NetworkManager", "Service unregistered: ${serviceInfo.serviceName}")
                }

                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            }

            val serviceInfo = NsdServiceInfo().apply {
                this.serviceName = this@NetworkManager.serviceName
                this.serviceType = this@NetworkManager.serviceType
                this.port = port
            }
            nsdManager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, registrationListener)

            // Start listening for clients
            try {
                while (true) {
                    val client = serverSocket!!.accept()
                    connectedClients.add(client)
                    listenForEvents(client)
                }
            } catch (e: Exception) {
                Log.e("NetworkManager", "Server error", e)
            }
        }
    }

    fun startDiscovery() {
        discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}
            override fun onServiceFound(service: NsdServiceInfo) {
                nsdManager.resolveService(service, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        val currentServices = _discoveredServices.value.toMutableList()
                        if (!currentServices.any { it.host == serviceInfo.host && it.port == serviceInfo.port }) {
                            currentServices.add(serviceInfo)
                            _discoveredServices.value = currentServices
                        }
                    }
                })
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                val currentServices = _discoveredServices.value.toMutableList()
                currentServices.removeAll { it.host == service.host && it.port == service.port }
                _discoveredServices.value = currentServices
            }

            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }
        nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
    }

    fun connectToService(serviceInfo: NsdServiceInfo) {
        networkScope.launch {
            try {
                clientSocket = Socket(serviceInfo.host, serviceInfo.port)
                listenForEvents(clientSocket!!)
            } catch (e: Exception) {
                Log.e("NetworkManager", "Error connecting to service", e)
            }
        }
    }

    private fun listenForEvents(socket: Socket) {
        networkScope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                while (true) {
                    val eventJson = reader.readLine() ?: break
                    val event = Json.decodeFromString<GameEvent>(eventJson)
                    _gameEvents.emit(event)
                }
            } catch (e: Exception) {
                Log.e("NetworkManager", "Error listening for events", e)
            }
        }
    }

    fun sendEvent(event: GameEvent) {
        networkScope.launch {
            val eventJson = Json.encodeToString(event)
            if (clientSocket != null) { // We are a client
                withContext(Dispatchers.IO) {
                    PrintWriter(clientSocket!!.getOutputStream(), true).println(eventJson)
                }
            } else { // We are the host
                connectedClients.forEach {
                    withContext(Dispatchers.IO) {
                        PrintWriter(it.getOutputStream(), true).println(eventJson)
                    }
                }
            }
        }
    }

    fun stop() {
        registrationListener?.let { nsdManager.unregisterService(it) }
        discoveryListener?.let { nsdManager.stopServiceDiscovery(it) }
        serverSocket?.close()
        clientSocket?.close()
        connectedClients.forEach { it.close() }
    }
}
