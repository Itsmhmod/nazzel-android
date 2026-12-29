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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
                NazzelRootShell(viewModel = viewModel)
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
private fun NazzelRootShell(viewModel: NazzelViewModel) {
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        ArchitecturalDotCanvas()

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.railBg.copy(alpha = 0.88f))
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NazzelBrandMark(size = 36.dp)
                            Column {
                                Text(
                                    text = strings.appName,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    letterSpacing = (-0.3).sp
                                )
                                Text(
                                    text = strings.tagline,
                                    color = colors.muted,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 1-Tap Theme Switcher Pill
                            val themeIcon = when (settings.theme) {
                                AppTheme.OBSIDIAN -> Icons.Rounded.DarkMode
                                AppTheme.MIDNIGHT -> Icons.Rounded.NightsStay
                                AppTheme.SNOW -> Icons.Rounded.LightMode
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
                                    contentDescription = "Switch Theme",
                                    tint = colors.accent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            val (pillText, pillColor, pillBg) = when {
                                engine.updatingYtDlp -> Triple(strings.engineUpdating, colors.accent, colors.accentSoft)
                                engine.initializing -> Triple(strings.engineInitializing, colors.warning, colors.warningSoft)
                                engine.initialized -> Triple(strings.engineReady, colors.success, colors.successSoft)
                                else -> Triple(strings.engineError, colors.danger, colors.dangerSoft)
                            }
                            StatusPill(
                                text = pillText,
                                dotColor = pillColor,
                                backgroundColor = pillBg,
                                pulsing = engine.initialized || engine.initializing || engine.updatingYtDlp
                            )
                        }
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
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(220)) +
                            slideInVertically(animationSpec = tween(240)) { it / 28 } +
                            scaleIn(initialScale = 0.985f, animationSpec = tween(220)))
                            .togetherWith(fadeOut(animationSpec = tween(150)))
                    },
                    label = "tabTransition"
                ) { tab ->
                    when (tab) {
                        0 -> HomeScreen(viewModel = viewModel, strings = strings, language = settings.language)
                        1 -> QueueScreen(viewModel = viewModel, strings = strings)
                        2 -> StudioScreen(viewModel = viewModel, strings = strings, language = settings.language)
                        else -> SettingsScreen(viewModel = viewModel, strings = strings)
                    }
                }
            }
        }
    }
}
