package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.zerox00.browser.designsystem.R

@Composable
fun Mascot(modifier: Modifier = Modifier, description: String? = null) {
    Image(
        painter = painterResource(R.drawable.zerox_mascot),
        contentDescription = description,
        modifier = modifier,
        contentScale = ContentScale.Fit,
    )
}

@Composable
fun BlindMascot(modifier: Modifier = Modifier, colorFilter: ColorFilter? = null) {
    Image(painterResource(R.drawable.zerox_mascot_blind), null, modifier, contentScale = ContentScale.Fit, colorFilter = colorFilter)
}

@Composable
fun MascotEyes(modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.zerox_eyes), null, modifier, contentScale = ContentScale.Fit)
}
