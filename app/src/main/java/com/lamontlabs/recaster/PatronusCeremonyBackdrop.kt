package com.lamontlabs.recaster

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

/**
 * The lake is already photographed-looking but subdued; do not add a blur pass.
 * Shade the title/footer separately while leaving the shoreline and reflections legible.
 * Bundle the same portrait for normal and gift builds so optional gift art does not
 * accidentally restore the lower-detail plate.
 */
@Composable
internal fun PatronusCeremonyBackdrop(modifier: Modifier = Modifier) {
    Box(modifier) {
        Image(
            painterResource(R.drawable.ceremony_patronus_loch),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            alignment = Alignment.Center,
            contentScale = ContentScale.Crop,
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to Color(0x8C06101A),
                    .17f to Color(0x5106101A),
                    .45f to Color(0x0D060F19),
                    .65f to Color(0x2E07121B),
                    .81f to Color(0xA3061019),
                    1f to Color(0xEF061019),
                ),
            ),
        )
    }
}
