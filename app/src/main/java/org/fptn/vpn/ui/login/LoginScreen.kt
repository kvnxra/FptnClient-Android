package org.fptn.vpn.ui.login

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.elvishew.xlog.XLog
import kotlinx.coroutines.launch
import org.fptn.vpn.R
import org.fptn.vpn.exception.ErrorCode
import org.fptn.vpn.exception.PVNClientException
import org.fptn.vpn.ui.common.HtmlLinkText
import org.fptn.vpn.ui.common.ScreenTitle
import org.fptn.vpn.ui.common.TokenField
import org.fptn.vpn.utils.ResourcesUtils.getStringResourceByName

private const val TAG = "LoginScreen"

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    viewModel: LoginActivityViewModel = viewModel(),
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val errorText by viewModel.errorTextLiveData.observeAsState("")
    var tokenText by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }

    fun onLogin() {
        coroutineScope.launch {
            try {
                viewModel.parseAndSaveToken(tokenText.text)
                onLoginSuccess()
            } catch (e: Exception) {
                XLog.tag(TAG).e("Login failed: %s", e.javaClass.simpleName)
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

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        Icon(
            painterResource(R.drawable.ic_logo),
            contentDescription = null,
            modifier = Modifier.size(112.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        ScreenTitle(stringResource(R.string.app_name))
        HtmlLinkText(stringResource(R.string.telegram_bot_html))
        TokenField(tokenText, errorText) { tokenText = it }
        Button(onClick = ::onLogin, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.login_button))
        }
    }
}
