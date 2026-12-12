package com.lamontlabs.recaster

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

/** Optical masters for the visual icons; controls own all labels, actions and touch targets. */
internal enum class RelicArtwork(val resource: Int) {
    GRIMOIRE(R.drawable.relic_grimoire),
    DUEL(R.drawable.relic_duel),
    DEVICES(R.drawable.relic_devices),
    WIZARD(R.drawable.relic_wizard),
    WAND(R.drawable.relic_wand),
    LIGHT(R.drawable.relic_light),
    SPEAKER(R.drawable.relic_speaker),
    TV(R.drawable.relic_tv),
    GRYFFINDOR(R.drawable.relic_gryffindor),
    HUFFLEPUFF(R.drawable.relic_hufflepuff),
    RAVENCLAW(R.drawable.relic_ravenclaw),
    SLYTHERIN(R.drawable.relic_slytherin),
    PATRONUS(R.drawable.relic_patronus),
    BOX(R.drawable.relic_box),
    BRIDGE(R.drawable.relic_bridge),
    TROPHY(R.drawable.relic_trophy)
}

@Composable
internal fun RelicIcon(art: RelicArtwork, modifier: Modifier, subdued: Boolean = false) {
    Image(painterResource(art.resource), null, modifier, alpha = if (subdued) .88f else 1f,
        contentScale = ContentScale.Fit)
}
