package com.example.smarthome

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Log
import com.example.data.DeviceType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "ProtocolDiscovery"

data class DiscoveredNode(
    val id: String,
    val name: String,
    val protocol: String, // "Matter Local" | "Zigbee Local" | "Thread Local"
    val nodeAddress: String,
    val suggestedType: DeviceType,
    val suggestedRoom: String,
    val serviceType: String,
    val source: String, // "mDNS Live" | "Manual Pairing"
    val signalDbm: Int = -52
)

data class DiscoveryState(
    val isScanning: Boolean = false,
    val statusMessage: String = "Idle — tap Scan to search local Wi-Fi mDNS",
    val activeServiceTypes: List<String> = emptyList(),
    val discoveredNodes: List<DiscoveredNode> = emptyList(),
    val lastScanError: String? = null
)

class ProtocolDiscoveryManager(context: Context) {
    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = appContext.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private var multicastLock: WifiManager.MulticastLock? = null

    private val activeListeners = mutableListOf<NsdManager.DiscoveryListener>()
    private val seenKeys = mutableSetOf<String>()

    private val _state = MutableStateFlow(DiscoveryState())
    val state: StateFlow<DiscoveryState> = _state.asStateFlow()

    private val targetServices = listOf(
        "_matter._tcp." to "Matter Local",
        "_matterc._udp." to "Matter Local",
        "_hue._tcp." to "Zigbee Local"
    )

    fun startScan() {
        stopScan()
        val manager = nsdManager
        if (manager == null) {
            _state.value = DiscoveryState(
                isScanning = false,
                statusMessage = "NSD discovery service unavailable on this device.",
                lastScanError = "NsdManager unavailable"
            )
            return
        }

        seenKeys.clear()
        acquireMulticastLock()

        _state.value = DiscoveryState(
            isScanning = true,
            statusMessage = "Scanning local LAN for Matter & Zigbee bridges…",
            activeServiceTypes = targetServices.map { it.first },
            discoveredNodes = emptyList(),
            lastScanError = null
        )

        targetServices.forEach { (serviceType, protocolLabel) ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {
                    Log.d(TAG, "Started mDNS scan for $regType")
                }

                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    val key = "${serviceInfo.serviceName}|$serviceType"
                    if (!seenKeys.add(key)) return

                    resolveOrRecord(manager, serviceInfo, protocolLabel, serviceType)
                }

                override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                    Log.d(TAG, "Service lost: ${serviceInfo.serviceName}")
                }

                override fun onDiscoveryStopped(serviceType: String) {
                    Log.d(TAG, "Stopped mDNS scan for $serviceType")
                }

                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    Log.w(TAG, "Start discovery failed for $serviceType: code $errorCode")
                    _state.value = _state.value.copy(
                        lastScanError = "mDNS error $errorCode on $serviceType"
                    )
                }

                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                    Log.w(TAG, "Stop discovery failed for $serviceType: code $errorCode")
                }
            }

            try {
                manager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                activeListeners.add(listener)
            } catch (e: Exception) {
                Log.e(TAG, "Failed launching NSD discovery for $serviceType", e)
                _state.value = _state.value.copy(
                    lastScanError = e.localizedMessage ?: "Scan error on $serviceType"
                )
            }
        }
    }

    private fun resolveOrRecord(
        manager: NsdManager,
        serviceInfo: NsdServiceInfo,
        protocolLabel: String,
        serviceType: String
    ) {
        val inferredType = inferDeviceType(serviceInfo.serviceName)
        val node = DiscoveredNode(
            id = "${serviceInfo.serviceName}:$serviceType",
            name = serviceInfo.serviceName.replace("-", " ").ifBlank { "$protocolLabel Node" },
            protocol = protocolLabel,
            nodeAddress = serviceInfo.host?.hostAddress ?: "LAN mDNS",
            suggestedType = inferredType,
            suggestedRoom = if (inferredType == DeviceType.THERMOSTAT) "Living Room" else "Living Room",
            serviceType = serviceType,
            source = "mDNS Live"
        )
        appendNode(node)

        // Attempt optional resolve for richer address details on supported APIs
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            runCatching {
                manager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo?, errorCode: Int) = Unit
                    override fun onServiceResolved(info: NsdServiceInfo?) {
                        val host = info?.host?.hostAddress ?: return
                        updateNodeAddress(node.id, "$host:${info.port}")
                    }
                })
            }
        }
    }

    private fun inferDeviceType(rawName: String): DeviceType {
        val lower = rawName.lowercase()
        return when {
            "light" in lower || "lamp" in lower || "bulb" in lower || "hue" in lower -> DeviceType.LIGHT
            "thermo" in lower || "climate" in lower || "hvac" in lower -> DeviceType.THERMOSTAT
            "plug" in lower || "outlet" in lower || "switch" in lower -> DeviceType.PLUG
            "lock" in lower || "door" in lower -> DeviceType.LOCK
            "fan" in lower -> DeviceType.FAN
            "blind" in lower || "shade" in lower -> DeviceType.BLINDS
            else -> DeviceType.LIGHT
        }
    }

    private fun appendNode(node: DiscoveredNode) {
        val current = _state.value.discoveredNodes
        if (current.any { it.id == node.id }) return
        _state.value = _state.value.copy(
            discoveredNodes = current + node,
            statusMessage = "Found ${current.size + 1} local node${if (current.size == 0) "" else "s"} via mDNS"
        )
    }

    private fun updateNodeAddress(nodeId: String, address: String) {
        val updated = _state.value.discoveredNodes.map {
            if (it.id == nodeId) it.copy(nodeAddress = address) else it
        }
        _state.value = _state.value.copy(discoveredNodes = updated)
    }

    fun removeNode(nodeId: String) {
        _state.value = _state.value.copy(
            discoveredNodes = _state.value.discoveredNodes.filterNot { it.id == nodeId }
        )
    }

    fun stopScan() {
        val manager = nsdManager
        if (manager != null) {
            activeListeners.forEach { listener ->
                runCatching { manager.stopServiceDiscovery(listener) }
            }
        }
        activeListeners.clear()
        releaseMulticastLock()
        val found = _state.value.discoveredNodes.size
        _state.value = _state.value.copy(
            isScanning = false,
            statusMessage = if (found > 0) {
                "Scan complete — $found local node${if (found == 1) "" else "s"} ready to commission"
            } else {
                "No mDNS bridges responded on this LAN. Use manual Matter/Zigbee pairing below."
            }
        )
    }

    private fun acquireMulticastLock() {
        try {
            if (multicastLock == null) {
                multicastLock = wifiManager?.createMulticastLock("maya_matter_mdns")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (multicastLock?.isHeld == false) {
                multicastLock?.acquire()
            }
        } catch (e: Exception) {
            Log.w(TAG, "MulticastLock unavailable", e)
        }
    }

    private fun releaseMulticastLock() {
        try {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed releasing MulticastLock", e)
        }
    }

    fun parsePairingCode(codeOrAddress: String, protocol: String): String {
        val trimmed = codeOrAddress.trim()
        if (trimmed.isBlank()) {
            return if (protocol.startsWith("Matter")) "MT-0x${(0x4000..0x9FFF).random().toString(16).uppercase()}"
            else if (protocol.startsWith("Zigbee")) "ZB-0x${(0xA000..0xFEFF).random().toString(16).uppercase()}"
            else "TH-0x${(0x1000..0x3FFF).random().toString(16).uppercase()}"
        }
        val prefix = when {
            protocol.startsWith("Matter") -> "MT-"
            protocol.startsWith("Zigbee") -> "ZB-"
            else -> "TH-"
        }
        return if (trimmed.startsWith("MT-") || trimmed.startsWith("ZB-") || trimmed.startsWith("TH-") || trimmed.startsWith("0x")) {
            trimmed.uppercase()
        } else {
            prefix + trimmed.take(12).uppercase()
        }
    }

    fun release() {
        stopScan()
    }
}
