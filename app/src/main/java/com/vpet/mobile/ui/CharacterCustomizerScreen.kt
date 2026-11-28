package com.vpet.mobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vpet.mobile.engine.SpriteAnimationCanvas
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.BodyType
import com.vpet.mobile.model.Gender
import com.vpet.mobile.model.HairStyle
import com.vpet.mobile.model.SkinTone
import com.vpet.mobile.model.SpriteLoadState
import com.vpet.mobile.viewmodel.CharacterUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CharacterCustomizerScreen(
    state: CharacterUiState,
    onBodyTypeSelected: (BodyType) -> Unit,
    onGenderSelected: (Gender) -> Unit,
    onHairStyleSelected: (HairStyle) -> Unit,
    onSkinToneSelected: (SkinTone) -> Unit,
    onAnimTypeSelected: (AnimType) -> Unit,
    onFpsChanged: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onScaleChanged: (Int) -> Unit,
    onToggleCheckerboard: () -> Unit,
    onPickExternalFolder: () -> Unit,
    onResetBundledAssets: () -> Unit,
    onExportJsonClick: () -> Unit,
    onExportPngClick: () -> Unit,
    onSharePngClick: () -> Unit,
    onSnackbarShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showExportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onSnackbarShown()
    }

    if (showExportDialog) {
        ExportDialog(
            state = state,
            onDismiss = { showExportDialog = false },
            onSaveJson = {
                showExportDialog = false
                onExportJsonClick()
            },
            onSavePng = {
                showExportDialog = false
                onExportPngClick()
            },
            onSharePng = {
                showExportDialog = false
                onSharePngClick()
            },
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "VPet Pixel Customizer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = state.externalFolderName?.let { "SAF: $it" } ?: "Nguồn: assets/vper",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                actions = {
                    if (state.externalFolderName != null) {
                        IconButton(onClick = onResetBundledAssets) {
                            Icon(Icons.Default.Refresh, contentDescription = "Dùng assets/vper mặc định")
                        }
                    }
                    IconButton(onClick = onPickExternalFolder) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "Chọn thư mục vper ngoài (SAF)")
                    }
                    IconButton(onClick = { showExportDialog = true }) {
                        Icon(Icons.Default.SaveAlt, contentDescription = "Export / Lưu cấu hình")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // 1. TOP HALF: Pixel-perfect Preview Box
            PreviewSection(
                state = state,
                onScaleChanged = onScaleChanged,
                onToggleCheckerboard = onToggleCheckerboard,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.44f),
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            // 2. BOTTOM HALF: Scrollable Configuration & Animation Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.56f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SectionLabel("Dáng người")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BodyType.entries.forEach { body ->
                        FilterChip(
                            selected = state.config.bodyType == body,
                            onClick = { onBodyTypeSelected(body) },
                            label = { Text(body.label) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionLabel("Giới tính")
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Gender.entries.forEach { gender ->
                                FilterChip(
                                    selected = state.config.gender == gender,
                                    onClick = { onGenderSelected(gender) },
                                    label = { Text(gender.label) },
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        SectionLabel("Màu da")
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SkinTone.entries.forEach { skin ->
                                SkinSwatchButton(
                                    skinTone = skin,
                                    selected = state.config.skinTone == skin,
                                    onClick = { onSkinToneSelected(skin) },
                                )
                            }
                        }
                    }
                }

                SectionLabel("Kiểu tóc")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HairStyle.entries.forEach { hair ->
                        FilterChip(
                            selected = state.config.hairStyle == hair,
                            onClick = { onHairStyleSelected(hair) },
                            label = { Text(hair.label) },
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionLabel("Hoạt ảnh (${state.availableAnims.size}/${AnimType.entries.size} sẵn có)")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${state.fps} FPS",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = FontFamily.Monospace,
                        )
                        Spacer(Modifier.width(8.dp))
                        FilledTonalIconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (state.isPlaying) "Tạm dừng" else "Phát",
                            )
                        }
                    }
                }

                Slider(
                    value = state.fps.toFloat(),
                    onValueChange = { onFpsChanged(it.roundToInt()) },
                    valueRange = 2f..16f,
                    steps = 13,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AnimType.entries.forEach { anim ->
                        val isAvailable = anim in state.availableAnims
                        FilterChip(
                            selected = state.config.animType == anim,
                            onClick = { onAnimTypeSelected(anim) },
                            label = { Text(anim.label) },
                            leadingIcon = if (isAvailable) {
                                {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondary),
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { showExportDialog = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export / Lưu cấu hình")
                    }
                    OutlinedButton(
                        onClick = onSharePngClick,
                        enabled = state.spriteState is SpriteLoadState.Ready,
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Chia sẻ")
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PreviewSection(
    state: CharacterUiState,
    onScaleChanged: (Int) -> Unit,
    onToggleCheckerboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var currentFrameIdx by remember { mutableIntStateOf(0) }
    var totalFrames by remember { mutableIntStateOf(1) }

    Box(modifier = modifier.background(Color(0xFF1A1D26))) {
        when (val spriteState = state.spriteState) {
            is SpriteLoadState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            is SpriteLoadState.Ready -> {
                SpriteAnimationCanvas(
                    sheet = spriteState.sheet,
                    fps = state.fps,
                    isPlaying = state.isPlaying,
                    scaleMultiplier = state.previewScale,
                    useCheckerboard = state.useCheckerboard,
                    onFrameChanged = { cur, total ->
                        currentFrameIdx = cur
                        totalFrames = total
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            is SpriteLoadState.Missing -> {
                MissingAssetOverlay(
                    fileName = spriteState.fileName,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(20.dp),
                )
            }

            is SpriteLoadState.Error -> {
                MissingAssetOverlay(
                    fileName = spriteState.message,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(20.dp),
                )
            }
        }

        // Top-left metadata pill
        Surface(
            color = Color(0xBB12151C),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
        ) {
            val infoText = when (val s = state.spriteState) {
                is SpriteLoadState.Ready ->
                    "Frame ${currentFrameIdx + 1}/$totalFrames • ${s.sheet.frameWidth}×${s.sheet.frameHeight} • ${state.previewScale}x"
                is SpriteLoadState.Missing -> "Chưa có biến thể này"
                is SpriteLoadState.Error -> "Lỗi tải ảnh"
                is SpriteLoadState.Loading -> "Đang tải..."
            }
            Text(
                text = infoText,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFE6EAF2),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }

        // Top-right quick scale (6x / 7x / 8x) + checkerboard toggle
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(6, 7, 8).forEach { scale ->
                val active = state.previewScale == scale
                Surface(
                    color = if (active) MaterialTheme.colorScheme.primary else Color(0xAA12151C),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.clickable { onScaleChanged(scale) },
                ) {
                    Text(
                        text = "${scale}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else Color(0xFFE6EAF2),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    )
                }
            }
            Surface(
                color = if (state.useCheckerboard) MaterialTheme.colorScheme.primaryContainer else Color(0xAA12151C),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.clickable { onToggleCheckerboard() },
            ) {
                Icon(
                    imageVector = Icons.Default.GridOn,
                    contentDescription = "Bật/tắt nền caro",
                    tint = Color(0xFFE6EAF2),
                    modifier = Modifier
                        .padding(4.dp)
                        .size(16.dp),
                )
            }
        }

        // Bottom filename tag
        Surface(
            color = Color(0xAA12151C),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
        ) {
            Text(
                text = state.config.spritesheetFileName(),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun MissingAssetOverlay(fileName: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = null,
                tint = Color(0xFFE5C07B),
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = "Biến thể chưa có trong thư mục vper",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = fileName,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SkinSwatchButton(
    skinTone: SkinTone,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(skinTone.swatchColor))
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f),
                    shape = CircleShape,
                ),
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = skinTone.label,
                    tint = Color(0xFF12151C),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = skinTone.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun ExportDialog(
    state: CharacterUiState,
    onDismiss: () -> Unit,
    onSaveJson: () -> Unit,
    onSavePng: () -> Unit,
    onSharePng: () -> Unit,
) {
    val hasPng = state.spriteState is SpriteLoadState.Ready
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export / Lưu cấu hình") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = state.config.toJsonString(state.fps),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(10.dp),
                )
                Button(onClick = onSaveJson, modifier = Modifier.fillMaxWidth()) {
                    Text("Lưu cấu hình JSON")
                }
                OutlinedButton(
                    onClick = onSavePng,
                    enabled = hasPng,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Lưu file PNG Spritesheet")
                }
                OutlinedButton(
                    onClick = onSharePng,
                    enabled = hasPng,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Chia sẻ PNG qua ứng dụng khác")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        },
    )
}
