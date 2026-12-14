package com.umbra.browser.floating

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umbra.browser.R
import com.umbra.browser.arabicUi
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.FloatingMicBody
import com.umbra.browser.designsystem.components.GlassButton
import com.umbra.browser.designsystem.components.HubButton
import com.umbra.browser.designsystem.components.HubCard
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.components.MicVisual
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppSpace
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.localDigits

private val TOUCH = Modifier.defaultMinSize(AppSpace.Touch, AppSpace.Touch)

@Composable
fun FloatSettingsCard(state: FloatState, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val prefs = state.prefs
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
        HubCard {
            Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                FloatingMicBody(MicVisual.READY, prefs.sizeDp, prefs.alpha)
            }
        }
        HubRows {
            StepRow(
                label = R.string.settings_float_size,
                value = localDigits(prefs.sizeDp.toString(), arabicUi()),
                onLess = { state.stepSize(-FloatOps.SIZE_STEP) },
                onMore = { state.stepSize(FloatOps.SIZE_STEP) },
            )
            StepRow(
                label = R.string.settings_float_opacity,
                value = localDigits(prefs.alphaPct.toString() + "%", arabicUi()),
                onLess = { state.stepAlpha(-FloatOps.ALPHA_STEP) },
                onMore = { state.stepAlpha(FloatOps.ALPHA_STEP) },
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
            HubButton(stringResource(R.string.settings_float_reset), state::resetPosition, Modifier.weight(1f), primary = false)
            HubButton(stringResource(R.string.common_done), onDone, Modifier.weight(1f), icon = AppIcon.CHECK)
        }
    }
}

@Composable
private fun StepRow(label: Int, value: String, onLess: () -> Unit, onMore: () -> Unit) {
    Row(
        Modifier.heightIn(min = AppSpace.Row),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(stringResource(label), Modifier.weight(1f), AppType.rowTitle)
        val name = stringResource(label)
        GlassButton("−", onLess, description = stringResource(R.string.a11y_decrease, name), icon = AppIcon.MINUS, iconOnly = true, modifier = TOUCH)
        AppText(value, Modifier.padding(horizontal = 4.dp))
        GlassButton("+", onMore, description = stringResource(R.string.a11y_increase, name), icon = AppIcon.ADD, iconOnly = true, modifier = TOUCH)
    }
}
