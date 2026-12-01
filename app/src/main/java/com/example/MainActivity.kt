package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.GalleryScreen
import com.example.ui.RenderStudioViewModel
import com.example.ui.StudioScreen
import com.example.ui.StudioTab
import com.example.ui.StudioUiEvent
import com.example.ui.components.FullscreenCompareDialog
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.Forma3DTheme
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.RayCyan
import com.example.ui.theme.StudioObsidianBg
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge display
        enableEdgeToEdge()

        setContent {
            Forma3DTheme {
                Forma3DApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Forma3DApp(
    viewModel: RenderStudioViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val historyRecords by viewModel.renderHistory.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onUserImageSelected(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is StudioUiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.text)
                }

                is StudioUiEvent.ShareImage -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, event.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(
                        Intent.createChooser(shareIntent, "Bagikan Hasil Render 3D")
                    )
                }
            }
        }
    }

    // Return to Studio tab on Back press if currently in Gallery tab
    BackHandler(enabled = uiState.activeTab == StudioTab.GALLERY) {
        viewModel.selectTab(StudioTab.STUDIO)
    }

    val launchPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 720.dp

        Scaffold(
            containerColor = StudioObsidianBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = StudioObsidianBg.copy(alpha = 0.96f),
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = AmberContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.ViewInAr,
                                        contentDescription = null,
                                        tint = AmberGlow,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = stringResource(R.string.studio_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RayCyan
                                )
                            }
                        }
                    },
                    modifier = Modifier.statusBarsPadding()
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = StudioSurface,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        NavigationBarItem(
                            selected = uiState.activeTab == StudioTab.STUDIO,
                            onClick = { viewModel.selectTab(StudioTab.STUDIO) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeTab == StudioTab.STUDIO) {
                                        Icons.Rounded.AutoFixHigh
                                    } else {
                                        Icons.Outlined.AutoFixHigh
                                    },
                                    contentDescription = stringResource(R.string.nav_studio)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_studio)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AmberGlow,
                                selectedTextColor = OnAmberContainer,
                                indicatorColor = AmberContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("nav_tab_studio")
                        )

                        NavigationBarItem(
                            selected = uiState.activeTab == StudioTab.GALLERY,
                            onClick = { viewModel.selectTab(StudioTab.GALLERY) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeTab == StudioTab.GALLERY) {
                                        Icons.Rounded.Collections
                                    } else {
                                        Icons.Outlined.Collections
                                    },
                                    contentDescription = stringResource(R.string.nav_gallery)
                                )
                            },
                            label = {
                                val countSuffix = if (historyRecords.isNotEmpty()) {
                                    " (${historyRecords.size})"
                                } else {
                                    ""
                                }
                                Text("${stringResource(R.string.nav_gallery)}$countSuffix")
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AmberGlow,
                                selectedTextColor = OnAmberContainer,
                                indicatorColor = AmberContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("nav_tab_gallery")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = StudioSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .navigationBarsPadding()
                    ) {
                        NavigationRailItem(
                            selected = uiState.activeTab == StudioTab.STUDIO,
                            onClick = { viewModel.selectTab(StudioTab.STUDIO) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeTab == StudioTab.STUDIO) {
                                        Icons.Rounded.AutoFixHigh
                                    } else {
                                        Icons.Outlined.AutoFixHigh
                                    },
                                    contentDescription = stringResource(R.string.nav_studio)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_studio)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = AmberGlow,
                                selectedTextColor = OnAmberContainer,
                                indicatorColor = AmberContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("nav_rail_studio")
                        )
                        NavigationRailItem(
                            selected = uiState.activeTab == StudioTab.GALLERY,
                            onClick = { viewModel.selectTab(StudioTab.GALLERY) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeTab == StudioTab.GALLERY) {
                                        Icons.Rounded.Collections
                                    } else {
                                        Icons.Outlined.Collections
                                    },
                                    contentDescription = stringResource(R.string.nav_gallery)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_gallery)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = AmberGlow,
                                selectedTextColor = OnAmberContainer,
                                indicatorColor = AmberContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("nav_rail_gallery")
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (uiState.activeTab) {
                        StudioTab.STUDIO -> {
                            StudioScreen(
                                uiState = uiState,
                                onPickImageClick = launchPicker,
                                onSelectSample = viewModel::selectSampleScene,
                                onAnalyzeScene = viewModel::analyzeCurrentBaseImage,
                                onSelectStyle = viewModel::updateStyle,
                                onSelectLighting = viewModel::updateLighting,
                                onSelectMaterial = viewModel::updateMaterial,
                                onSelectModelTier = viewModel::updateModelTier,
                                onSelectAspectRatio = viewModel::updateAspectRatio,
                                onSelectResolution = viewModel::updateResolution,
                                onCustomPromptChange = viewModel::updateCustomPrompt,
                                onStartRender = viewModel::startPhotorealisticRender,
                                onCancelRender = viewModel::cancelActiveRender,
                                onSaveClick = viewModel::saveRenderToGallery,
                                onShareClick = viewModel::shareRender,
                                onInspectClick = viewModel::openRenderInspector
                            )
                        }

                        StudioTab.GALLERY -> {
                            GalleryScreen(
                                records = historyRecords,
                                onInspectRecord = viewModel::openHistoryRecordInspector,
                                onReuseSettings = viewModel::reuseSettingsFromRecord,
                                onDeleteRecord = viewModel::deleteHistoryRecord,
                                onGoToStudio = { viewModel.selectTab(StudioTab.STUDIO) }
                            )
                        }
                    }
                }
            }
        }

        val inspecting = uiState.inspectingRender
        if (inspecting != null) {
            FullscreenCompareDialog(
                render = inspecting,
                isExporting = uiState.isExporting,
                onDismiss = viewModel::closeRenderInspector,
                onSave = viewModel::saveRenderToGallery,
                onShare = viewModel::shareRender,
                onReuseSettings = viewModel::reuseSettingsFromRecord
            )
        }
    }
}
