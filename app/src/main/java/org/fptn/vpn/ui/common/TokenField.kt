package org.fptn.vpn.ui.common

import android.content.ClipboardManager
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import org.fptn.vpn.R

internal fun pastedToken(text: CharSequence?): String? =
    text?.toString()?.trim()?.takeIf {
        it.startsWith("fptn:") || it.startsWith("fptnb:")
    }

@Composable
fun TokenField(
    value: TextFieldValue,
    error: String,
    onChange: (TextFieldValue) -> Unit,
) {
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(focused) {
        if (focused) keyboard?.hide()
    }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        interactionSource = interaction,
        shape = RoundedCornerShape(16.dp),
        label = { Text(stringResource(R.string.paste_your_token)) },
        maxLines = 5,
        isError = error.isNotEmpty(),
        supportingText =
            if (error.isNotEmpty()) {
                { Text(error) }
            } else {
                null
            },
        trailingIcon = {
            Row {
                IconButton(onClick = {
                    val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
                    val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text
                    pastedToken(text)?.let { onChange(TextFieldValue(it, selection = TextRange(it.length))) }
                }) {
                    Icon(painterResource(R.drawable.ic_content_paste_24), stringResource(R.string.paste_button))
                }
                IconButton(onClick = { onChange(TextFieldValue("")) }) {
                    Icon(painterResource(R.drawable.ic_baseline_close_24), stringResource(R.string.clear_button))
                }
            }
        },
    )
}
