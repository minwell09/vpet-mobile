package com.vpet.mobile.ui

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.vpet.mobile.engine.SpriteAnimationCanvas
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.BodyType
import com.vpet.mobile.model.Gender
import com.vpet.mobile.model.HairStyle
import com.vpet.mobile.model.SkinTone
import com.vpet.mobile.model.SpriteLoadState
import com.vpet.mobile.ui.components.StardewButton
import com.vpet.mobile.ui.components.StardewButtonStyle
import com.vpet.mobile.ui.components.StardewPanel
import com.vpet.mobile.ui.components.StardewSectionHeader
import com.vpet.mobile.ui.components.StardewSkinSwatch
import com.vpet.mobile.ui.components.StardewWoodBox
import com.vpet.mobile.ui.components.StardewWoodenSlider
import com.vpet.mobile.ui.theme.PixelBodyFont
import com.vpet.mobile.ui.theme.PixelDisplayFont
import com.vpet.mobile.ui.theme.StardewColors
import com.vpet.mobile.viewmodel.CharacterUiState

@Composable
fun CharacterCustomizerScreen(
    state: CharacterUiState,
    onBodyTypeSelected: (BodyType) -> Unit,
    onGenderSelected: (Gender) -> Unit,
    onHairStyleSelected: (HairStyle) -> Unit,
    onSkinToneSelected: (SkinTone) -> Unit,
    onAnimTypeSelected: (AnimType) -> Unit,
    onPrevAnim: () -> Unit,
    onNextAnim: () -> Unit,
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
        StardewExportDialog(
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
        containerColor = StardewColors.OuterMoss,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(StardewColors.OuterMoss)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Wooden Title Banner + SAF Folder Controls
            StardewHeaderBar(
                externalFolderName = state.externalFolderName,
                onPickExternalFolder = onPickExternalFolder,
                onResetBundledAssets = onResetBundledAssets,
            )

            // TOP HALF: Cozy Sky & Grass Pedestal Preview Window + Left/Right Animation Arrows
            StardewPreviewStage(
                state = state,
                onPrevAnim = onPrevAnim,
                onNextAnim = onNextAnim,
                onTogglePlayPause = onTogglePlayPause,
                onScaleChanged = onScaleChanged,
                onToggleCheckerboard = onToggleCheckerboard,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.43f),
            )

            // BOTTOM HALF: Scrollable Parchment (#F5D7A1) Customization Panel
            StardewPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.57f),
                backgroundColor = StardewColors.Parchment,
                contentPadding = PaddingValues(10.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 1. Body Type (Dáng người: Chibi | Chuẩn | Cao)
                    StardewSectionHeader(title = "Dáng người")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BodyType.entries.forEach { body ->
                            val selected = state.config.bodyType == body
                            StardewButton(
                                onClick = { onBodyTypeSelected(body) },
                                selected = selected,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 7.dp),
                            ) {
                                Text(
                                    text = body.label,
                                    fontFamily = PixelBodyFont,
                                    fontSize = 19.sp,
                                    color = if (selected) StardewColors.InkLight else StardewColors.InkCoffee,
                                )
                            }
                        }
                    }

                    // 2. Gender (Giới tính: ♀ Nữ | ♂ Nam)
                    StardewSectionHeader(title = "Giới tính")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Gender.entries.forEach { gender ->
                            val selected = state.config.gender == gender
                            StardewButton(
                                onClick = { onGenderSelected(gender) },
                                selected = selected,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 7.dp),
                            ) {
                                Text(
                                    text = "${gender.symbol} ${gender.label}",
                                    fontFamily = PixelBodyFont,
                                    fontSize = 19.sp,
                                    color = if (selected) StardewColors.InkLight else StardewColors.InkCoffee,
                                )
                            }
                        }
                    }

                    // 3. Hair Style (Kiểu tóc: Ngắn | Vừa | Dài)
                    StardewSectionHeader(title = "Kiểu tóc")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HairStyle.entries.forEach { hair ->
                            val selected = state.config.hairStyle == hair
                            StardewButton(
                                onClick = { onHairStyleSelected(hair) },
                                selected = selected,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 7.dp),
                            ) {
                                Text(
                                    text = hair.label,
                                    fontFamily = PixelBodyFont,
                                    fontSize = 19.sp,
                                    color = if (selected) StardewColors.InkLight else StardewColors.InkCoffee,
                                )
                            }
                        }
                    }

                    // 4. Skin Tone (Màu da: 3 thick-bordered square swatches with blinking gold border)
                    StardewSectionHeader(title = "Màu da")
                    StardewWoodBox(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = StardewColors.ParchmentRecessed,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SkinTone.entries.forEach { skin ->
                                StardewSkinSwatch(
                                    skinTone = skin,
                                    selected = state.config.skinTone == skin,
                                    onClick = { onSkinToneSelected(skin) },
                                )
                            }
                        }
                    }

                    // Quick Animation Grid (3x3 wooden buttons for direct jump)
                    StardewSectionHeader(
                        title = "Hoạt ảnh",
                        trailing = "${state.availableAnims.size}/${AnimType.entries.size} sẵn có",
                    )
                    val animRows = AnimType.entries.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        animRows.forEach { rowAnims ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rowAnims.forEach { anim ->
                                    val selected = state.config.animType == anim
                                    val available = anim in state.availableAnims
                                    StardewButton(
                                        onClick = { onAnimTypeSelected(anim) },
                                        selected = selected,
                                        style = if (selected) StardewButtonStyle.ACTIVE_GOLD else StardewButtonStyle.WOOD_PARCHMENT,
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 5.dp, horizontal = 4.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            if (available) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .background(StardewColors.ForestGreen),
                                                )
                                                Spacer(Modifier.width(4.dp))
                                            }
                                            Text(
                                                text = anim.label,
                                                fontFamily = PixelBodyFont,
                                                fontSize = 17.sp,
                                                color = StardewColors.InkCoffee,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Classic Wooden FPS Slider + Forest Green Export Button
                    StardewSectionHeader(
                        title = "Tốc độ hoạt ảnh",
                        trailing = "${state.fps} FPS",
                    )
                    StardewWoodenSlider(
                        value = state.fps,
                        valueRange = 2..16,
                        onValueChange = onFpsChanged,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StardewButton(
                            onClick = { showExportDialog = true },
                            style = StardewButtonStyle.FOREST_GREEN,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 10.dp),
                        ) {
                            Text(
                                text = "LƯU / XUẤT SPRITE",
                                fontFamily = PixelDisplayFont,
                                fontSize = 10.sp,
                                color = StardewColors.InkLight,
                            )
                        }
                        StardewButton(
                            onClick = onSharePngClick,
                            enabled = state.spriteState is SpriteLoadState.Ready,
                            style = StardewButtonStyle.WOOD_DARK,
                            modifier = Modifier.width(96.dp),
                            contentPadding = PaddingValues(vertical = 10.dp),
                        ) {
                            Text(
                                text = "CHIA SẺ",
                                fontFamily = PixelBodyFont,
                                fontSize = 18.sp,
                                color = StardewColors.InkLight,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StardewHeaderBar(
    externalFolderName: String?,
    onPickExternalFolder: () -> Unit,
    onResetBundledAssets: () -> Unit,
) {
    StardewPanel(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = StardewColors.WoodPlaque,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "VPET STUDIO",
                    fontFamily = PixelDisplayFont,
                    fontSize = 11.sp,
                    color = StardewColors.GoldenBright,
                )
                Text(
                    text = externalFolderName?.let { "SAF: $it" } ?: "assets/vper",
                    fontFamily = PixelBodyFont,
                    fontSize = 15.sp,
                    color = StardewColors.InkLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (externalFolderName != null) {
                    StardewButton(
                        onClick = onResetBundledAssets,
                        style = StardewButtonStyle.WOOD_PARCHMENT,
                        modifier = Modifier.width(64.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        Text("Reset", fontFamily = PixelBodyFont, fontSize = 16.sp, color = StardewColors.InkCoffee)
                    }
                }
                StardewButton(
                    onClick = onPickExternalFolder,
                    style = StardewButtonStyle.ACTIVE_GOLD,
                    modifier = Modifier.width(86.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    Text("Mở vper", fontFamily = PixelBodyFont, fontSize = 16.sp, color = StardewColors.InkCoffee)
                }
            }
        }
    }
}

@Composable
private fun StardewPreviewStage(
    state: CharacterUiState,
    onPrevAnim: () -> Unit,
    onNextAnim: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onScaleChanged: (Int) -> Unit,
    onToggleCheckerboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var currentFrameIdx by remember { mutableIntStateOf(0) }
    var totalFrames by remember { mutableIntStateOf(1) }

    StardewPanel(
        modifier = modifier,
        backgroundColor = StardewColors.OuterWood,
        contentPadding = PaddingValues(6.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Main preview window flanked by `<` and `>` wooden arrow buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StardewButton(
                    onClick = onPrevAnim,
                    style = StardewButtonStyle.WOOD_DARK,
                    modifier = Modifier.width(42.dp),
                    contentPadding = PaddingValues(vertical = 18.dp),
                ) {
                    Text(
                        text = "<",
                        fontFamily = PixelDisplayFont,
                        fontSize = 14.sp,
                        color = StardewColors.GoldenBright,
                    )
                }

                // Sky & Grass Pedestal Wooden Window
                StardewPanel(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    backgroundColor = StardewColors.SkyTop,
                    outerWidth = 3.dp,
                    bevelWidth = 2.dp,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    when (val spriteState = state.spriteState) {
                        is SpriteLoadState.Loading -> {
                            CircularProgressIndicator(
                                color = StardewColors.BrickRed,
                                modifier = Modifier.align(Alignment.Center),
                            )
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
                            MissingParchmentNotice(
                                fileName = spriteState.fileName,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(10.dp),
                            )
                        }

                        is SpriteLoadState.Error -> {
                            MissingParchmentNotice(
                                fileName = spriteState.message,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(10.dp),
                            )
                        }
                    }

                    // Top-left frame counter badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .background(StardewColors.WoodBorderOuter.copy(alpha = 0.85f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        val badge = when (val s = state.spriteState) {
                            is SpriteLoadState.Ready ->
                                "F ${currentFrameIdx + 1}/$totalFrames • ${s.sheet.frameWidth}x${s.sheet.frameHeight}"
                            is SpriteLoadState.Missing -> "Chưa có file"
                            is SpriteLoadState.Error -> "Lỗi ảnh"
                            is SpriteLoadState.Loading -> "..."
                        }
                        Text(
                            text = badge,
                            fontFamily = PixelBodyFont,
                            fontSize = 14.sp,
                            color = StardewColors.InkLight,
                        )
                    }

                    // Top-right 6x / 8x & Sky/Grid toggle
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        listOf(6, 8).forEach { sc ->
                            val active = state.previewScale == sc
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (active) StardewColors.BrickRed
                                        else StardewColors.WoodBorderOuter.copy(alpha = 0.8f),
                                    )
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "${sc}x",
                                    fontFamily = PixelBodyFont,
                                    fontSize = 14.sp,
                                    color = StardewColors.InkLight,
                                    modifier = Modifier.padding(horizontal = 1.dp),
                                )
                            }
                        }
                    }
                }

                StardewButton(
                    onClick = onNextAnim,
                    style = StardewButtonStyle.WOOD_DARK,
                    modifier = Modifier.width(42.dp),
                    contentPadding = PaddingValues(vertical = 18.dp),
                ) {
                    Text(
                        text = ">",
                        fontFamily = PixelDisplayFont,
                        fontSize = 14.sp,
                        color = StardewColors.GoldenBright,
                    )
                }
            }

            // Wooden Animation Name Plaque + Play/Pause + Zoom/Grid quick controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StardewButton(
                    onClick = onTogglePlayPause,
                    style = if (state.isPlaying) StardewButtonStyle.WOOD_DARK else StardewButtonStyle.FOREST_GREEN,
                    modifier = Modifier.width(68.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    Text(
                        text = if (state.isPlaying) "Dừng" else "Chạy",
                        fontFamily = PixelBodyFont,
                        fontSize = 16.sp,
                        color = StardewColors.InkLight,
                    )
                }

                // Centered wooden plaque showing current animation name
                StardewPanel(
                    modifier = Modifier.weight(1f),
                    backgroundColor = StardewColors.WoodPlaque,
                    outerWidth = 2.dp,
                    bevelWidth = 2.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = state.config.animType.label.uppercase(),
                        fontFamily = PixelDisplayFont,
                        fontSize = 10.sp,
                        color = StardewColors.GoldenBright,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                StardewButton(
                    onClick = { onScaleChanged(if (state.previewScale >= 8) 6 else state.previewScale + 1) },
                    style = StardewButtonStyle.WOOD_DARK,
                    modifier = Modifier.width(48.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    Text(
                        text = "${state.previewScale}x",
                        fontFamily = PixelBodyFont,
                        fontSize = 16.sp,
                        color = StardewColors.InkLight,
                    )
                }

                StardewButton(
                    onClick = onToggleCheckerboard,
                    style = if (state.useCheckerboard) StardewButtonStyle.ACTIVE_GOLD else StardewButtonStyle.WOOD_DARK,
                    modifier = Modifier.width(56.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    Text(
                        text = if (state.useCheckerboard) "Caro" else "Trời",
                        fontFamily = PixelBodyFont,
                        fontSize = 16.sp,
                        color = if (state.useCheckerboard) StardewColors.InkCoffee else StardewColors.InkLight,
                    )
                }
            }
        }
    }
}

@Composable
private fun MissingParchmentNotice(fileName: String, modifier: Modifier = Modifier) {
    StardewPanel(
        modifier = modifier,
        backgroundColor = StardewColors.Parchment,
        outerWidth = 2.dp,
        bevelWidth = 2.dp,
        contentPadding = PaddingValues(10.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "! CHƯA CÓ BIẾN THỂ !",
                fontFamily = PixelDisplayFont,
                fontSize = 9.sp,
                color = StardewColors.BrickRed,
                textAlign = TextAlign.Center,
            )
            Text(
                text = fileName,
                fontFamily = PixelBodyFont,
                fontSize = 16.sp,
                color = StardewColors.InkCoffee,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StardewExportDialog(
    state: CharacterUiState,
    onDismiss: () -> Unit,
    onSaveJson: () -> Unit,
    onSavePng: () -> Unit,
    onSharePng: () -> Unit,
) {
    val hasPng = state.spriteState is SpriteLoadState.Ready
    Dialog(onDismissRequest = onDismiss) {
        StardewPanel(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = StardewColors.Parchment,
            contentPadding = PaddingValues(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "LƯU / XUẤT SPRITE",
                    fontFamily = PixelDisplayFont,
                    fontSize = 11.sp,
                    color = StardewColors.InkCoffee,
                )
                StardewWoodBox(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = StardewColors.ParchmentRecessed,
                    contentPadding = PaddingValues(8.dp),
                ) {
                    Text(
                        text = state.config.toJsonString(state.fps),
                        fontFamily = PixelBodyFont,
                        fontSize = 15.sp,
                        color = StardewColors.InkCoffee,
                    )
                }
                StardewButton(
                    onClick = onSaveJson,
                    style = StardewButtonStyle.FOREST_GREEN,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    Text("Lưu cấu hình JSON", fontFamily = PixelBodyFont, fontSize = 18.sp, color = StardewColors.InkLight)
                }
                StardewButton(
                    onClick = onSavePng,
                    enabled = hasPng,
                    style = StardewButtonStyle.ACTIVE_GOLD,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    Text("Lưu PNG Spritesheet", fontFamily = PixelBodyFont, fontSize = 18.sp, color = StardewColors.InkCoffee)
                }
                StardewButton(
                    onClick = onSharePng,
                    enabled = hasPng,
                    style = StardewButtonStyle.WOOD_DARK,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    Text("Chia sẻ PNG", fontFamily = PixelBodyFont, fontSize = 18.sp, color = StardewColors.InkLight)
                }
                StardewButton(
                    onClick = onDismiss,
                    style = StardewButtonStyle.WOOD_PARCHMENT,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 6.dp),
                ) {
                    Text("Đóng", fontFamily = PixelBodyFont, fontSize = 18.sp, color = StardewColors.InkCoffee)
                }
            }
        }
    }
}
