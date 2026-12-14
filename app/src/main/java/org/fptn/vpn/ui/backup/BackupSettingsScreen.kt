package org.fptn.vpn.ui.backup

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.elvishew.xlog.XLog
import org.fptn.vpn.R
import org.fptn.vpn.ui.common.AppDialog
import org.fptn.vpn.ui.common.BottomNavBar
import org.fptn.vpn.ui.common.ScreenTitle
import org.fptn.vpn.ui.common.SectionTitle
import org.fptn.vpn.ui.common.ShareDialog
import org.fptn.vpn.ui.common.SupportingText
import org.fptn.vpn.ui.common.TonalCard
import org.fptn.vpn.utils.backup.SettingsBackupManager
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "BackupSettingsScreen"

@Composable
fun BackupSettingsScreen(
    onNavigateHome: () -> Unit,
    onNavigateSettings: () -> Unit,
) {
    val context = LocalContext.current
    var showRestoreConfirm by remember { mutableStateOf<Uri?>(null) }
    var showShareDialog by remember { mutableStateOf(false) }

    val createFileLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            val uri = result.data?.data
            if (result.resultCode == Activity.RESULT_OK && uri != null) {
                writeBackupToUri(context, uri)
            }
        }
    val openFileLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            val uri = result.data?.data
            if (result.resultCode == Activity.RESULT_OK && uri != null) {
                showRestoreConfirm = uri
            }
        }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            ScreenTitle(stringResource(R.string.backups_title))
            SectionTitle(stringResource(R.string.backup_save_title))
            TonalCard {
                SupportingText(stringResource(R.string.backup_save_description))
                Button(
                    onClick = { onSaveToFile(context, createFileLauncher) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.backup_save_button)) }
                FilledTonalButton(
                    onClick = { onShare(context) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.backup_share_button)) }
            }

            SectionTitle(stringResource(R.string.backup_restore_title))
            TonalCard {
                SupportingText(stringResource(R.string.backup_restore_description))
                FilledTonalButton(
                    onClick = { onLoadFromFile(context, openFileLauncher) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.backup_restore_button)) }
            }
        }

        BottomNavBar(
            isHomeScreen = false,
            isSettingsScreen = false,
            onNavigateHome = onNavigateHome,
            onNavigateSettings = onNavigateSettings,
            onShare = { showShareDialog = true },
        )
    }

    showRestoreConfirm?.let { uri ->
        AppDialog(
            onDismissRequest = { showRestoreConfirm = null },
            title = { Text(stringResource(R.string.backup_restore_confirm_title)) },
            text = { Text(stringResource(R.string.backup_restore_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreConfirm = null
                    restoreFromUri(context, uri)
                }) {
                    Text(stringResource(R.string.yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = null }) {
                    Text(stringResource(R.string.no))
                }
            },
        )
    }

    if (showShareDialog) {
        ShareDialog(onDismiss = { showShareDialog = false })
    }
}

private fun onSaveToFile(
    context: android.content.Context,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>,
) {
    val intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, generateBackupFileName())
        }
    launchBackupPicker(context, launcher, intent)
}

private fun onLoadFromFile(
    context: android.content.Context,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>,
) {
    val intent =
        Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            // Downloaded/shared *.json files often come with a generic mime type
            type = "*/*"
        }
    launchBackupPicker(context, launcher, intent)
}

// Android TV has no DocumentsUI: launching a file picker would crash with
// ActivityNotFoundException — degrade to a toast instead.
private fun launchBackupPicker(
    context: android.content.Context,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>,
    intent: Intent,
) {
    try {
        launcher.launch(intent)
    } catch (e: android.content.ActivityNotFoundException) {
        XLog.tag(TAG).w("No document picker on this device (Android TV) — backup file operation aborted: %s", e.message)
        Toast.makeText(context, R.string.feature_not_available, Toast.LENGTH_SHORT).show()
    }
}

private fun writeBackupToUri(
    context: android.content.Context,
    uri: Uri,
) {
    Thread {
        try {
            val json = SettingsBackupManager.exportToJson(context)
            context.contentResolver.openOutputStream(uri, "wt")?.use { outputStream ->
                outputStream.write(json.toByteArray(StandardCharsets.UTF_8))
            }
            XLog.tag(TAG).i("Settings backup saved [uri=%s]", uri)
            ContextCompat.getMainExecutor(context).execute {
                Toast.makeText(context, R.string.backup_saved_success, Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            XLog.tag(TAG).e("Failed to save settings backup: %s", e.message)
            ContextCompat.getMainExecutor(context).execute {
                Toast.makeText(context, R.string.backup_save_error, Toast.LENGTH_SHORT).show()
            }
        }
    }.start()
}

private fun onShare(context: android.content.Context) {
    Thread {
        try {
            val json = SettingsBackupManager.exportToJson(context)

            val shareDir = File(context.cacheDir, "backups")
            shareDir.mkdirs()
            val backupFile = File(shareDir, generateBackupFileName())
            FileOutputStream(backupFile).use { outputStream ->
                outputStream.write(json.toByteArray(StandardCharsets.UTF_8))
            }

            val contentUri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", backupFile)
            val shareIntent =
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

            XLog.tag(TAG).i("Sharing settings backup [file=%s]", backupFile.name)
            ContextCompat.getMainExecutor(context).execute {
                context.startActivity(
                    Intent.createChooser(shareIntent, context.getString(R.string.backup_share_button)),
                )
            }
        } catch (e: Exception) {
            XLog.tag(TAG).e("Failed to share settings backup: %s", e.message)
            ContextCompat.getMainExecutor(context).execute {
                Toast.makeText(context, R.string.backup_save_error, Toast.LENGTH_SHORT).show()
            }
        }
    }.start()
}

private fun restoreFromUri(
    context: android.content.Context,
    uri: Uri,
) {
    Thread {
        try {
            val json =
                BufferedReader(InputStreamReader(context.contentResolver.openInputStream(uri), StandardCharsets.UTF_8))
                    .use { it.lineSequence().joinToString("\n") }
            SettingsBackupManager.importFromJson(context, json)
            XLog.tag(TAG).i("Settings restored from backup [uri=%s]", uri)
            ContextCompat.getMainExecutor(context).execute {
                Toast.makeText(context, R.string.backup_restore_success, Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            XLog.tag(TAG).e("Failed to restore settings backup: %s", e.message)
            ContextCompat.getMainExecutor(context).execute {
                Toast.makeText(context, R.string.backup_restore_error, Toast.LENGTH_SHORT).show()
            }
        }
    }.start()
}

private fun generateBackupFileName(): String {
    val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
    return "fptn-settings-$timestamp.json"
}
