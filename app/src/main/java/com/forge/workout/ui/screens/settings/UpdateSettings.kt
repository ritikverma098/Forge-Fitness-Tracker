package com.forge.workout.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.forge.workout.BuildConfig
import com.forge.workout.R
import com.forge.workout.ui.components.openUpdateLink
import com.forge.workout.updates.GitHubReleaseSource
import com.forge.workout.updates.UpdateCheckResult
import com.forge.workout.updates.AvailableUpdate
import com.forge.workout.updates.ApkUpdateCoordinator
import com.forge.workout.updates.UpdatePhase
import com.forge.workout.ui.components.UpdateTransferPanel
import com.forge.workout.viewmodel.UpdateViewModel

@Composable
internal fun UpdateSettings(updates: UpdateViewModel, enabled: Boolean, onCheck: () -> Unit,
    downloads: ApkUpdateCoordinator? = null, canInstall: Boolean = true, onDownload: (AvailableUpdate) -> Unit) {
    val state by updates.state.collectAsStateWithLifecycle()
    val automatic by updates.automaticUpdateChecks.collectAsStateWithLifecycle(initialValue = null)
    val uriHandler = LocalUriHandler.current
    var linkFailed by remember { mutableStateOf(false) }
    fun open(url: String): Boolean {
        linkFailed = !openUpdateLink(uriHandler, url)
        return !linkFailed
    }

    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
        Text(stringResource(R.string.update_installed_version, BuildConfig.VERSION_NAME),
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelLarge)
    }
    Text(stringResource(R.string.about_description), style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(
            value = automatic == true, enabled = enabled && automatic != null, role = Role.Switch,
            onValueChange = { updates.setAutomaticUpdateChecks(it) },
        ).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.update_automatic_check))
            Text(stringResource(R.string.update_automatic_check_explanation),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = automatic == true, onCheckedChange = null, enabled = enabled && automatic != null)
    }
    if (state.preferenceWriteFailed) {
        Text(stringResource(R.string.update_automatic_check_save_failed),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
    }
    OutlinedButton(onClick = onCheck, enabled = enabled && !state.checking, modifier = Modifier.fillMaxWidth()) {
        if (state.checking) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        } else Icon(Icons.Rounded.Sync, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(if (state.checking) R.string.update_checking else R.string.update_check))
    }
    val result = state.manualResult
    if (result != null && !state.checking) {
        val message = when (result) {
            is UpdateCheckResult.Available -> stringResource(R.string.update_found, result.release.version)
            UpdateCheckResult.UpToDate -> stringResource(R.string.update_current)
            UpdateCheckResult.Unavailable -> stringResource(R.string.update_unavailable)
            UpdateCheckResult.NoValidRelease -> stringResource(R.string.update_no_valid_release)
        }
        Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium)
        if (result is UpdateCheckResult.Available) {
            ManualDownloadAction(downloads, result.release, enabled, onDownload)
        }
    }
    if (downloads != null) UpdateTransferPanel(downloads, enabled, canInstall)
    TextButton(onClick = { open(GitHubReleaseSource.REPOSITORY_URL) }, enabled = enabled) {
        Text(stringResource(R.string.update_view_repository))
    }
    TextButton(onClick = { open(GitHubReleaseSource.LATEST_RELEASE_URL) }, enabled = enabled) {
        Text(stringResource(R.string.update_view_release))
    }
    if (linkFailed) {
        Text(stringResource(R.string.update_open_link_failed),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.error)
    }
}

@Composable private fun ManualDownloadAction(downloads: ApkUpdateCoordinator?, release: AvailableUpdate,
    enabled: Boolean, onDownload: (AvailableUpdate) -> Unit) {
    val transfer = downloads?.state?.collectAsStateWithLifecycle()?.value
    val busy = transfer != null && (transfer.verified || transfer.phase in setOf(UpdatePhase.PREPARING,
        UpdatePhase.DOWNLOADING, UpdatePhase.VERIFYING, UpdatePhase.STAGING, UpdatePhase.HANDED_TO_INSTALLER, UpdatePhase.APPROVAL_READY))
    if (!busy) TextButton(onClick = { onDownload(release) }, enabled = enabled) { Text(stringResource(R.string.update_download)) }
}
