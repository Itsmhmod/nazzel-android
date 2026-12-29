package com.itsmhmod.nazzel.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
    val keyboard = LocalSoftwareKeyboardController.current

    val info = home.mediaInfo
    val filteredPlaylistEntries = if (info != null && info.isPlaylist) {
        info.playlistEntries.filter {
            home.playlistSearch.isBlank() || it.title.contains(home.playlistSearch, ignoreCase = true)
        }.let { if (home.reversedOrder) it.reversed() else it }
    } else emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. URL Bar + Primary Actions (Zero clipboard auto-read spam!)
        item(key = "url_card") {
            NazzelCard(elevated = true, accentGlow = home.analyzing) {
                StatusPill(
                    text = strings.supportedSitesChip,
                    dotColor = colors.accent,
                    backgroundColor = colors.accentSoft,
                    textColor = colors.text2
                )

                OutlinedTextField(
                    value = home.urlInput,
                    onValueChange = viewModel::updateUrlInput,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            strings.urlPlaceholder,
                            color = colors.muted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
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
                                    keyboard?.hide()
                                    viewModel.handleSharedText(text)
                                }
                            }) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = strings.pasteBtn, tint = colors.accent, modifier = Modifier.size(20.dp))
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        keyboard?.hide()
                        viewModel.analyzeCurrentUrl()
                    })
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            keyboard?.hide()
                            viewModel.analyzeCurrentUrl()
                        },
                        enabled = !home.analyzing && home.urlInput.isNotBlank() && engine.initialized,
                        modifier = Modifier.weight(1.15f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.ctaBg,
                            contentColor = colors.ctaText
                        )
                    ) {
                        if (home.analyzing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(17.dp),
                                strokeWidth = 2.dp,
                                color = colors.ctaText
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.analyzing, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.analyzeBtn, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            keyboard?.hide()
                            viewModel.quickDownloadCurrentUrl()
                        },
                        enabled = !home.analyzing && home.urlInput.isNotBlank() && engine.initialized,
                        modifier = Modifier.weight(0.95f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        border = BorderStroke(1.dp, colors.borderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.text)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = colors.accent, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.quickDownloadBtn, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }

                AnimatedVisibility(visible = home.analyzeError != null) {
                    Surface(
                        color = colors.dangerSoft,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = home.analyzeError.orEmpty(),
                            color = colors.danger,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // 2. Quality & Format Selector + Smart Automation Toggles
        item(key = "quality_card") {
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
                                    maxLines = 1,
                                    softWrap = false,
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AutomationChip(strings.sponsorBlock, home.sponsorBlock) { viewModel.toggleSponsorBlock(!home.sponsorBlock) }
                    AutomationChip(strings.embedSubtitles, home.embedSubtitles) { viewModel.toggleEmbedSubtitles(!home.embedSubtitles) }
                    AutomationChip(strings.splitChapters, home.splitChapters) { viewModel.toggleSplitChapters(!home.splitChapters) }
                    AutomationChip(strings.useAria2c, home.useAria2c) { viewModel.toggleUseAria2c(!home.useAria2c) }
                }
            }
        }

        // 3. Result Area: Shimmer / Single Video / Flat Non-Nested Playlist Manager / Share Tip
        when {
            home.analyzing -> {
                item(key = "shimmer_loading") {
                    ShimmerAnalyzeSkeleton()
                }
            }
            info != null && !info.isPlaylist -> {
                item(key = "single_${info.id}") {
                    SingleMediaCard(info = info, home = home, strings = strings, viewModel = viewModel)
                }
            }
            info != null && info.isPlaylist -> {
                item(key = "playlist_header_${info.id}") {
                    PlaylistControlsCard(info = info, home = home, strings = strings, viewModel = viewModel)
                }
                // Direct items in parent LazyColumn -> silky 120Hz scrolling with zero nested-scroll conflict!
                items(filteredPlaylistEntries, key = { "pl_${it.index}_${it.id}" }) { entry ->
                    val checked = entry.id in home.selectedEntryIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.togglePlaylistEntry(entry.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (checked) colors.accentSoft.copy(alpha = 0.45f) else colors.surface,
                        border = BorderStroke(1.dp, if (checked) colors.accent.copy(alpha = 0.45f) else colors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                fontSize = 13.sp,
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
            }
            else -> {
                item(key = "share_tip") {
                    NazzelCard {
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

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun AutomationChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalNazzelColors.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 11.sp, maxLines = 1, softWrap = false) },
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
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.inputBg)
            ) {
                AsyncImage(
                    model = info.thumbnail,
                    contentDescription = info.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(color = Color.Black.copy(alpha = 0.78f), shape = RoundedCornerShape(7.dp)) {
                        Text(
                            info.extractor,
                            color = Color(0xFF38BDF8),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (info.durationSec != null && info.durationSec > 0) {
                        Surface(color = Color.Black.copy(alpha = 0.78f), shape = RoundedCornerShape(7.dp)) {
                            Text(
                                StorageHelper.formatDuration(info.durationSec),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(info.title, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (info.uploader.isNotBlank()) {
                Text(info.uploader, color = colors.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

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
                    label = { Text(strings.autoBestLabel, fontSize = 11.sp, maxLines = 1, softWrap = false) },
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
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false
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
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.downloadNowBtn, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun PlaylistControlsCard(
    info: MediaInfo,
    home: HomeUiState,
    strings: Strings,
    viewModel: NazzelViewModel
) {
    val colors = LocalNazzelColors.current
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.inputBg)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = colors.accent, modifier = Modifier.size(15.dp))
                    Text(strings.numberedFolders, color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                modifier = Modifier.heightIn(min = 52.dp),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Text(strings.applyRange, fontSize = 11.sp, maxLines = 1, softWrap = false)
            }
        }

        OutlinedTextField(
            value = home.playlistSearch,
            onValueChange = viewModel::updatePlaylistSearch,
            placeholder = { Text(strings.searchPlaylist, fontSize = 12.sp, color = colors.muted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp)) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = viewModel::selectAllPlaylistEntries, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)) {
                Text(strings.selectAll, fontSize = 11.sp, maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = viewModel::invertPlaylistSelection, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)) {
                Text(strings.invertSelection, fontSize = 11.sp, maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = viewModel::toggleReversePlaylistOrder, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)) {
                Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text(strings.reverseOrder, fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }

        Button(
            onClick = { viewModel.enqueueAnalyzedMedia() },
            enabled = selectedCount > 0,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("${strings.addSelectedToQueue} ($selectedCount)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}
