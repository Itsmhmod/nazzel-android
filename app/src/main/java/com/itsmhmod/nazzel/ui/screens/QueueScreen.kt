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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import coil.request.ImageRequest
import com.itsmhmod.nazzel.data.AppLanguage
import com.itsmhmod.nazzel.data.DownloadStatus
import com.itsmhmod.nazzel.data.DownloadTask
import com.itsmhmod.nazzel.data.HistoryItem
import com.itsmhmod.nazzel.engine.ErrorActionType
import com.itsmhmod.nazzel.engine.FriendlyErrorMapper
import com.itsmhmod.nazzel.engine.StorageHelper
import com.itsmhmod.nazzel.ui.NazzelViewModel
import com.itsmhmod.nazzel.ui.components.AppleSegmentedControl
import com.itsmhmod.nazzel.ui.components.FriendlyErrorBanner
import com.itsmhmod.nazzel.ui.components.GradientProgressBar
import com.itsmhmod.nazzel.ui.components.LtrBox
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
    val settings by viewModel.settings.collectAsState()
    val waitingForWifi by viewModel.waitingForWifi.collectAsState()
    val isAr = settings.language == AppLanguage.ARABIC

    var sectionTab by rememberSaveable { mutableIntStateOf(if (tasks.isNotEmpty()) 0 else 1) }
    var libraryQuery by remember { mutableStateOf("") }
    var libraryFilter by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Video, 2=Audio, 3=Studio

    val filteredHistory = remember(history, libraryQuery, libraryFilter) {
        history.filter { item ->
            val matchesFilter = when (libraryFilter) {
                1 -> item.mimeType.startsWith("video/") && !item.isStudioOutput
                2 -> item.mimeType.startsWith("audio/")
                3 -> item.isStudioOutput
                else -> true
            }
            val matchesQuery = libraryQuery.isBlank() ||
                item.title.contains(libraryQuery, ignoreCase = true) ||
                item.formatLabel.contains(libraryQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "queue_segment") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isAr) "التحميلات والمكتبة" else "Downloads & Library",
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                AppleSegmentedControl(
                    options = listOf(
                        "${if (isAr) "النشطة" else "Active"} (${tasks.size})",
                        "${if (isAr) "المكتبة" else "Library"} (${history.size})"
                    ),
                    selectedIndex = sectionTab,
                    onSelect = { sectionTab = it }
                )
            }
        }

        if (sectionTab == 0) {
            if (waitingForWifi) {
                item(key = "wifi_wait_banner") {
                    Surface(
                        color = colors.warningSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isAr) "التحميل متوقف مؤقتًا بانتظار الواي فاي — سيستكمل تلقائيًا فور الاتصال"
                            else "Paused waiting for Wi-Fi — downloads will auto-resume when connected",
                            color = colors.warning,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (tasks.any { it.status == DownloadStatus.COMPLETED || it.status == DownloadStatus.FAILED || it.status == DownloadStatus.CANCELED }) {
                item(key = "clear_done_row") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = viewModel::clearCompletedTasks) {
                            Text(strings.clearCompleted, color = colors.accent, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (tasks.isEmpty()) {
                item(key = "empty_queue") {
                    EmptyStateCard(
                        icon = Icons.Rounded.DownloadDone,
                        title = strings.noActiveDownloads,
                        subtitle = if (isAr) "أي تحميل تبدأه هيظهر هنا بتقدم حي والسرعة والوقت المتبقي." else "Active downloads appear here with live speed, size, and ETA."
                    )
                }
            } else {
                items(tasks, key = { it.id }) { task ->
                    Box(modifier = Modifier.animateItem()) {
                        QueueTaskCard(
                            task = task,
                            strings = strings,
                            language = settings.language,
                            onCancel = { viewModel.cancelTask(task.id) },
                            onRetry = { viewModel.retryTask(task.id) },
                            onUpdateEngine = { viewModel.updateYtDlpEngine() },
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
            }
        } else {
            if (history.isNotEmpty()) {
                item(key = "library_search_and_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = libraryQuery,
                            onValueChange = { libraryQuery = it },
                            placeholder = { Text(if (isAr) "ابحث في مكتبتك..." else "Search your library...", fontSize = 13.sp, color = colors.muted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp)) },
                            trailingIcon = if (libraryQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { libraryQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.muted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            } else null,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.surface,
                                unfocusedContainerColor = colors.surface,
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.border
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                0 to (if (isAr) "الكل" else "All"),
                                1 to (if (isAr) "فيديو" else "Video"),
                                2 to (if (isAr) "صوت" else "Audio"),
                                3 to (if (isAr) "الاستوديو" else "Studio")
                            ).forEach { (idx, label) ->
                                androidx.compose.material3.FilterChip(
                                    selected = libraryFilter == idx,
                                    onClick = { libraryFilter = idx },
                                    label = { Text(label, fontSize = 11.sp, maxLines = 1, softWrap = false) },
                                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.accentSoft,
                                        selectedLabelColor = colors.accent,
                                        containerColor = colors.surface,
                                        labelColor = colors.text2
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (history.isNotEmpty()) {
                item(key = "clear_hist_row") {
                    var showClearConfirm by remember { mutableStateOf(false) }
                    if (showClearConfirm) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { showClearConfirm = false },
                            containerColor = colors.surface,
                            titleContentColor = colors.text,
                            textContentColor = colors.text2,
                            title = { Text(if (isAr) "مسح سجل المكتبة؟" else "Clear Library History?", fontWeight = FontWeight.Bold) },
                            text = {
                                Text(
                                    if (isAr) "سيتم مسح القائمة من التطبيق فقط، ولن يتم حذف الملفات المحفوظة على جهازك."
                                    else "This clears the list inside Nazzel only. Your saved files in Gallery/Music will remain untouched."
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    showClearConfirm = false
                                    viewModel.clearHistory()
                                }) {
                                    Text(if (isAr) "مسح" else "Clear", color = colors.danger, fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showClearConfirm = false }) {
                                    Text(strings.cancel, color = colors.muted)
                                }
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LtrBox {
                            Text("Movies/Nazzel · Music/Nazzel", color = colors.muted, fontSize = 11.sp)
                        }
                        TextButton(onClick = { showClearConfirm = true }) {
                            Text(strings.clearHistory, color = colors.danger, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (filteredHistory.isEmpty()) {
                item(key = "empty_library") {
                    EmptyStateCard(
                        icon = Icons.Rounded.FolderOpen,
                        title = if (isAr) "المكتبة فارغة" else "Library is empty",
                        subtitle = strings.noHistoryYet
                    )
                }
            } else {
                items(filteredHistory, key = { it.id }) { item ->
                    Box(modifier = Modifier.animateItem()) {
                        HistoryItemCard(
                            item = item,
                            strings = strings,
                            onOpen = {
                                val ok = item.uriString?.let { StorageHelper.openMediaUri(context, it, item.mimeType) } ?: false
                                if (!ok) {
                                    viewModel.showToast(
                                        if (isAr) "الملف لم يعد موجودًا على جهازك — يمكنك إزالته من السجل"
                                        else "File is no longer on your device — you can remove it from history"
                                    )
                                }
                            },
                            onShare = {
                                val ok = item.uriString?.let { StorageHelper.shareMediaUri(context, it, item.mimeType, item.title) } ?: false
                                if (!ok) {
                                    viewModel.showToast(
                                        if (isAr) "الملف لم يعد موجودًا على جهازك"
                                        else "File is no longer on your device"
                                    )
                                }
                            },
                            onDelete = { viewModel.removeHistoryItem(item.id) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    val colors = LocalNazzelColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.surface2),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = colors.muted, modifier = Modifier.size(24.dp))
            }
            Text(title, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = colors.muted, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun QueueTaskCard(
    task: DownloadTask,
    strings: Strings,
    language: AppLanguage,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onUpdateEngine: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit
) {
    val colors = LocalNazzelColors.current
    val isAr = language == AppLanguage.ARABIC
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
            GradientProgressBar(
                progress = if (task.progress > 0f) animatedProgress else 0f,
                isPostProcessing = task.status == DownloadStatus.POST_PROCESSING
            )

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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LtrBox(modifier = Modifier.weight(1f)) {
                    Text(metricsLine, color = colors.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (task.progress > 0f) {
                    LtrBox {
                        Text("${task.progress.toInt()}%", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (task.errorMessage != null) {
            val friendly = FriendlyErrorMapper.map(task.errorMessage, language)
            FriendlyErrorBanner(
                error = friendly,
                isArabic = isAr,
                onAction = when (friendly.actionType) {
                    ErrorActionType.UPDATE_ENGINE -> onUpdateEngine
                    ErrorActionType.RETRY -> onRetry
                    ErrorActionType.NONE -> null
                }
            )
        }

        if (task.publicDisplayPath != null && task.status == DownloadStatus.COMPLETED) {
            LtrBox {
                Text(
                    "${task.publicDisplayPath} · ${StorageHelper.formatBytes(task.fileSizeBytes)}",
                    color = colors.muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2),
                    contentAlignment = Alignment.Center
                ) {
                    if (!item.thumbnail.isNullOrBlank()) {
                        val ctx = LocalContext.current
                        AsyncImage(
                            model = ImageRequest.Builder(ctx)
                                .data(item.thumbnail)
                                .crossfade(260)
                                .build(),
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
                    LtrBox {
                        Text(
                            "${item.formatLabel} · ${StorageHelper.formatBytes(item.fileSizeBytes)}",
                            color = colors.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    LtrBox {
                        Text(item.displayPath, color = colors.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.muted, modifier = Modifier.size(19.dp))
                }
            }

            if (item.uriString != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpen,
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 7.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.openFile, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onShare,
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 7.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.shareFile, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
