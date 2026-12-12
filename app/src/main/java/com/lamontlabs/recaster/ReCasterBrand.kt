package com.lamontlabs.recaster

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

/** A decorative identity mark; the surrounding title or action supplies its spoken label. */
@Composable
internal fun ReCasterBrandMark(modifier: Modifier = Modifier) {
    Box(modifier.clip(CircleShape).background(Brush.radialGradient(
        listOf(Color(0xFF172852), Color(0xFF090F24))
    ))) {
        Image(
            painter = painterResource(R.drawable.recaster_wandwake_foreground),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f },
            contentScale = ContentScale.Fit
        )
    }
}
