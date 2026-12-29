package com.itsmhmod.nazzel.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itsmhmod.nazzel.BuildConfig
import com.itsmhmod.nazzel.data.AppLanguage
import com.itsmhmod.nazzel.data.AppTheme
import com.itsmhmod.nazzel.ui.NazzelViewModel
import com.itsmhmod.nazzel.ui.components.NazzelCard
import com.itsmhmod.nazzel.ui.components.StatusPill
import com.itsmhmod.nazzel.ui.components.bounceClick
import com.itsmhmod.nazzel.ui.i18n.Strings
import com.itsmhmod.nazzel.ui.theme.LocalNazzelColors

@Composable
fun SettingsScreen(
    viewModel: NazzelViewModel,
    strings: Strings
) {
    val colors = LocalNazzelColors.current
    val settings by viewModel.settings.collectAsState()
    val engine by viewModel.engineState.collectAsState()
    var cookiesDraft by remember(settings.cookiesContent) { mutableStateOf(settings.cookiesContent) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.settingsTitle, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }

        // 1. 3 Harmonized Themes
        item {
            NazzelCard(elevated = true) {
                Text(strings.appearanceSection, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemeOptionCard(
                        name = strings.themeObsidian,
                        bgPreview = Color(0xFF09090B),
                        surfacePreview = Color(0xFF18181C),
                        accentPreview = Color(0xFF38BDF8),
                        selected = settings.theme == AppTheme.OBSIDIAN,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTheme(AppTheme.OBSIDIAN) }
                    )
                    ThemeOptionCard(
                        name = strings.themeMidnight,
                        bgPreview = Color(0xFF0B0F19),
                        surfacePreview = Color(0xFF1A2336),
                        accentPreview = Color(0xFF38BDF8),
                        selected = settings.theme == AppTheme.MIDNIGHT,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTheme(AppTheme.MIDNIGHT) }
                    )
                    ThemeOptionCard(
                        name = strings.themeSnow,
                        bgPreview = Color(0xFFF6F7F9),
                        surfacePreview = Color(0xFFFFFFFF),
                        accentPreview = Color(0xFF0284C7),
                        selected = settings.theme == AppTheme.SNOW,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTheme(AppTheme.SNOW) }
                    )
                }
            }
        }

        // 2. Language & RTL Toggle
        item {
            NazzelCard {
                Text(strings.languageSection, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = settings.language == AppLanguage.ARABIC,
                        onClick = { viewModel.setLanguage(AppLanguage.ARABIC) },
                        label = { Text("العربية (RTL)", fontWeight = FontWeight.SemiBold) }
                    )
                    FilterChip(
                        selected = settings.language == AppLanguage.ENGLISH,
                        onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) },
                        label = { Text("English (LTR)", fontWeight = FontWeight.SemiBold) }
                    )
                }
            }
        }

        // 3. Engine & Self-Repair
        item {
            NazzelCard {
                Text(strings.engineSection, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)

                EngineStatusRow("yt-dlp", engine.ytDlpVersion, engine.initialized)
                EngineStatusRow("FFmpeg 7.1", if (engine.ffmpegAvailable) "Ready" else "Unavailable", engine.ffmpegAvailable)
                EngineStatusRow("FFprobe", if (engine.ffprobeAvailable) "Ready" else "Unavailable", engine.ffprobeAvailable)
                EngineStatusRow("aria2c", if (engine.aria2cAvailable) "Ready" else "Optional", engine.aria2cAvailable)

                SettingsToggleRow(
                    label = if (settings.language == AppLanguage.ARABIC) "قناة Nightly (أحدث إصلاحات تيك توك ويوتيوب)" else "Nightly Channel (fastest TikTok/YouTube fixes)",
                    checked = settings.useNightlyChannel,
                    onCheckedChange = viewModel::setUseNightlyChannel
                )

                if (engine.statusMessage != null) {
                    Text(engine.statusMessage!!, color = colors.accent, fontSize = 12.sp)
                }
                if (engine.error != null) {
                    Text(engine.error!!, color = colors.danger, fontSize = 12.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.updateYtDlpEngine() },
                        enabled = !engine.updatingYtDlp && !engine.initializing,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
                    ) {
                        if (engine.updatingYtDlp) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.ctaText)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.engineUpdating, fontSize = 12.sp)
                        } else {
                            Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.engineUpdateBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.reinitializeEngine() },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // 4. Default Automation Options
        item {
            NazzelCard {
                Text(strings.defaultsSection, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                SettingsToggleRow(strings.sponsorBlock, settings.sponsorBlock, viewModel::setDefaultSponsorBlock)
                SettingsToggleRow(strings.embedSubtitles, settings.embedSubtitles, viewModel::setDefaultEmbedSubs)
                SettingsToggleRow(strings.useAria2c, settings.useAria2c, viewModel::setDefaultAria2c)
            }
        }

        // 5. Optional Cookies
        item {
            NazzelCard {
                Text(strings.cookiesSection, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                OutlinedTextField(
                    value = cookiesDraft,
                    onValueChange = { cookiesDraft = it },
                    placeholder = { Text(strings.cookiesHint, fontSize = 12.sp, color = colors.muted) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedButton(
                    onClick = { viewModel.saveCookies(cookiesDraft) },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(strings.saveCookiesBtn, fontSize = 12.sp)
                }
            }
        }

        // 6. Storage & Cache Cleanup
        item {
            var cacheLabel by remember { mutableStateOf(viewModel.getCacheSizeText()) }
            NazzelCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (settings.language == AppLanguage.ARABIC) "التخزين والملفات المؤقتة" else "Storage & Temp Cache",
                            color = colors.text,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            if (settings.language == AppLanguage.ARABIC) "الملفات المؤقتة: $cacheLabel · الحفظ في Downloads/Nazzel" else "Temp cache: $cacheLabel · Saved in Downloads/Nazzel",
                            color = colors.muted,
                            fontSize = 11.sp
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.clearTempCache()
                            cacheLabel = viewModel.getCacheSizeText()
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            if (settings.language == AppLanguage.ARABIC) "تنظيف" else "Clean",
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // 7. About
        item {
            NazzelCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.aboutSection, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    StatusPill(
                        text = "v${BuildConfig.VERSION_NAME}",
                        dotColor = colors.accent,
                        backgroundColor = colors.accentSoft
                    )
                }
                Text(strings.aboutDesc, color = colors.muted, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ThemeOptionCard(
    name: String,
    bgPreview: Color,
    surfacePreview: Color,
    accentPreview: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalNazzelColors.current
    Surface(
        modifier = modifier
            .bounceClick(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = colors.inputBg,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.accent else colors.border)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bgPreview)
                    .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                    .padding(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(surfacePreview)
                        .align(Alignment.TopStart)
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentPreview)
                        .align(Alignment.BottomEnd)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(13.dp))
                }
                Text(
                    name,
                    color = colors.text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EngineStatusRow(label: String, value: String, ok: Boolean) {
    val colors = LocalNazzelColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(
            value,
            color = if (ok) colors.success else colors.muted,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SettingsToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = LocalNazzelColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = colors.text2, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = colors.ctaText, checkedTrackColor = colors.accent)
        )
    }
}
