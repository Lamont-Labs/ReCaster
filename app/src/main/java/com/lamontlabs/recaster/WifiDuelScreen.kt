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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    hostSpellbook: Collection<String>? = null, startJoining: Boolean = false
) {
    val context = LocalContext.current
    val state = controller.view
    val pageScroll = rememberLazyListState()
    var inviteInput by remember { mutableStateOf("") }
    var joining by rememberSaveable { mutableStateOf(startJoining) }
    var localMessage by remember { mutableStateOf("") }
    var confirmExit by rememberSaveable { mutableStateOf(false) }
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
    LaunchedEffect(state.phase, state.round?.number) {
        if (state.phase != WifiPhase.IDLE) pageScroll.scrollToItem(0)
    }
    LaunchedEffect(state.round) {
        val round = state.round ?: return@LaunchedEffect
        while (SystemClock.elapsedRealtime() <= round.closesAt + 1500) {
            now = SystemClock.elapsedRealtime()
            delay(90)
        }
    }

    LazyColumn(modifier.fillMaxWidth(), state = pageScroll, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(onClick = {
                if(state.phase == WifiPhase.IDLE) onBack() else confirmExit = true
            }) { Text("Back to Duelling Club") }
            when (state.phase) {
                WifiPhase.IDLE -> AtlasHeading("Duel with a Friend", "DUELLING CLUB",
                    if(joining) "Find the duel your friend is hosting." else "Invite someone on your home Wi-Fi.")
                WifiPhase.WAITING -> AtlasHeading("Waiting for a Challenger", "DUELLING CLUB")
                WifiPhase.REQUEST -> AtlasHeading("Duel Challenge", "DUELLING CLUB")
                WifiPhase.LOBBY -> AtlasHeading("Duel Accepted!", "DUELLING CLUB", "Get ready to show your casting skills.")
                else -> Unit
            }
        }
        if (state.phase == WifiPhase.IDLE) item {
            EditionSurface {
                RitualHeading("MATCH RULES", "First to three wins · up to five rounds")
                SignalPill(if (wandReady) "Wand ready" else "Wand needed", if (wandReady) SignalMood.READY else SignalMood.QUIET)
                Text(
                    "Open ReCaster on both phones and connect to the same Wi-Fi. Each player pairs one wand and casts a familiar spell to teach their app.",
                    color = LilacMist, style = MaterialTheme.typography.bodyMedium
                )
                if (!wandReady) TextButton(onClick = onDevices, modifier = Modifier.fillMaxWidth()) { Text("Pair your wand") }
                DuelStatusText(state.status, isError = true)
                DuelStatusText(localMessage, isError = true)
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
                if (joining && wandReady) {
                    HorizontalDivider(Modifier.padding(vertical = 3.dp), color = EmberGold.copy(alpha = .26f))
                    Text("Find a host", Modifier.semantics { heading() }, color = Ivory,
                        style = MaterialTheme.typography.titleMedium)
                    Text("Search this Wi-Fi for a host, or paste the private code they sent you.",
                        color = LilacMist, style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
                        if (browsing) {
                            directory.stopBrowsing(); nearby = emptyList(); browsing = false
                        } else if (runCatching { localWifi(context) }.getOrNull() != null) {
                            browsing = true
                            directory.browse { names, active ->
                                browsing = active; nearby = names.orEmpty()
                                if (names == null) localMessage = "Nearby search unavailable; paste your private invite."
                            }
                        } else localMessage = "Connect to a private Wi-Fi network first."
                    }) { Text(if (browsing) "Stop nearby search" else "Find nearby duels") }
                    if (browsing && nearby.isEmpty()) DuelStatusText("Looking for nearby duels…")
                    nearby.forEach { name ->
                        OutlinedButton(onClick = { selectedLabel = name }, modifier = Modifier.fillMaxWidth()) {
                            Text(name)
                        }
                    }
                    selectedLabel?.let { label ->
                        DuelStatusText("Found $label. Ask the host for its private invite to connect.")
                    }
                    OutlinedTextField(
                        inviteInput, { inviteInput = it.take(80) }, label = { Text("Invite code") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrectEnabled = false)
                    )
                    Button(enabled = inviteInput.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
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
        } else if (state.phase in setOf(WifiPhase.WAITING, WifiPhase.REQUEST, WifiPhase.LOBBY)) item {
            EditionSurface {
                if (state.invite.isNotBlank()) {
                    RitualHeading("INVITE ONLY","Private lobby")
                    Text("Send the private code only to your challenger. Then return here to accept the request.")
                    if (state.phase == WifiPhase.WAITING && state.side == DuelSide.HOST)
                        OutlinedButton(onClick = { listing = !listing }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (listing) "Hide from nearby search" else "Show in nearby search")
                        }
                    publicLabel?.let { DuelStatusText("Nearby lobby: $it. A private invite is still required.") }
                    Button(modifier = Modifier.fillMaxWidth(), onClick = {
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
                    OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, state.invite)
                        runCatching { context.startActivity(Intent.createChooser(send, "Share private duel invite")) }
                            .onFailure { localMessage = "Sharing is unavailable. You can copy the code instead." }
                    }) { Text("Share invite") }
                    DuelStatusText(localMessage)
                }
                DuelStatusText(state.status)
                if (state.phase == WifiPhase.REQUEST && state.side == DuelSide.HOST) {
                    Button(onClick = controller::accept, modifier = Modifier.fillMaxWidth()) { Text("Accept challenger") }
                }
                if (state.phase == WifiPhase.LOBBY) {
                    val isHostWithSpellbook = state.side == DuelSide.HOST && hostSpellbook != null
                    val eligible = duelSpellPool(observed, hostSpellbook.takeIf { isHostWithSpellbook }).size
                    Text(if (isHostWithSpellbook) "$eligible unlocked Spellbook spells recognized by your wand."
                        else "$eligible spells recognized by your wand.", style = MaterialTheme.typography.labelLarge)
                    Button(enabled = wandReady, modifier = Modifier.fillMaxWidth(),
                        onClick = { controller.ready(observed, hostSpellbook) }) { Text("I’m ready") }
                }
            }
        }

        if (state.phase == WifiPhase.BETWEEN) item {
            val heading = when (state.status) {
                "You won the round." -> "You Won the Round!"
                "Your friend won the round." -> "Your Friend Won the Round"
                else -> "Round Complete"
            }
            AtlasHeading(heading, "DUELLING CLUB")
            AtlasDuelScores(state.scores.host,state.scores.guest,"ROUND ${state.scores.rounds}")
        }
        if (state.phase == WifiPhase.FINISHED) item {
            val winner=state.scores.winner
            val won=winner!=null&&winner==state.side
            AtlasHeading(if(won)"You Won!" else if(winner==null)"Match Drawn" else "Your Friend Won", "DUELLING CLUB")
            AtlasDuelCup(won)
            AtlasDuelScores(state.scores.host,state.scores.guest,"FINAL SCORE")
        }

        state.round?.let { round ->
            item {
                val gate = when {
                    now < round.opensAt -> "GET READY"
                    now < round.closesAt -> "CAST!"
                    else -> "ROUND ENDED"
                }
                val seconds = if (now < round.opensAt) (round.opensAt - now + 999) / 1000
                else (round.closesAt - now + 999).coerceAtLeast(0) / 1000
                val spell = SpellCatalog.entries[round.spell].name
                AtlasHeading("Round ${round.number}", "DUELLING CLUB")
                Text(gate, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                    color=AtlasBlue, style=MaterialTheme.typography.titleMedium, textAlign=TextAlign.Center)
                if (gate=="GET READY") {
                    AtlasCountdown(seconds)
                } else {
                    SpellGestureMark(spell,Modifier.fillMaxWidth().height(154.dp), highDefinition=true)
                    Text(spell, Modifier.fillMaxWidth().semantics { heading() }, color=Ivory,
                        fontFamily=FontFamily.Serif,style=MaterialTheme.typography.headlineMedium,textAlign=TextAlign.Center)
                    Text("Cast with your paired wand · ${seconds}s", Modifier.fillMaxWidth(),
                        color=LilacMist,textAlign=TextAlign.Center)
                }
                Spacer(Modifier.height(13.dp))
                AtlasDuelScores(state.scores.host,state.scores.guest,"ROUND ${round.number}")
            }
        }
        if (state.phase != WifiPhase.IDLE) item {
            if (state.phase == WifiPhase.FINISHED && state.side == DuelSide.HOST) {
                AtlasPrimary("Rematch",onClick=controller::rematch,modifier=Modifier.fillMaxWidth())
            }
            TextButton(onClick={confirmExit=true},modifier=Modifier.fillMaxWidth()) {
                Text(if(state.phase==WifiPhase.FINISHED)"Exit" else "End Wi-Fi duel")
            }
        }
    }
    if(confirmExit)AlertDialog(onDismissRequest={confirmExit=false},title={Text("Leave this duel?")},
        text={Text("You’ll return to the Duelling Club. Any spell progress you earned stays on this phone.")},
        confirmButton={TextButton(onClick={
            confirmExit=false;controller.close();localMessage="";onBack()
        }){Text("Leave duel")}},dismissButton={TextButton(onClick={confirmExit=false}){Text("Keep playing")}})

}

@Composable
private fun DuelStatusText(message: String, isError: Boolean = false) {
    if (message.isNotBlank()) {
        Text(
            message,
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}
