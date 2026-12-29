package com.itsmhmod.nazzel.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.itsmhmod.nazzel.data.DownloadStatus
import com.itsmhmod.nazzel.data.DownloadTask
import com.itsmhmod.nazzel.data.HistoryItem
import com.itsmhmod.nazzel.engine.StorageHelper
import com.itsmhmod.nazzel.ui.NazzelViewModel
import com.itsmhmod.nazzel.ui.components.NazzelCard
import com.itsmhmod.nazzel.ui.components.StatusPill
import com.itsmhmod.nazzel.ui.i18n.Strings
import com.itsmhmod.nazzel.ui.theme.LocalNazzelColors

@Composable
fun QueueScreen(
    viewModel: NazzelViewModel,
    strings: Strings
) {
    val colors = LocalNazzelColors.current
    val context = LocalContext.current
    val tasks by viewModel.tasks.collectAsState()
    val history by viewModel.history.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Active Queue Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.activeQueue, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (tasks.any { it.status == DownloadStatus.COMPLETED || it.status == DownloadStatus.FAILED || it.status == DownloadStatus.CANCELED }) {
                    TextButton(onClick = viewModel::clearCompletedTasks) {
                        Text(strings.clearCompleted, color = colors.accent, fontSize = 12.sp)
                    }
                }
            }
        }

        if (tasks.isEmpty()) {
            item {
                NazzelCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = colors.muted)
                        Text(strings.noActiveDownloads, color = colors.muted, fontSize = 13.sp)
                    }
                }
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                QueueTaskCard(
                    task = task,
                    strings = strings,
                    onCancel = { viewModel.cancelTask(task.id) },
                    onRetry = { viewModel.retryTask(task.id) },
                    onOpen = {
                        task.publicUriString?.let { uri ->
                            StorageHelper.openMediaUri(context, uri, StorageHelper.guessMimeType(task.publicDisplayPath ?: "file.mp4"))
                        }
                    },
                    onShare = {
                        task.publicUriString?.let { uri ->
                            StorageHelper.shareMediaUri(context, uri, StorageHelper.guessMimeType(task.publicDisplayPath ?: "file.mp4"), task.config.title)
                        }
                    }
                )
            }
        }

        // History Section Header
        item {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${strings.historyTitle} (${history.size})", color = colors.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (history.isNotEmpty()) {
                    TextButton(onClick = viewModel::clearHistory) {
                        Text(strings.clearHistory, color = colors.danger, fontSize = 12.sp)
                    }
                }
            }
        }

        if (history.isEmpty()) {
            item {
                NazzelCard {
                    Text(strings.noHistoryYet, color = colors.muted, fontSize = 13.sp)
                }
            }
        } else {
            items(history, key = { it.id }) { item ->
                HistoryItemCard(
                    item = item,
                    strings = strings,
                    onOpen = {
                        item.uriString?.let { StorageHelper.openMediaUri(context, it, item.mimeType) }
                    },
                    onShare = {
                        item.uriString?.let { StorageHelper.shareMediaUri(context, it, item.mimeType, item.title) }
                    },
                    onDelete = { viewModel.removeHistoryItem(item.id) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QueueTaskCard(
    task: DownloadTask,
    strings: Strings,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit
) {
    val colors = LocalNazzelColors.current
    val (statusLabel, dotColor, bgColor) = when (task.status) {
        DownloadStatus.QUEUED -> Triple(strings.statusQueued, colors.muted, colors.surface2)
        DownloadStatus.DOWNLOADING -> Triple(strings.statusDownloading, colors.accent, colors.accentSoft)
        DownloadStatus.POST_PROCESSING -> Triple(strings.statusProcessing, colors.warning, colors.warningSoft)
        DownloadStatus.COMPLETED -> Triple(strings.statusCompleted, colors.success, colors.successSoft)
        DownloadStatus.FAILED -> Triple(strings.statusFailed, colors.danger, colors.dangerSoft)
        DownloadStatus.CANCELED -> Triple(strings.statusCanceled, colors.muted, colors.surface2)
    }

    val isActive = task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.POST_PROCESSING
    val animatedProgress by animateFloatAsState(
        targetValue = (task.progress / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320),
        label = "dlProgress"
    )

    NazzelCard(elevated = isActive, accentGlow = isActive) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                task.config.title,
                color = colors.text,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            StatusPill(text = statusLabel, dotColor = dotColor, backgroundColor = bgColor, pulsing = isActive)
        }

        if (isActive) {
            if (task.progress > 0f) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                    color = if (task.status == DownloadStatus.POST_PROCESSING) colors.warning else colors.accent,
                    trackColor = colors.surface2
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                    color = colors.accent,
                    trackColor = colors.surface2
                )
            }
            val metricsLine = when {
                task.status == DownloadStatus.POST_PROCESSING -> strings.statusProcessing
                else -> listOfNotNull(
                    task.speedText.takeIf { it.isNotBlank() },
                    task.totalSizeText.takeIf { it.isNotBlank() },
                    task.etaText.takeIf { it.isNotBlank() }?.let { "ETA $it" }
                ).joinToString(" · ").ifBlank { strings.statusDownloading }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    metricsLine,
                    color = colors.muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (task.progress > 0f) {
                    Text(
                        "${task.progress.toInt()}%",
                        color = colors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (task.errorMessage != null) {
            val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
            androidx.compose.material3.Surface(
                color = colors.dangerSoft,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        task.errorMessage,
                        color = colors.danger,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(task.errorMessage))
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            androidx.compose.material.icons.Icons.Rounded.ContentCopy,
                            contentDescription = "Copy error",
                            tint = colors.danger,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        if (task.publicDisplayPath != null && task.status == DownloadStatus.COMPLETED) {
            Text(
                "${task.publicDisplayPath} · ${StorageHelper.formatBytes(task.fileSizeBytes)}",
                color = colors.muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (task.status == DownloadStatus.QUEUED || isActive) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.danger, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.cancel, color = colors.danger, fontSize = 12.sp)
                }
            }
            if (task.status == DownloadStatus.FAILED || task.status == DownloadStatus.CANCELED) {
                OutlinedButton(
                    onClick = onRetry,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.retry, fontSize = 12.sp)
                }
            }
            if (task.status == DownloadStatus.COMPLETED && task.publicUriString != null) {
                OutlinedButton(onClick = onOpen, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.openFile, fontSize = 12.sp)
                }
                OutlinedButton(onClick = onShare, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.shareFile, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun HistoryItemCard(
    item: HistoryItem,
    strings: Strings,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalNazzelColors.current
    NazzelCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface2),
                contentAlignment = Alignment.Center
            ) {
                if (!item.thumbnail.isNullOrBlank()) {
                    AsyncImage(
                        model = item.thumbnail,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        if (item.isStudioOutput) Icons.Rounded.AutoFixHigh else Icons.Rounded.VideoFile,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.title, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${item.formatLabel} · ${StorageHelper.formatBytes(item.fileSizeBytes)}",
                    color = colors.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    item.displayPath,
                    color = colors.muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.muted, modifier = Modifier.size(20.dp))
            }
        }

        if (item.uriString != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpen,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.openFile, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.shareFile, fontSize = 12.sp)
                }
            }
        }
    }
}
