package com.pranshulgg.recordmaster.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.drawable.Drawable
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.pranshulgg.recordmaster.R
import com.pranshulgg.recordmaster.core.record.PlaybackApp
import com.pranshulgg.recordmaster.core.record.PlaybackApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun PlaybackAppIcon(icon: Drawable) {
    val bitmap = remember(icon) { icon.toBitmap(width = 96, height = 96).asImageBitmap() }
    Image(bitmap, contentDescription = null, modifier = Modifier.size(24.dp))
}

@Composable
internal fun PlaybackSourcePicker(
    selectedPackage: String?,
    onSelected: (PlaybackApp) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val directory = remember(context) { PlaybackApps(context.applicationContext) }
    var query by rememberSaveable { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var apps by remember { mutableStateOf<List<PlaybackApp>?>(null) }
    var usageAccess by remember { mutableStateOf(directory.hasUsageAccess()) }
    val usageSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refresh++
    }

    LaunchedEffect(refresh) {
        usageAccess = directory.hasUsageAccess()
        apps = withContext(Dispatchers.IO) { directory.installed() }
    }
    val matches = apps.orEmpty().filter {
        it.label.contains(query.trim(), ignoreCase = true) ||
            it.packageName.contains(query.trim(), ignoreCase = true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.playback_select_app)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.playback_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!usageAccess) {
                    TextButton(onClick = {
                        try {
                            usageSettings.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                        } catch (_: ActivityNotFoundException) {
                            // The installed-app list remains available on devices without this settings page.
                        }
                    }) {
                        Text(stringResource(R.string.playback_enable_recent))
                    }
                }
                if (matches.isEmpty()) {
                    Text(stringResource(
                        if (apps == null) R.string.playback_loading else R.string.playback_no_matches
                    ))
                }
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(matches, key = { it.packageName }) { app ->
                        ListItem(
                            headlineContent = { Text(app.label) },
                            supportingContent = {
                                Column {
                                    Text(app.packageName)
                                    Text(stringResource(
                                        if (app.lastUsed > 0) R.string.playback_recent else R.string.playback_installed
                                    ))
                                    if (app.sharedUid) Text(stringResource(R.string.playback_shared_uid))
                                }
                            },
                            leadingContent = { PlaybackAppIcon(app.icon) },
                            trailingContent = {
                                Checkbox(checked = app.packageName == selectedPackage, onCheckedChange = null)
                            },
                            modifier = Modifier.clickable(enabled = !app.sharedUid) { onSelected(app) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { refresh++ }) { Text(stringResource(R.string.playback_refresh)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.playback_close)) }
            }
        }
    )
}
