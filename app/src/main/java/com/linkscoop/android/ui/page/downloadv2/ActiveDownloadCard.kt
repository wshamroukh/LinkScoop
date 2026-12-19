package com.linkscoop.android.ui.page.downloadv2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.linkscoop.android.R
import com.linkscoop.android.download.Task
import com.linkscoop.android.util.toFileSizeText
import java.io.File
import java.text.NumberFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActiveDownloadCard(
    task: Task,
    state: Task.State,
    running: Task.DownloadState.Running,
    onCancel: () -> Unit,
    onShowActions: () -> Unit,
) {
    val transfer = running.transfer
    val metadata = state.videoInfo
    val media = state.viewState
    val fileName =
        transfer.fileName
            ?: (metadata?.filename ?: metadata?.requestedDownloads?.firstOrNull()?.filename)?.let {
                File(it).name
            }
    val title = media.title.ifBlank { fileName ?: task.url }
    val totalSize =
        transfer.totalSize
            ?: media.fileSizeApprox
                .takeIf { it > 0 }
                ?.let { stringResource(R.string.approximate_size, it.toFileSizeText()) }
    val size =
        when {
            transfer.downloadedSize != null && totalSize != null ->
                stringResource(R.string.downloaded_of_total, transfer.downloadedSize, totalSize)
            totalSize != null -> totalSize
            else -> stringResource(R.string.unknown)
        }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Icon(
                        Icons.Outlined.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp).size(20.dp),
                    )
                }
                Text(
                    text = stringResource(running.statusLabel),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                )
                IconButton(onClick = onCancel) {
                    Icon(Icons.Outlined.Cancel, stringResource(R.string.cancel))
                }
                IconButton(onClick = onShowActions) {
                    Icon(Icons.Outlined.MoreVert, stringResource(R.string.show_more_actions))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (fileName != null && fileName != title) {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val progress = running.progress
            if (progress in 0f..1f) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.download_transfer_size, size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                transfer.speed?.let { speed ->
                    Text(
                        text = stringResource(R.string.download_transfer_speed, speed),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (progress in 0f..1f) {
                    Text(
                        text = NumberFormat.getPercentInstance().format(progress.toDouble()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
