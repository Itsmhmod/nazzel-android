package com.itsmhmod.nazzel

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.itsmhmod.nazzel.data.AppTheme
import com.itsmhmod.nazzel.data.DownloadStatus
import com.itsmhmod.nazzel.ui.NazzelViewModel
import com.itsmhmod.nazzel.ui.components.ArchitecturalDotCanvas
import com.itsmhmod.nazzel.ui.components.FloatingGlassNavBar
import com.itsmhmod.nazzel.ui.components.FloatingNavItem
import com.itsmhmod.nazzel.ui.components.NazzelBrandMark
import com.itsmhmod.nazzel.ui.components.StatusPill
import com.itsmhmod.nazzel.ui.components.bounceClick
import com.itsmhmod.nazzel.ui.i18n.stringsFor
import com.itsmhmod.nazzel.ui.screens.HomeScreen
import com.itsmhmod.nazzel.ui.screens.QueueScreen
import com.itsmhmod.nazzel.ui.screens.SettingsScreen
import com.itsmhmod.nazzel.ui.screens.StudioScreen
import com.itsmhmod.nazzel.ui.theme.LocalNazzelColors
import com.itsmhmod.nazzel.ui.theme.NazzelTheme

class MainActivity : ComponentActivity() {

    private val viewModel: NazzelViewModel by viewModels()

    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()
            NazzelTheme(appTheme = settings.theme, language = settings.language) {
                NazzelAdaptiveShell(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                viewModel.handleSharedText(shared)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun NazzelAdaptiveShell(viewModel: NazzelViewModel) {
    val colors = LocalNazzelColors.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val engine by viewModel.engineState.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val toastMsg by viewModel.toastMessage.collectAsState()
    val strings = stringsFor(settings.language)

    LaunchedEffect(toastMsg) {
        if (!toastMsg.isNullOrBlank()) {
            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
            viewModel.consumeToast()
        }
    }

    val activeCount = tasks.count {
        it.status == DownloadStatus.QUEUED ||
            it.status == DownloadStatus.DOWNLOADING ||
            it.status == DownloadStatus.POST_PROCESSING
    }

    val navItems = listOf(
        FloatingNavItem(strings.navDownload, Icons.Rounded.Download),
        FloatingNavItem(strings.navQueue, Icons.AutoMirrored.Rounded.QueueMusic, badgeCount = activeCount),
        FloatingNavItem(strings.navStudio, Icons.Rounded.AutoFixHigh),
        FloatingNavItem(strings.navSettings, Icons.Rounded.Settings)
    )

    val themeIcon = when (settings.theme) {
        AppTheme.OBSIDIAN -> Icons.Rounded.DarkMode
        AppTheme.MIDNIGHT -> Icons.Rounded.NightsStay
        AppTheme.SNOW -> Icons.Rounded.LightMode
    }

    val (pillText, pillColor, pillBg) = when {
        engine.updatingYtDlp -> Triple(strings.engineUpdating, colors.accent, colors.accentSoft)
        engine.initializing -> Triple(strings.engineInitializing, colors.warning, colors.warningSoft)
        engine.initialized -> Triple(strings.engineReady, colors.success, colors.successSoft)
        else -> Triple(strings.engineError, colors.danger, colors.dangerSoft)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        val useRail = maxWidth >= 600.dp
        val isCompactPhone = maxWidth < 360.dp

        ArchitecturalDotCanvas()

        if (useRail) {
            // Tablet / Foldable / Landscape: Desktop-style Nazzel Navigation Rail
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .width(80.dp)
                        .fillMaxHeight()
                        .background(colors.railBg.copy(alpha = 0.94f))
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NazzelBrandMark(size = 38.dp)
                    Spacer(Modifier.height(8.dp))

                    navItems.forEachIndexed { idx, item ->
                        val selected = idx == selectedTab
                        Column(
                            modifier = Modifier
                                .width(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) colors.accentSoft else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (selected) colors.accent.copy(alpha = 0.4f) else Color.Transparent,
                                    RoundedCornerShape(14.dp)
                                )
                                .bounceClick { viewModel.selectTab(idx) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            BadgedBox(badge = {
                                if (item.badgeCount > 0) {
                                    Badge(containerColor = colors.accent, contentColor = colors.bg) {
                                        Text(item.badgeCount.toString(), fontSize = 10.sp)
                                    }
                                }
                            }) {
                                Icon(
                                    item.icon,
                                    contentDescription = item.label,
                                    tint = if (selected) colors.accent else colors.muted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                item.label,
                                color = if (selected) colors.text else colors.muted,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colors.surface2)
                            .border(1.dp, colors.borderStrong, CircleShape)
                            .bounceClick { viewModel.cycleTheme() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(themeIcon, contentDescription = "Theme", tint = colors.accent, modifier = Modifier.size(18.dp))
                    }
                }

                VerticalDivider(color = colors.border, thickness = 1.dp)

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.railBg.copy(alpha = 0.72f))
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.appName, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1)
                            Text(strings.tagline, color = colors.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(12.dp))
                        StatusPill(
                            text = pillText,
                            dotColor = pillColor,
                            backgroundColor = pillBg,
                            pulsing = engine.initialized || engine.initializing || engine.updatingYtDlp
                        )
                    }
                    HorizontalDivider(color = colors.border, thickness = 1.dp)

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(modifier = Modifier.widthIn(max = 820.dp).fillMaxSize()) {
                            TabContentArea(selectedTab, viewModel, strings, settings.language)
                        }
                    }
                }
            }
        } else {
            // Compact & Standard Phones: Responsive TopBar + FloatingGlassNavBar
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.railBg.copy(alpha = 0.92f))
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NazzelBrandMark(size = if (isCompactPhone) 32.dp else 36.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.appName,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompactPhone) 15.sp else 17.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.tagline,
                                    color = colors.muted,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.surface2)
                                    .border(1.dp, colors.borderStrong, CircleShape)
                                    .bounceClick { viewModel.cycleTheme() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = themeIcon,
                                    contentDescription = "Theme",
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            StatusPill(
                                text = if (isCompactPhone && engine.initialized) "OK" else pillText,
                                dotColor = pillColor,
                                backgroundColor = pillBg,
                                pulsing = engine.initialized || engine.initializing || engine.updatingYtDlp
                            )
                        }
                        HorizontalDivider(color = colors.border, thickness = 1.dp)
                    }
                },
                bottomBar = {
                    FloatingGlassNavBar(
                        items = navItems,
                        selectedIndex = selectedTab,
                        onSelect = viewModel::selectTab
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                ) {
                    TabContentArea(selectedTab, viewModel, strings, settings.language)
                }
            }
        }
    }
}

@Composable
private fun TabContentArea(
    selectedTab: Int,
    viewModel: NazzelViewModel,
    strings: com.itsmhmod.nazzel.ui.i18n.Strings,
    language: com.itsmhmod.nazzel.data.AppLanguage
) {
    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
            (fadeIn(animationSpec = tween(200)) + scaleIn(initialScale = 0.985f, animationSpec = tween(200)))
                .togetherWith(fadeOut(animationSpec = tween(140)))
        },
        label = "tabTransition"
    ) { tab ->
        when (tab) {
            0 -> HomeScreen(viewModel = viewModel, strings = strings, language = language)
            1 -> QueueScreen(viewModel = viewModel, strings = strings)
            2 -> StudioScreen(viewModel = viewModel, strings = strings, language = language)
            else -> SettingsScreen(viewModel = viewModel, strings = strings)
        }
    }
}
