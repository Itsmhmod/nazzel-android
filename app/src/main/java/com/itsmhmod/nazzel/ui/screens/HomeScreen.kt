package com.itsmhmod.nazzel.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.itsmhmod.nazzel.data.AppLanguage
import com.itsmhmod.nazzel.data.MediaInfo
import com.itsmhmod.nazzel.data.QualityPreset
import com.itsmhmod.nazzel.engine.StorageHelper
import com.itsmhmod.nazzel.ui.HomeUiState
import com.itsmhmod.nazzel.ui.NazzelViewModel
import com.itsmhmod.nazzel.ui.components.NazzelCard
import com.itsmhmod.nazzel.ui.components.ShimmerAnalyzeSkeleton
import com.itsmhmod.nazzel.ui.components.StatusPill
import com.itsmhmod.nazzel.ui.components.bounceClick
import com.itsmhmod.nazzel.ui.i18n.Strings
import com.itsmhmod.nazzel.ui.theme.LocalNazzelColors

@Composable
fun HomeScreen(
    viewModel: NazzelViewModel,
    strings: Strings,
    language: AppLanguage
) {
    val colors = LocalNazzelColors.current
    val home by viewModel.homeState.collectAsState()
    val engine by viewModel.engineState.collectAsState()
    val clipboard = LocalClipboardManager.current

    // Smart Clipboard Link Detector
    var clipboardUrl by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(home.urlInput) {
        val raw = clipboard.getText()?.text?.trim().orEmpty()
        val match = Regex("https?://\\S+").find(raw)?.value
        clipboardUrl = if (match != null && match != home.urlInput.trim()) match else null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Smart 1-Tap Clipboard Banner
        if (clipboardUrl != null && !home.analyzing) {
            item(key = "clipboard_banner") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick {
                            clipboardUrl?.let { viewModel.handleSharedText(it) }
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.accentSoft,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (language == AppLanguage.ARABIC) "رابط جاهز في الحافظة — اضغط للتحليل الفوري" else "Link detected in clipboard — tap to analyze",
                                color = colors.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = clipboardUrl.orEmpty(),
                                color = colors.text2,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 1. URL Bar + Primary Actions
        item {
            NazzelCard(elevated = true, accentGlow = home.analyzing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = strings.supportedSitesChip,
                        dotColor = colors.accent,
                        backgroundColor = colors.accentSoft,
                        textColor = colors.text2
                    )
                }

                OutlinedTextField(
                    value = home.urlInput,
                    onValueChange = viewModel::updateUrlInput,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(strings.urlPlaceholder, color = colors.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.inputBg,
                        unfocusedContainerColor = colors.inputBg,
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.borderStrong,
                        focusedTextColor = colors.text,
                        unfocusedTextColor = colors.text,
                        cursorColor = colors.accent
                    ),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (home.urlInput.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateUrlInput("") }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = {
                                val text = clipboard.getText()?.text.orEmpty()
                                if (text.isNotBlank()) {
                                    viewModel.handleSharedText(text)
                                }
                            }) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = strings.pasteBtn, tint = colors.accent, modifier = Modifier.size(20.dp))
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.analyzeCurrentUrl() })
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { viewModel.analyzeCurrentUrl() },
                        enabled = !home.analyzing && home.urlInput.isNotBlank() && engine.initialized,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.ctaBg,
                            contentColor = colors.ctaText
                        )
                    ) {
                        if (home.analyzing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.ctaText
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(strings.analyzing, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.analyzeBtn, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.quickDownloadCurrentUrl() },
                        enabled = !home.analyzing && home.urlInput.isNotBlank() && engine.initialized,
                        modifier = Modifier.height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.borderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.text)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.quickDownloadBtn, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }

                AnimatedVisibility(visible = home.analyzeError != null) {
                    Surface(
                        color = colors.dangerSoft,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = home.analyzeError.orEmpty(),
                            color = colors.danger,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // 2. Quality & Format Selector + Smart Automation Toggles
        item {
            NazzelCard {
                Text(strings.qualityLabel, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QualityPreset.entries.forEach { preset ->
                        val selected = home.selectedQuality == preset && home.selectedFormatId == null
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectQuality(preset) },
                            label = {
                                Text(
                                    if (language == AppLanguage.ARABIC) preset.labelAr else preset.labelEn,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (preset.isAudio) Icons.Rounded.MusicNote else Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accentSoft,
                                selectedLabelColor = colors.accent,
                                selectedLeadingIconColor = colors.accent,
                                containerColor = colors.surface2,
                                labelColor = colors.text2,
                                iconColor = colors.muted
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = colors.border,
                                selectedBorderColor = colors.accent
                            )
                        )
                    }
                }

                // Smart Automation Toggles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AutomationChip(
                        label = strings.sponsorBlock,
                        selected = home.sponsorBlock,
                        onClick = { viewModel.toggleSponsorBlock(!home.sponsorBlock) }
                    )
                    AutomationChip(
                        label = strings.embedSubtitles,
                        selected = home.embedSubtitles,
                        onClick = { viewModel.toggleEmbedSubtitles(!home.embedSubtitles) }
                    )
                    AutomationChip(
                        label = strings.splitChapters,
                        selected = home.splitChapters,
                        onClick = { viewModel.toggleSplitChapters(!home.splitChapters) }
                    )
                    AutomationChip(
                        label = strings.useAria2c,
                        selected = home.useAria2c,
                        onClick = { viewModel.toggleUseAria2c(!home.useAria2c) }
                    )
                }
            }
        }

        // 3. Analyzed Result (Shimmer Skeleton -> Single Media OR Power-User Playlist Manager)
        item(key = "media_result_area") {
            val info = home.mediaInfo
            AnimatedContent(
                targetState = Triple(home.analyzing, info?.id, info?.isPlaylist),
                transitionSpec = {
                    (fadeIn(tween(240)) + expandVertically(tween(260)))
                        .togetherWith(fadeOut(tween(160)) + shrinkVertically(tween(180)))
                },
                label = "mediaCardAnim"
            ) { (isAnalyzing, _, _) ->
                when {
                    isAnalyzing -> ShimmerAnalyzeSkeleton()
                    info != null && info.isPlaylist -> PlaylistManagerCard(
                        info = info,
                        home = home,
                        strings = strings,
                        viewModel = viewModel
                    )
                    info != null -> SingleMediaCard(
                        info = info,
                        home = home,
                        strings = strings,
                        viewModel = viewModel
                    )
                    else -> NazzelCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(colors.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = colors.accent)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(strings.shareTipTitle, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(strings.shareTipBody, color = colors.muted, fontSize = 12.sp, lineHeight = 18.sp)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AutomationChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalNazzelColors.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 11.sp) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = colors.successSoft,
            selectedLabelColor = colors.success,
            containerColor = colors.inputBg,
            labelColor = colors.muted
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = colors.border,
            selectedBorderColor = colors.success.copy(alpha = 0.6f)
        )
    )
}

@Composable
private fun SingleMediaCard(
    info: MediaInfo,
    home: HomeUiState,
    strings: Strings,
    viewModel: NazzelViewModel
) {
    val colors = LocalNazzelColors.current
    NazzelCard(elevated = true) {
        if (!info.thumbnail.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.inputBg)
            ) {
                AsyncImage(
                    model = info.thumbnail,
                    contentDescription = info.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(color = Color.Black.copy(alpha = 0.78f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            info.extractor,
                            color = Color(0xFF38BDF8),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    if (info.durationSec != null && info.durationSec > 0) {
                        Surface(color = Color.Black.copy(alpha = 0.78f), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                StorageHelper.formatDuration(info.durationSec),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(info.title, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (info.uploader.isNotBlank()) {
                Text(info.uploader, color = colors.muted, fontSize = 12.sp)
            }
        }

        // Detected formats with real file sizes
        if (info.formats.isNotEmpty()) {
            Text(strings.detectedFormats, color = colors.text2, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = home.selectedFormatId == null,
                    onClick = { viewModel.selectSpecificFormat(null) },
                    label = { Text(strings.autoBestLabel, fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accentSoft,
                        selectedLabelColor = colors.accent,
                        selectedLeadingIconColor = colors.accent,
                        containerColor = colors.inputBg,
                        labelColor = colors.muted
                    )
                )
                info.formats.forEach { fmt ->
                    val sizeText = StorageHelper.formatBytes(fmt.filesizeBytes)
                    val selected = home.selectedFormatId == fmt.formatId
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectSpecificFormat(fmt.formatId) },
                        label = {
                            Text(
                                if (sizeText != "—") "${fmt.label} ($sizeText)" else fmt.label,
                                fontSize = 11.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accentSoft,
                            selectedLabelColor = colors.accent,
                            containerColor = colors.inputBg,
                            labelColor = colors.text2
                        )
                    )
                }
            }
        }

        Button(
            onClick = { viewModel.enqueueAnalyzedMedia() },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.downloadNowBtn, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun PlaylistManagerCard(
    info: MediaInfo,
    home: HomeUiState,
    strings: Strings,
    viewModel: NazzelViewModel
) {
    val colors = LocalNazzelColors.current
    val filteredEntries = info.playlistEntries.filter {
        home.playlistSearch.isBlank() || it.title.contains(home.playlistSearch, ignoreCase = true)
    }.let { if (home.reversedOrder) it.reversed() else it }

    val selectedCount = home.selectedEntryIds.size
    val folderPreview = if (home.numberedFolders) {
        "Downloads/Nazzel/${StorageHelper.sanitizeFileName(info.title, "Playlist")}/01 - ..."
    } else {
        "Downloads/Nazzel/..."
    }

    NazzelCard(elevated = true) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = colors.accent, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(info.title, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${strings.playlistDetected} · ${info.playlistEntries.size} ${strings.videosCount} · ${StorageHelper.formatDuration(info.durationSec)}",
                    color = colors.muted,
                    fontSize = 12.sp
                )
            }
        }

        // Numbered Folder switch + live save path preview
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.inputBg)
                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = colors.accent, modifier = Modifier.size(15.dp))
                    Text(strings.numberedFolders, color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "${strings.savePathPreview}: $folderPreview",
                    color = colors.muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = home.numberedFolders,
                onCheckedChange = viewModel::toggleNumberedFolders,
                colors = SwitchDefaults.colors(checkedThumbColor = colors.ctaText, checkedTrackColor = colors.accent)
            )
        }

        // Range Picker + Search
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = home.rangeFrom,
                onValueChange = viewModel::updateRangeFrom,
                label = { Text(strings.rangeFrom, fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            )
            OutlinedTextField(
                value = home.rangeTo,
                onValueChange = viewModel::updateRangeTo,
                label = { Text(strings.rangeTo, fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            )
            OutlinedButton(
                onClick = viewModel::applyPlaylistRange,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(52.dp)
            ) {
                Text(strings.applyRange, fontSize = 12.sp)
            }
        }

        OutlinedTextField(
            value = home.playlistSearch,
            onValueChange = viewModel::updatePlaylistSearch,
            placeholder = { Text(strings.searchPlaylist, fontSize = 12.sp, color = colors.muted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp)) }
        )

        // Quick selection bar: All / Invert / Reverse
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = viewModel::selectAllPlaylistEntries, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
                Text(strings.selectAll, fontSize = 11.sp)
            }
            OutlinedButton(onClick = viewModel::invertPlaylistSelection, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
                Text(strings.invertSelection, fontSize = 11.sp)
            }
            OutlinedButton(onClick = viewModel::toggleReversePlaylistOrder, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
                Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.reverseOrder, fontSize = 11.sp)
            }
        }

        // Scrollable compact list of playlist entries
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 280.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.inputBg)
                .border(1.dp, colors.border, RoundedCornerShape(10.dp)),
            contentPadding = PaddingValues(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(filteredEntries, key = { "${it.index}_${it.id}" }) { entry ->
                val checked = entry.id in home.selectedEntryIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (checked) colors.accentSoft.copy(alpha = 0.55f) else Color.Transparent)
                        .clickable { viewModel.togglePlaylistEntry(entry.id) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = if (checked) colors.accent else colors.muted,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        String.format("%02d", entry.index),
                        color = colors.muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        entry.title,
                        color = colors.text,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (entry.durationSec != null && entry.durationSec > 0) {
                        Text(StorageHelper.formatDuration(entry.durationSec), color = colors.muted, fontSize = 11.sp)
                    }
                }
            }
        }

        Button(
            onClick = { viewModel.enqueueAnalyzedMedia() },
            enabled = selectedCount > 0,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("${strings.addSelectedToQueue} ($selectedCount)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}
