package com.lamontlabs.recaster.room

import java.util.Locale

private val lightId = Regex("light\\.[a-z0-9_]{1,100}")
private val switchId = Regex("switch\\.[a-z0-9_]{1,100}")
private val forbidden = setOf("light.all", "switch.all")

/** Explicit Home Assistant targets, including light.* group entities. Never selects areas or all devices. */
class RoomTargets(
    lights: List<String> = emptyList(),
    lightingPlugs: List<String> = emptyList(),
    val allowLightingPlugs: Boolean = false
) {
    val lights: List<String> = canonical(lights, lightId)
    val lightingPlugs: List<String> = canonical(lightingPlugs, switchId)

    private fun canonical(values: List<String>, allowed: Regex): List<String> {
        require(values.size <= 12) { "Select no more than 12 entities per type." }
        return values.map { it.trim() }.onEach {
            require(allowed.matches(it) && it !in forbidden) { "Use explicit entity IDs, not areas or all devices." }
        }.distinct()
    }
}

data class RoomRgb(val red: Int, val green: Int, val blue: Int) {
    init { require(red in 0..255 && green in 0..255 && blue in 0..255) }
}

enum class RoomService(val domain: String, val action: String) {
    LIGHT_ON("light", "turn_on"), LIGHT_OFF("light", "turn_off"),
    PLUG_ON("switch", "turn_on"), PLUG_OFF("switch", "turn_off")
}

data class RoomStep internal constructor(
    val service: RoomService,
    val entities: List<String>,
    val brightness: Int? = null,
    val color: RoomRgb? = null,
    val transitionSeconds: Double? = null,
    val waitBeforeMillis: Long = 0
) {
    init {
        val pattern = if (service.domain == "light") lightId else switchId
        require(entities.isNotEmpty() && entities.size <= 12 && entities.all { pattern.matches(it) && it !in forbidden })
        require(brightness == null || (service == RoomService.LIGHT_ON && brightness in 1..100))
        require(color == null || service == RoomService.LIGHT_ON)
        require(transitionSeconds == null || (service.domain == "light" && transitionSeconds in 0.0..3.0))
        require(waitBeforeMillis in 0..2_000)
    }
}

/** Choreography is ReCaster's interpretation of documented behaviors, not an original timing/color table. */
object RoomScenes {
    private val neutral = RoomRgb(255, 255, 255)
    private val violet = RoomRgb(155, 65, 235)

    fun plan(spell: String, targets: RoomTargets, colovaria: RoomRgb = violet): List<RoomStep> {
        val name = spell.trim().lowercase(Locale.ROOT)
        if (name == "locomotor" || name == "finite") {
            if (!targets.allowLightingPlugs || targets.lightingPlugs.isEmpty()) return emptyList()
            val service = if (name == "locomotor") RoomService.PLUG_ON else RoomService.PLUG_OFF
            return listOf(RoomStep(service, targets.lightingPlugs))
        }
        if (targets.lights.isEmpty()) return emptyList()
        fun on(level: Int? = null, rgb: RoomRgb? = null, fade: Double? = null, wait: Long = 0) =
            RoomStep(RoomService.LIGHT_ON, targets.lights, level, rgb, fade, wait)

        return when (name) {
            "lumos" -> listOf(on(70))
            "lumos maxima" -> listOf(on(100))
            "nox" -> listOf(RoomStep(RoomService.LIGHT_OFF, targets.lights))
            "colovaria" -> listOf(on(rgb = colovaria, fade = 0.6))
            "scourgify" -> listOf(on(rgb = neutral, fade = 0.6))
            "ventus" -> listOf(on(rgb = RoomRgb(255, 24, 24), fade = 0.6))
            // Slow fades and no rapid on/off flashes. Stops after a single three-color sequence.
            "orchideous" -> listOf(
                on(65, RoomRgb(240, 90, 165), 1.1),
                on(85, RoomRgb(152, 83, 235), 1.1, 1_250),
                on(70, RoomRgb(90, 213, 154), 1.1, 1_250)
            )
            else -> emptyList()
        }
    }
}
