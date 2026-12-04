package com.lamontlabs.recaster

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.PersistableBundle
import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.duel.DuelInvite
import com.lamontlabs.recaster.duel.NearbyDuelDirectory
import com.lamontlabs.recaster.duel.DuelSide
import com.lamontlabs.recaster.duel.WifiDuelController
import com.lamontlabs.recaster.duel.WifiPhase
import com.lamontlabs.recaster.duel.sameWifiSubnet
import com.lamontlabs.recaster.duel.duelSpellPool
import com.lamontlabs.recaster.spell.SpellCatalog
import java.net.Inet4Address
import kotlinx.coroutines.delay

internal data class LocalWifi(val network: Network, val ip: Inet4Address, val prefix: Int)

@Suppress("DEPRECATION")
internal fun localWifi(context: Context): LocalWifi? {
    val manager = context.getSystemService(ConnectivityManager::class.java) ?: return null
    val active = manager.activeNetwork
    val candidates = listOfNotNull(active) + manager.allNetworks.filter { it != active }
    return candidates.firstNotNullOfOrNull { network ->
        val capabilities = manager.getNetworkCapabilities(network) ?: return@firstNotNullOfOrNull null
        if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return@firstNotNullOfOrNull null
        val interfaceAddress = manager.getLinkProperties(network)?.linkAddresses?.firstOrNull {
            it.address is Inet4Address && it.address.isSiteLocalAddress && it.prefixLength in 8..30
        } ?: return@firstNotNullOfOrNull null
        LocalWifi(network, interfaceAddress.address as Inet4Address, interfaceAddress.prefixLength)
    }
}

@Composable
internal fun WifiDuelScreen(
    controller: WifiDuelController, wandReady: Boolean, observed: Collection<String>,
    onDevices: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier,
    hostSpellbook: Collection<String>? = null
) {
    val context = LocalContext.current
    val state = controller.view
    var inviteInput by remember { mutableStateOf("") }
    var joining by rememberSaveable { mutableStateOf(false) }
    var localMessage by remember { mutableStateOf("") }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val directory = remember { NearbyDuelDirectory(context) }
    var nearby by remember { mutableStateOf(emptyList<String>()) }
    var browsing by remember { mutableStateOf(false) }
    var listing by remember { mutableStateOf(false) }
    var publicLabel by remember { mutableStateOf<String?>(null) }
    var selectedLabel by remember { mutableStateOf<String?>(null) }
    val activity = context as? androidx.lifecycle.LifecycleOwner
    DisposableEffect(controller, directory, activity) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                directory.close()
                nearby = emptyList(); browsing = false; publicLabel = null; listing = false
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer); directory.close(); controller.close() }
    }
    LaunchedEffect(state.invite, state.phase, listing) {
        val invite = DuelInvite.parse(state.invite)
        if (listing && invite != null && state.phase == WifiPhase.WAITING && state.side == DuelSide.HOST) {
            directory.advertise(invite.port) {
                publicLabel = it
                if (it == null) { listing = false; localMessage = "Nearby listing unavailable; use the private invite." }
            }
        } else { directory.stopAdvertising(); publicLabel = null }
    }
    LaunchedEffect(state.phase, joining) {
        if (!joining || state.phase != WifiPhase.IDLE) {
            directory.stopBrowsing(); nearby = emptyList(); browsing = false; selectedLabel = null
        }
        if (state.phase !in setOf(WifiPhase.IDLE,WifiPhase.WAITING))listing=false
    }
    LaunchedEffect(wandReady) {
        if (!wandReady && controller.view.phase != WifiPhase.IDLE) {
            controller.close("Your wand disconnected. Reconnect before starting a new duel.")
        }
    }
    LaunchedEffect(state.round) {
        val round = state.round ?: return@LaunchedEffect
        while (SystemClock.elapsedRealtime() <= round.closesAt + 1500) {
            now = SystemClock.elapsedRealtime()
            delay(90)
        }
    }

    LazyColumn(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(onClick = onBack) { Text("Back to Duelling Club") }
            if (state.phase != WifiPhase.ROUND) {
                PaintedTitle(PaintedScene.DUEL, "TWO PHONES · ONE WI-FI", "Duel with a Friend", height = 192.dp)
            }
        }
        if (state.phase == WifiPhase.IDLE) item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                RitualHeading("MATCH RULES","First to three wins · up to five rounds")
                SignalPill(if (wandReady) "Wand ready" else "Wand needed", if (wandReady) SignalMood.READY else SignalMood.QUIET)
                Text("Open ReCaster on both phones and connect to the same Wi-Fi. Each player pairs one wand and casts a familiar spell to teach their app.")
                if (!wandReady) TextButton(onClick = onDevices) { Text("Pair your wand") }
                if (state.status.isNotBlank()) Text(state.status, color = MaterialTheme.colorScheme.error)
                if (localMessage.isNotBlank()) Text(localMessage, color = MaterialTheme.colorScheme.error)
                Button(
                    enabled = wandReady, modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        localMessage = ""
                        val wifi = runCatching { localWifi(context) }.getOrNull()
                        if (wifi == null) localMessage = "Connect to a private IPv4 Wi-Fi network first."
                        else { joining = false; controller.host(wifi.ip, wifi.prefix) }
                    }
                ) { Text("Host a duel") }
                OutlinedButton(enabled = wandReady, modifier = Modifier.fillMaxWidth(), onClick = { joining = !joining; localMessage = "" }) {
                    Text(if (joining) "Hide join form" else "Join a duel")
                }
                if (joining) {
                    OutlinedButton(onClick = {
                        if (browsing) {
                            directory.stopBrowsing(); nearby = emptyList(); browsing = false
                        } else if (localWifi(context) != null) {
                            browsing = true
                            directory.browse { names, active ->
                                browsing = active; nearby = names.orEmpty()
                                if (names == null) localMessage = "Nearby search unavailable; paste your private invite."
                            }
                        } else localMessage = "Connect to a private Wi-Fi network first."
                    }) { Text(if (browsing) "Stop nearby search" else "Find nearby duels") }
                    nearby.forEach { name ->
                        TextButton(onClick = { selectedLabel = name }) { Text(name) }
                    }
                    selectedLabel?.let { label ->
                        Text("Found $label. Ask the host for its private invite to connect.")
                    }
                    OutlinedTextField(
                        inviteInput, { inviteInput = it.take(80) }, label = { Text("Invite code") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                    Button(enabled = inviteInput.isNotBlank(), onClick = {
                        val wifi = runCatching { localWifi(context) }.getOrNull()
                        val invite = DuelInvite.parse(inviteInput)
                        localMessage = when {
                            invite == null -> "Paste the complete code from the host."
                            wifi == null -> "Connect to a private IPv4 Wi-Fi network first."
                            !sameWifiSubnet(wifi.ip, invite.address, wifi.prefix) -> "That invite is not on your current Wi-Fi network."
                            else -> {
                                controller.join(invite) { wifi.network.socketFactory.createSocket() }
                                inviteInput = ""
                                ""
                            }
                        }
                    }) { Text("Connect to host") }
                }
            }
        } else item {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (state.invite.isNotBlank()) {
                        RitualHeading("INVITE ONLY","Private lobby")
                        Text("Share this private code with your friend, then return here to accept.")
                        if (state.phase == WifiPhase.WAITING && state.side == DuelSide.HOST)
                            OutlinedButton(onClick = { listing = !listing }) {
                                Text(if (listing) "Hide from nearby search" else "Show in nearby search")
                            }
                        publicLabel?.let { Text("Nearby lobby: $it · Private invite still required") }
                        Button(onClick = {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            val clip = ClipData.newPlainText("ReCaster duel invite", state.invite)
                            if (Build.VERSION.SDK_INT >= 33) {
                                clip.description.extras = PersistableBundle().apply {
                                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                                }
                            }
                            clipboard?.setPrimaryClip(clip)
                            localMessage = if (clipboard != null) "Invite copied." else "Clipboard is unavailable."
                        }) { Text("Copy invite code") }
                        OutlinedButton(onClick = {
                            val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, state.invite)
                            runCatching { context.startActivity(Intent.createChooser(send, "Share private duel invite")) }
                                .onFailure { localMessage = "Sharing is unavailable. You can copy the code instead." }
                        }) { Text("Share invite") }
                        if (localMessage.isNotBlank()) Text(localMessage)
                    }
                    if (state.status.isNotBlank()) Text(state.status, color = Ivory)
                    if (state.phase == WifiPhase.REQUEST && state.side == DuelSide.HOST) {
                        Button(onClick = controller::accept) { Text("Accept challenger") }
                    }
                    if (state.phase == WifiPhase.LOBBY) {
                        val isHostWithSpellbook = state.side == DuelSide.HOST && hostSpellbook != null
                        val eligible = duelSpellPool(observed, hostSpellbook.takeIf { isHostWithSpellbook }).size
                        Text(if (isHostWithSpellbook) "$eligible unlocked Spellbook spells recognized by your wand."
                            else "$eligible spells recognized by your wand.", style = MaterialTheme.typography.labelLarge)
                        Button(enabled = wandReady, onClick = { controller.ready(observed, hostSpellbook) }) { Text("I’m ready") }
                    }
                }
            }
        }

        if (state.phase in setOf(WifiPhase.ROUND, WifiPhase.BETWEEN, WifiPhase.FINISHED)) item {
            DuoScoreboard(state.scores.host, state.scores.guest, state.scores.rounds, 5)
        }

        state.round?.let { round ->
            item {
                val phaseText = when {
                    now < round.opensAt -> "GET READY"
                    now < round.closesAt -> "CAST!"
                    else -> "ROUND ENDED"
                }
                val seconds = if (now < round.opensAt) (round.opensAt - now + 999) / 1000
                else (round.closesAt - now + 999).coerceAtLeast(0) / 1000
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(phaseText, color = EmberGold, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
                    Text("Round ${round.number} · ${seconds}s", color = LilacMist)
                }
                val spell = SpellCatalog.entries[round.spell].name
                SpellIllustration(spell, Modifier.fillMaxWidth().height(132.dp), animate = false)
                Text(spell, style = MaterialTheme.typography.headlineLarge)
                Text("Cast with your paired wand. First correct cast wins the round.")
            }
        }
        if (state.phase != WifiPhase.IDLE) item {
            if (state.phase == WifiPhase.FINISHED && state.side == DuelSide.HOST) {
                Button(onClick = controller::rematch) { Text("Rematch") }
            }
            TextButton(onClick = { controller.close(); localMessage = "" }) { Text("End Wi-Fi duel") }
        }
    }
}
