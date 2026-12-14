package com.umbra.browser.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.HubButton
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme

private const val MIN_DOTS = 4
@Composable
fun PinPad(pin: String, onChange: (String) -> Unit, onSubmit: () -> Unit, modifier: Modifier = Modifier) {
    fun add(digit: Char) {
        if (pin.length < LockOps.MAX_LEN) onChange(pin + digit)
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PinDots(pin.length)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                listOf("123", "456", "789").forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        row.forEach { digit -> Key(digit.toString(), { add(digit) }) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    Box(Modifier.size(width = 72.dp, height = 64.dp))
                    Key("0", { add('0') })
                    Key("⌫", { onChange(pin.dropLast(1)) }, stringResource(R.string.pin_delete))
                }
            }
        }
        HubButton(stringResource(R.string.lock_ok), onSubmit, Modifier.fillMaxWidth().padding(top = 4.dp))
    }
}

@Composable
private fun PinDots(count: Int) {
    val colors = Theme.colors
    Row(
        Modifier.height(32.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(maxOf(MIN_DOTS, count)) { index ->
            val shape = AppShape.Round
            val filled = index < count
            Box(
                Modifier
                    .size(16.dp)
                    .background(if (filled) colors.accentBright else androidx.compose.ui.graphics.Color.Transparent, shape)
                    .border(2.dp, colors.accentBright, shape),
            )
        }
    }
}

@Composable
private fun Key(label: String, onClick: () -> Unit, description: String? = null) {
    val colors = Theme.colors
    Box(
        Modifier
            .size(width = 72.dp, height = 64.dp)
            .clip(AppShape.Hub)
            .background(colors.card, AppShape.Hub)
            .border(1.dp, colors.cardBorder, AppShape.Hub)
            .semantics { description?.let { contentDescription = it } }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AppText(label, style = AppType.title, color = colors.textPrimary)
    }
}
