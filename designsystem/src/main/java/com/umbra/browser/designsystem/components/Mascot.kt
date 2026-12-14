package com.umbra.browser.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.umbra.browser.designsystem.R

@Composable
fun Mascot(modifier: Modifier = Modifier, description: String? = null) {
    Image(
        painter = painterResource(R.drawable.umbra_mascot),
        contentDescription = description,
        modifier = modifier,
        contentScale = ContentScale.Fit,
    )
}
