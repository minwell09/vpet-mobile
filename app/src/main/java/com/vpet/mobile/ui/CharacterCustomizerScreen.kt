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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.vpet.mobile.engine.SpriteAnimationCanvas
import com.vpet.mobile.model.BodyType
import com.vpet.mobile.model.Gender
import com.vpet.mobile.model.HairStyle
import com.vpet.mobile.model.SkinTone
import com.vpet.mobile.model.SpriteLoadState
import com.vpet.mobile.ui.components.StardewButton
import com.vpet.mobile.ui.components.StardewButtonStyle
import com.vpet.mobile.ui.components.StardewPanel
import com.vpet.mobile.ui.components.StardewSectionHeader
import com.vpet.mobile.ui.components.StardewSelectorRow
import com.vpet.mobile.ui.components.StardewSkinSwatch
import com.vpet.mobile.ui.components.StardewTextInput
import com.vpet.mobile.ui.components.StardewWoodBox
import com.vpet.mobile.ui.theme.PixelBodyFont
import com.vpet.mobile.ui.theme.PixelDisplayFont
import com.vpet.mobile.ui.theme.StardewColors
import com.vpet.mobile.viewmodel.CharacterUiState

@Composable
fun CharacterCustomizerScreen(
    state: CharacterUiState,
    onCharacterNameChanged: (String) -> Unit,
    onGenderSelected: (Gender) -> Unit,
    onPrevBodyType: () -> Unit,
    onNextBodyType: () -> Unit,
    onPrevHairStyle: () -> Unit,
    onNextHairStyle: () -> Unit,
    onSkinToneSelected: (SkinTone) -> Unit,
    onRandomize: () -> Unit,
    onCharacterTapped: () -> Unit,
    onOneShotFinished: () -> Unit,
    onPickExternalFolder: () -> Unit,
    onResetBundledAssets: () -> Unit,
    onExportJsonClick: () -> Unit,
    onExportPngClick: () -> Unit,
    onSharePngClick: () -> Unit,
    onSnackbarShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showSaveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onSnackbarShown()
    }

    if (showSaveDialog) {
        StardewSaveCharacterDialog(
            state = state,
            onDismiss = { showSaveDialog = false },
            onSaveJson = {
                showSaveDialog = false
                onExportJsonClick()
            },
            onSavePng = {
                showSaveDialog = false
                onExportPngClick()
            },
            onSharePng = {
                showSaveDialog = false
                onSharePngClick()
            },
        )
    }

    Scaffold(
        containerColor = StardewColors.OuterWood,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(StardewColors.OuterWood)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 1. TOP TITLE BANNER: "TẠO NHÂN VẬT" + Randomize Dice Button (plus subtle SAF button)
            StardewCreatorHeader(
                hasExternalFolder = state.externalFolderName != null,
                onRandomize = onRandomize,
                onPickExternalFolder = onPickExternalFolder,
                onResetBundledAssets = onResetBundledAssets,
            )

            // 2. CHARACTER PREVIEW WINDOW (~42% height): Sky + Grass Pedestal + Tap-to-React
            StardewPreviewStage(
                state = state,
                onPrevHairStyle = onPrevHairStyle,
                onNextHairStyle = onNextHairStyle,
                onCharacterTapped = onCharacterTapped,
                onOneShotFinished = onOneShotFinished,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.42f),
            )

            // 3. APPEARANCE CUSTOMIZATION PANEL (~58% height, Parchment #F5D7A1)
            StardewPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.58f),
                backgroundColor = StardewColors.Parchment,
                contentPadding = PaddingValues(10.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Gender: Two large square cards ♀ Nữ | ♂ Nam
                    StardewSectionHeader(title = "Giới tính")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Gender.entries.forEach { gender ->
                            val selected = state.config.gender == gender
                            StardewButton(
                                onClick = { onGenderSelected(gender) },
                                style = if (selected) StardewButtonStyle.GENDER_SELECTED else StardewButtonStyle.WOOD_PARCHMENT,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 10.dp),
                            ) {
                                Text(
                                    text = "${gender.symbol}  ${gender.label}",
                                    fontFamily = PixelBodyFont,
                                    fontSize = 22.sp,
                                    color = if (selected) StardewColors.BrickRed else StardewColors.InkCoffee,
                                )
                            }
                        }
                    }

                    // Body Type: < Chibi / Chuẩn / Cao > (1/3, 2/3, 3/3)
                    val bodyIndex = BodyType.entries.indexOf(state.config.bodyType) + 1
                    StardewSelectorRow(
                        label = "Dáng người",
                        valueText = state.config.bodyType.label,
                        indexLabel = "$bodyIndex/${BodyType.entries.size}",
                        onPrevious = onPrevBodyType,
                        onNext = onNextBodyType,
                    )

                    // Hair Style: < Tóc Ngắn / Tóc Vừa / Tóc Dài > (1/3, 2/3, 3/3)
                    val hairIndex = HairStyle.entries.indexOf(state.config.hairStyle) + 1
                    StardewSelectorRow(
                        label = "Kiểu tóc",
                        valueText = state.config.hairStyle.label,
                        indexLabel = "$hairIndex/${HairStyle.entries.size}",
                        onPrevious = onPrevHairStyle,
                        onNext = onNextHairStyle,
                    )

                    // Skin Tone: Thick-bordered square swatches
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

                    // 4. BOTTOM ACTION BAR: Recessed Name Input + Forest Green Confirm Button
                    StardewSectionHeader(title = "Tên nhân vật")
                    StardewTextInput(
                        value = state.characterName,
                        onValueChange = onCharacterNameChanged,
                        placeholder = "Nhập tên nhân vật...",
                    )

                    Spacer(Modifier.height(2.dp))

                    StardewButton(
                        onClick = { showSaveDialog = true },
                        style = StardewButtonStyle.FOREST_GREEN,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp),
                    ) {
                        Text(
                            text = "XÁC NHẬN / LƯU NHÂN VẬT",
                            fontFamily = PixelDisplayFont,
                            fontSize = 10.sp,
                            color = StardewColors.InkLight,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StardewCreatorHeader(
    hasExternalFolder: Boolean,
    onRandomize: () -> Unit,
    onPickExternalFolder: () -> Unit,
    onResetBundledAssets: () -> Unit,
) {
    StardewPanel(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = StardewColors.WoodPlaque,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "TẠO NHÂN VẬT",
                fontFamily = PixelDisplayFont,
                fontSize = 11.sp,
                color = StardewColors.GoldenBright,
                modifier = Modifier.weight(1f),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StardewButton(
                    onClick = if (hasExternalFolder) onResetBundledAssets else onPickExternalFolder,
                    style = StardewButtonStyle.WOOD_DARK,
                    modifier = Modifier.width(64.dp),
                    contentPadding = PaddingValues(vertical = 5.dp),
                ) {
                    Text(
                        text = if (hasExternalFolder) "Mặc định" else "vper",
                        fontFamily = PixelBodyFont,
                        fontSize = 15.sp,
                        color = StardewColors.InkLight,
                    )
                }

                StardewButton(
                    onClick = onRandomize,
                    style = StardewButtonStyle.ACTIVE_GOLD,
                    modifier = Modifier.width(106.dp),
                    contentPadding = PaddingValues(vertical = 5.dp),
                ) {
                    Text(
                        text = "🎲 Ngẫu nhiên",
                        fontFamily = PixelBodyFont,
                        fontSize = 17.sp,
                        color = StardewColors.InkCoffee,
                    )
                }
            }
        }
    }
}

@Composable
private fun StardewPreviewStage(
    state: CharacterUiState,
    onPrevHairStyle: () -> Unit,
    onNextHairStyle: () -> Unit,
    onCharacterTapped: () -> Unit,
    onOneShotFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StardewPanel(
        modifier = modifier,
        backgroundColor = StardewColors.WoodPlaque,
        contentPadding = PaddingValues(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Left quick-cycle arrow (Hairstyle)
            StardewButton(
                onClick = onPrevHairStyle,
                style = StardewButtonStyle.WOOD_DARK,
                modifier = Modifier.width(38.dp),
                contentPadding = PaddingValues(vertical = 18.dp),
            ) {
                Text(
                    text = "<",
                    fontFamily = PixelDisplayFont,
                    fontSize = 12.sp,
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
                            playbackNonce = state.playbackNonce,
                            fps = state.activeFps,
                            loop = state.isLooping,
                            scaleMultiplier = 8,
                            onOneShotFinished = onOneShotFinished,
                            onCharacterTapped = onCharacterTapped,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    is SpriteLoadState.Missing -> {
                        MissingParchmentNotice(
                            fileName = spriteState.fileName,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(12.dp),
                        )
                    }

                    is SpriteLoadState.Error -> {
                        MissingParchmentNotice(
                            fileName = spriteState.message,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(12.dp),
                        )
                    }
                }

                // Floating pixel reaction bubble (♥ / ! / ★) when reacting to tap or change
                if (state.reactionBadge != null && state.spriteState is SpriteLoadState.Ready) {
                    StardewPanel(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        backgroundColor = StardewColors.ParchmentLight,
                        outerWidth = 2.dp,
                        bevelWidth = 1.dp,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = state.reactionBadge,
                            fontFamily = PixelBodyFont,
                            fontSize = 20.sp,
                            color = StardewColors.BrickRed,
                        )
                    }
                }

                // Gentle bottom hint for tapping the character
                if (state.spriteState is SpriteLoadState.Ready) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp)
                            .background(StardewColors.WoodBorderOuter.copy(alpha = 0.72f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = state.characterName.trim().ifEmpty { "Chạm vào nhân vật để tương tác" },
                            fontFamily = PixelBodyFont,
                            fontSize = 15.sp,
                            color = StardewColors.InkLight,
                        )
                    }
                }
            }

            // Right quick-cycle arrow (Hairstyle)
            StardewButton(
                onClick = onNextHairStyle,
                style = StardewButtonStyle.WOOD_DARK,
                modifier = Modifier.width(38.dp),
                contentPadding = PaddingValues(vertical = 18.dp),
            ) {
                Text(
                    text = ">",
                    fontFamily = PixelDisplayFont,
                    fontSize = 12.sp,
                    color = StardewColors.GoldenBright,
                )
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
                text = "CHƯA CÓ NGOẠI HÌNH NÀY",
                fontFamily = PixelDisplayFont,
                fontSize = 9.sp,
                color = StardewColors.BrickRed,
                textAlign = TextAlign.Center,
            )
            Text(
                text = fileName,
                fontFamily = PixelBodyFont,
                fontSize = 15.sp,
                color = StardewColors.InkCoffee,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StardewSaveCharacterDialog(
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
                    text = "LƯU HỒ SƠ NHÂN VẬT",
                    fontFamily = PixelDisplayFont,
                    fontSize = 10.sp,
                    color = StardewColors.InkCoffee,
                )
                StardewWoodBox(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = StardewColors.ParchmentRecessed,
                    contentPadding = PaddingValues(8.dp),
                ) {
                    Text(
                        text = state.config.toJsonString(state.characterName),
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
                    Text("Lưu ảnh Spritesheet PNG", fontFamily = PixelBodyFont, fontSize = 18.sp, color = StardewColors.InkCoffee)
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
