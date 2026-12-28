package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.zerox00.browser.designsystem.R

@Composable
fun Mascot(modifier: Modifier = Modifier, description: String? = null) {
    Box(modifier) {
        Image(
            painter = painterResource(R.drawable.zerox_mascot_blind),
            contentDescription = description,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
        MascotEyes(Modifier.matchParentSize())
    }
}

@Composable
fun MascotEyes(modifier: Modifier = Modifier, pose: () -> EyePose = { EyePose() }) {
    Canvas(modifier) { mascotEyes(pose()) }
}
