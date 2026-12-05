package com.lamontlabs.recaster.duel

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import java.security.SecureRandom
import java.util.Locale

/** Anonymous DNS-SD lobby listing. No profile, wand identifier, or private invite is advertised. */
@Suppress("DEPRECATION")
internal class NearbyDuelDirectory(context: Context) : AutoCloseable {
    private val app = context.applicationContext
    private val manager = app.getSystemService(NsdManager::class.java)
    private val wifi = app.getSystemService(WifiManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var registration: NsdManager.RegistrationListener? = null
    private var listener: NsdManager.DiscoveryListener? = null
    private var lock: WifiManager.MulticastLock? = null
    private var entries = linkedSetOf<String>()

    fun advertise(lobbyPort: Int, changed: (String?) -> Unit) {
        stopAdvertising()
        val nsd = manager ?: run { changed(null); return }
        require(lobbyPort in 1..65535)
        val info = NsdServiceInfo().apply {
            serviceName = String.format(Locale.ROOT, "ReCaster-%06X", SecureRandom().nextInt(0x1000000))
            serviceType = SERVICE
            setPort(lobbyPort)
        }
        val callback = object : NsdManager.RegistrationListener {
            override fun onRegistrationFailed(service: NsdServiceInfo, error: Int) { main.post {
                if (registration === this) { registration = null; changed(null) }
            } }
            override fun onServiceRegistered(service: NsdServiceInfo) { main.post {
                if (registration === this) changed(publicLabel(service.serviceName))
                else runCatching { nsd.unregisterService(this) }
            } }
            override fun onUnregistrationFailed(service: NsdServiceInfo, error: Int) = Unit
            override fun onServiceUnregistered(service: NsdServiceInfo) = Unit
        }
        registration = callback
        if (runCatching { nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, callback) }.isFailure) {
            registration = null
            changed(null)
        }
    }

    fun browse(changed: (List<String>?, Boolean) -> Unit) {
        stopBrowsing()
        val nsd = manager ?: run { changed(null, false); return }
        lock = runCatching { wifi?.createMulticastLock("recaster-duel-lobby")?.apply {
            setReferenceCounted(false)
            acquire()
        } }.getOrNull()
        val callback = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(type: String) { main.post { if (listener === this) changed(emptyList(), true) } }
            override fun onDiscoveryStopped(type: String) { main.post { if (listener === this) {
                stopBrowsing()
                changed(emptyList(), false)
            } } }
            override fun onStartDiscoveryFailed(type: String, code: Int) = failed()
            override fun onStopDiscoveryFailed(type: String, code: Int) = failed()
            private fun failed() { main.post {
                if (listener === this) { stopBrowsing(); changed(null, false) }
            } }
            override fun onServiceFound(service: NsdServiceInfo) { main.post {
                if (listener === this && service.serviceType.trimEnd('.') == SERVICE.trimEnd('.') && entries.size < 24) {
                    publicLabel(service.serviceName)?.let { if (entries.add(it)) changed(entries.sorted(), true) }
                }
            } }
            override fun onServiceLost(service: NsdServiceInfo) { main.post {
                if (listener === this) publicLabel(service.serviceName)?.let {
                    if (entries.remove(it)) changed(entries.sorted(), true)
                }
            } }
        }
        listener = callback
        if (runCatching { nsd.discoverServices(SERVICE, NsdManager.PROTOCOL_DNS_SD, callback) }.isFailure) {
            stopBrowsing()
            changed(null, false)
        }
    }

    fun stopAdvertising() {
        val callback = registration ?: return
        registration = null
        runCatching { manager?.unregisterService(callback) }
    }

    fun stopBrowsing() {
        val callback = listener
        listener = null
        entries.clear()
        if (callback != null) runCatching { manager?.stopServiceDiscovery(callback) }
        lock?.let { runCatching { if (it.isHeld) it.release() } }
        lock = null
    }

    override fun close() { stopAdvertising(); stopBrowsing() }

    companion object {
        private const val SERVICE = "_recaster-duel._tcp."
        // Allow Android's local duplicate-name suffix; reject every unbounded or unexpected label.
        private val NAME = Regex("ReCaster-[0-9A-F]{6}( \\([2-9][0-9]?\\))?")
        internal fun publicLabel(name: String) = name.takeIf(NAME::matches)
    }
}
