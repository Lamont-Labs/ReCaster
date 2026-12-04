package com.lamontlabs.recaster.room

import java.net.URI
import javax.net.ssl.HttpsURLConnection
import org.json.JSONArray
import org.json.JSONObject

enum class RoomPlayback { SENT, NOTHING_TO_SEND, CANCELLED, GATEWAY_REJECTED }

/** Bounded transport shared by the real bridge and tests. Failure never advances to a later step. */
internal fun playRoomSteps(
    scene: List<RoomStep>,
    shouldContinue: () -> Boolean,
    pause: (Long) -> Unit,
    send: (RoomStep) -> Boolean
): RoomPlayback {
    require(scene.size <= 4)
    if (scene.isEmpty()) return RoomPlayback.NOTHING_TO_SEND
    scene.forEach { step ->
        var remaining = step.waitBeforeMillis
        while (remaining > 0) {
            if (!shouldContinue()) return RoomPlayback.CANCELLED
            val slice = minOf(remaining, 100)
            pause(slice)
            remaining -= slice
        }
        if (!shouldContinue()) return RoomPlayback.CANCELLED
        if (!send(step)) return RoomPlayback.GATEWAY_REJECTED
    }
    return RoomPlayback.SENT
}

/** Home Assistant REST bridge only; this does not discover or connect directly to vendor devices. */
class HomeAssistantRoomBridge(endpoint: String) {
    private val origin = URI(endpoint).also {
        require(it.scheme == "https" && it.host != null && it.userInfo == null && it.query == null &&
            it.fragment == null && (it.path.isNullOrEmpty() || it.path == "/")
        ) { "Enter a Home Assistant HTTPS origin without an account, path, or query." }
    }

    /**
     * Use a worker thread and a single caller per room. shouldContinue must be thread-safe.
     * An already submitted request can't be rolled back; cancellation stops further requests.
     * SENT means HTTP acceptance, not that every physical device displayed the intended effect.
     */
    fun play(token: String, scene: List<RoomStep>, shouldContinue: () -> Boolean): RoomPlayback {
        require(token.isNotBlank() && token.length <= 8192 && token.none { it.isISOControl() })
        return playRoomSteps(scene, shouldContinue, Thread::sleep) { step ->
            val path = "/api/services/${step.service.domain}/${step.service.action}"
            val connection = origin.resolve(path).toURL().openConnection() as HttpsURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 5_000
                connection.readTimeout = 5_000
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Authorization", "Bearer $token")
                connection.setRequestProperty("Content-Type", "application/json")
                val payload = step.homeAssistantPayload()
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                connection.responseCode in 200..299
            } finally {
                connection.disconnect()
            }
        }
    }
}

internal fun RoomStep.homeAssistantPayload(): JSONObject = JSONObject()
    .put("entity_id", JSONArray(entities))
    .also { payload ->
        brightness?.let { payload.put("brightness_pct", it) }
        color?.let { payload.put("rgb_color", JSONArray(listOf(it.red, it.green, it.blue))) }
        transitionSeconds?.let { payload.put("transition", it) }
    }
