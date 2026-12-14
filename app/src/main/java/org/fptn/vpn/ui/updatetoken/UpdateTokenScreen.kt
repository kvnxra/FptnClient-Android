package org.fptn.vpn.ui.updatetoken

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.elvishew.xlog.XLog
import kotlinx.coroutines.launch
import org.fptn.vpn.R
import org.fptn.vpn.exception.ErrorCode
import org.fptn.vpn.exception.PVNClientException
import org.fptn.vpn.ui.common.BottomNavBar
import org.fptn.vpn.ui.common.HtmlLinkText
import org.fptn.vpn.ui.common.PageHeader
import org.fptn.vpn.ui.common.ShareDialog
import org.fptn.vpn.ui.common.TokenField
import org.fptn.vpn.ui.common.TonalCard
import org.fptn.vpn.utils.ResourcesUtils.getStringResourceByName

private const val TAG = "UpdateTokenScreen"

@Composable
fun UpdateTokenScreen(
    onNavigateHome: () -> Unit,
    onDoneNavigateSettings: () -> Unit,
    viewModel: UpdateTokenViewModel = viewModel(),
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val errorText by viewModel.errorTextLiveData.observeAsState("")
    var tokenText by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    var showShareDialog by remember { mutableStateOf(false) }

    fun onCancel() = onDoneNavigateSettings()

    fun onSave() {
        coroutineScope.launch {
            try {
                viewModel.parseAndSaveToken(tokenText.text)
                Toast.makeText(context, R.string.token_was_updated, Toast.LENGTH_SHORT).show()
                onDoneNavigateSettings()
            } catch (e: Exception) {
                XLog.tag(TAG).e("Token update failed: %s", e.javaClass.simpleName)
                val localizedMessage =
                    if (e is PVNClientException && e.errorCode != ErrorCode.UNKNOWN_ERROR) {
                        getStringResourceByName(context, e.errorCode.value) ?: e.message.orEmpty()
                    } else {
                        e.message.orEmpty()
                    }
                Toast.makeText(context, localizedMessage, Toast.LENGTH_SHORT).show()
                viewModel.errorTextLiveData.postValue(localizedMessage)
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PageHeader(stringResource(R.string.update_token_button))
            TonalCard { HtmlLinkText(stringResource(R.string.settings_token_info_html)) }
            TokenField(tokenText, errorText) { tokenText = it }
            val density = LocalDensity.current
            val width = LocalWindowInfo.current.containerSize.width / density.density
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = if (width / density.fontScale < 300) 1 else 2,
            ) {
                FilledTonalButton(onClick = ::onCancel, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.cancel_button))
                }
                Button(onClick = ::onSave, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.save_button))
                }
            }
        }

        BottomNavBar(
            isHomeScreen = false,
            isSettingsScreen = false,
            onNavigateHome = onNavigateHome,
            onNavigateSettings = onDoneNavigateSettings,
            onShare = { showShareDialog = true },
        )
    }

    if (showShareDialog) {
        ShareDialog(onDismiss = { showShareDialog = false })
    }
}
