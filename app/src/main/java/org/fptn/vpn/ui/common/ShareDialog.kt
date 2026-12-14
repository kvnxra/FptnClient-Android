package org.fptn.vpn.ui.common

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import org.fptn.vpn.R
import org.fptn.vpn.ui.common.AppDialog
import org.fptn.vpn.utils.startIfResolvable

@Composable
fun ShareDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val qrBitmap = remember { generateQrCode(context.getString(R.string.play_market_link), 500, 500) }

    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.menu_share)) },
        text = {
            Column {
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.play_market_link),
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                )
                HtmlLinkText(
                    html = stringResource(R.string.info_message_html),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                shareViaMessage(context)
                onDismiss()
            }) {
                Text(stringResource(R.string.share_via_message))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close_button_text))
            }
        },
    )
}

private fun shareViaMessage(context: android.content.Context) {
    val shareTitle = context.getString(R.string.share_title)
    val shareMessage = context.getString(R.string.share_message)
    val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareMessage)
        }
    context.startIfResolvable(Intent.createChooser(shareIntent, shareTitle))
}

private fun generateQrCode(
    text: String,
    width: Int,
    height: Int,
): Bitmap {
    val bitMatrix: BitMatrix = MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, width, height)
    val pixels =
        IntArray(width * height) { index ->
            if (bitMatrix[index % width, index / width]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}
