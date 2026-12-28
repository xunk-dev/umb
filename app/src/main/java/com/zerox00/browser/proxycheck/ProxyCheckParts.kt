package com.zerox00.browser.proxycheck

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.BottomSheet
import com.zerox00.browser.R
import com.zerox00.browser.arabicUi
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.ChipGrid
import com.zerox00.browser.designsystem.components.GroupLabel
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.localDigits

@Composable
internal fun ProxyCheckOptions(model: ProxyCheckModel, onClose: () -> Unit) {
    BottomSheet(onClose, AppSpace.Margin) {
        AppText(stringResource(R.string.proxycheck_options), Modifier.fillMaxWidth(), AppType.title)
        Choice(R.string.proxycheck_opt_timeout, ProxyCheckModel.TIMEOUTS, model.timeoutIdx) { model.timeoutIdx = it }
        Choice(R.string.proxycheck_opt_workers, ProxyCheckModel.WORKERS, model.workersIdx) { model.workersIdx = it }
        Choice(R.string.proxycheck_opt_rounds, ProxyCheckModel.ROUNDS, model.roundsIdx) { model.roundsIdx = it }
        Choice(R.string.proxycheck_opt_fast, ProxyCheckModel.FASTS, model.fastIdx) {
            model.fastIdx = it
            model.refresh()
        }
        HubButton(stringResource(R.string.common_done), onClose, Modifier.fillMaxWidth(), icon = AppIcon.CHECK)
    }
}

@Composable
private fun Choice(label: Int, values: IntArray, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupLabel(stringResource(label))
        val arabic = arabicUi()
        ChipGrid(values.map { localDigits(it.toString(), arabic) }, selected, onSelect, columns = values.size)
    }
}
