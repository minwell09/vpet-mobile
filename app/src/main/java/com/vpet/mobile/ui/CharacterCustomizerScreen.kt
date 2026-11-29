package com.vpet.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vpet.mobile.engine.CozyPreviewBackdrop
import com.vpet.mobile.engine.ModularCharacterCanvas
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.BodyType
import com.vpet.mobile.model.BottomStyle
import com.vpet.mobile.model.FaceType
import com.vpet.mobile.model.Gender
import com.vpet.mobile.model.GlassStyle
import com.vpet.mobile.model.HairColor
import com.vpet.mobile.model.HairStyle
import com.vpet.mobile.model.HatStyle
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.PropStyle
import com.vpet.mobile.model.ShoeStyle
import com.vpet.mobile.model.SkinTone
import com.vpet.mobile.model.TopStyle
import com.vpet.mobile.model.WardrobeTab
import com.vpet.mobile.ui.components.StardewButton
import com.vpet.mobile.ui.components.StardewButtonStyle
import com.vpet.mobile.ui.components.StardewPanel
import com.vpet.mobile.ui.components.StardewSectionHeader
import com.vpet.mobile.ui.components.StardewWardrobeTile
import com.vpet.mobile.ui.theme.PixelBodyFont
import com.vpet.mobile.ui.theme.PixelDisplayFont
import com.vpet.mobile.ui.theme.StardewColors
import com.vpet.mobile.viewmodel.CharacterUiState
import com.vpet.mobile.viewmodel.CharacterViewModel

@Composable
fun CharacterCustomizerScreen(
    state: CharacterUiState,
    vm: CharacterViewModel,
    onReleaseToScreen: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StardewColors.OuterWood)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // 1. TOP HEADER: Title + Randomize Button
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
                Text(
                    text = "VPET CREATOR",
                    fontFamily = PixelDisplayFont,
                    fontSize = 11.sp,
                    color = StardewColors.GoldenBright,
                )
                StardewButton(
                    onClick = vm::randomizeCharacter,
                    style = StardewButtonStyle.ACTIVE_GOLD,
                    modifier = Modifier.width(116.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    Text(
                        text = "🎲 Ngẫu nhiên",
                        fontFamily = PixelBodyFont,
                        fontSize = 17.sp,
                        color = StardewColors.InkCoffee,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        // 2. TOP HALF (weight 0.46f): Cozy Preview Stage with 3 compact rows
        StardewPanel(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.46f),
            backgroundColor = StardewColors.WoodPlaque,
            contentPadding = PaddingValues(6.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                // Row 1 (40dp): Gender (left) + BodyType (right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Gender.entries.forEach { gender ->
                        val active = state.config.gender == gender
                        StardewButton(
                            onClick = { vm.updateGender(gender) },
                            selected = active,
                            style = if (active) StardewButtonStyle.ACTIVE_GOLD else StardewButtonStyle.PARCHMENT,
                            modifier = Modifier
                                .weight(0.85f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${gender.symbol} ${gender.label}",
                                fontFamily = PixelBodyFont,
                                fontSize = 15.sp,
                                color = StardewColors.InkCoffee,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    Spacer(Modifier.width(2.dp))
                    BodyType.entries.forEach { body ->
                        val active = state.config.bodyType == body
                        val weight = when (body) {
                            BodyType.STANDARD -> 1.25f
                            BodyType.CHIBI -> 0.95f
                            BodyType.TALL -> 0.85f
                        }
                        StardewButton(
                            onClick = { vm.updateBodyType(body) },
                            selected = active,
                            style = if (active) StardewButtonStyle.ACTIVE_BRICK else StardewButtonStyle.PARCHMENT,
                            modifier = Modifier
                                .weight(weight)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = body.label,
                                fontFamily = PixelBodyFont,
                                fontSize = 15.sp,
                                color = if (active) StardewColors.InkLight else StardewColors.InkCoffee,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                // Row 2 (weight 1f): Pixel Blue Sky + White Clouds + Wooden Pedestal + 104dp Character
                StardewPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    backgroundColor = StardewColors.SkyTop,
                    outerWidth = 3.dp,
                    bevelWidth = 2.dp,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    CozyPreviewBackdrop(modifier = Modifier.fillMaxSize())

                    val bundle = state.renderBundle
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            color = StardewColors.BrickRed,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    } else if (bundle != null) {
                        ModularCharacterCanvas(
                            bundle = bundle,
                            activeAnim = state.activeAnim,
                            isOneShot = state.isOneShot,
                            playbackNonce = state.playbackNonce,
                            onOneShotFinished = vm::onOneShotFinished,
                            onCharacterTapped = vm::onCharacterTapped,
                            showBackdrop = false,
                            modifier = Modifier
                                .size(104.dp)
                                .align(Alignment.Center),
                        )
                    } else {
                        Text(
                            text = "Không tìm thấy spritesheet",
                            fontFamily = PixelBodyFont,
                            fontSize = 18.sp,
                            color = StardewColors.InkCoffee,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    // Active status indicator at TopStart so it never overlaps the character
                    if (bundle != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(5.dp)
                                .background(StardewColors.WoodBorderOuter.copy(alpha = 0.80f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${state.config.bodyType.label} • ${bundle.layers.size} layers • ${state.activeAnim.label}",
                                fontFamily = PixelBodyFont,
                                fontSize = 14.sp,
                                color = StardewColors.InkLight,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    // Active reaction bubble (♥ / ★ / Zzz / !) at TopEnd
                    if (state.reactionBadge != null) {
                        StardewPanel(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp),
                            backgroundColor = StardewColors.ParchmentLight,
                            outerWidth = 2.dp,
                            bevelWidth = 1.dp,
                            contentPadding = PaddingValues(horizontal = 7.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = state.reactionBadge,
                                fontFamily = PixelBodyFont,
                                fontSize = 18.sp,
                                color = StardewColors.BrickRed,
                            )
                        }
                    }
                }

                // Row 3 (44dp): Horizontal LazyRow with all 15 animation test buttons
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(AnimType.entries) { anim ->
                        val active = state.activeAnim == anim
                        StardewButton(
                            onClick = { vm.selectAnim(anim) },
                            selected = active,
                            style = when {
                                active && (anim == AnimType.SLEEP || anim == AnimType.WORK || anim == AnimType.EAT || anim == AnimType.CHILL) ->
                                    StardewButtonStyle.FOREST_GREEN
                                active -> StardewButtonStyle.ACTIVE_GOLD
                                else -> StardewButtonStyle.WOOD_DARK
                            },
                            modifier = Modifier
                                .height(38.dp)
                                .widthIn(min = 66.dp),
                            contentPadding = PaddingValues(vertical = 3.dp, horizontal = 8.dp),
                        ) {
                            val isDarkActive = active &&
                                (anim == AnimType.SLEEP || anim == AnimType.WORK || anim == AnimType.EAT || anim == AnimType.CHILL)
                            Text(
                                text = anim.label,
                                fontFamily = PixelBodyFont,
                                fontSize = 16.sp,
                                color = if (active && !isDarkActive) StardewColors.InkCoffee else StardewColors.InkLight,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        // 3. BOTTOM HALF (weight 0.54f): 8-Tab Modular Wardrobe Panel (Warm Parchment #F6E2B3)
        StardewPanel(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.54f),
            backgroundColor = StardewColors.Parchment,
            contentPadding = PaddingValues(6.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Horizontal 8-Tab Wardrobe Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    WardrobeTab.entries.forEach { tab ->
                        val selected = state.selectedTab == tab
                        StardewButton(
                            onClick = { vm.selectTab(tab) },
                            selected = selected,
                            style = if (selected) StardewButtonStyle.ACTIVE_BRICK else StardewButtonStyle.PARCHMENT,
                            modifier = Modifier.widthIn(min = 84.dp),
                            contentPadding = PaddingValues(vertical = 5.dp, horizontal = 8.dp),
                        ) {
                            Text(
                                text = "${tab.icon} ${tab.label}",
                                fontFamily = PixelBodyFont,
                                fontSize = 16.sp,
                                color = if (selected) StardewColors.InkLight else StardewColors.InkCoffee,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                // Active Wardrobe Tab Grid Content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WardrobeTabContent(state = state, vm = vm)
                }

                // Bottom primary action: Save & Release Frameless Overlay Pet
                StardewButton(
                    onClick = onReleaseToScreen,
                    style = StardewButtonStyle.FOREST_GREEN,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "✨ Lưu & Thả ra màn hình",
                        fontFamily = PixelBodyFont,
                        fontSize = 19.sp,
                        color = StardewColors.InkLight,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun WardrobeTabContent(
    state: CharacterUiState,
    vm: CharacterViewModel,
) {
    val cfg = state.config
    val body = cfg.bodyType.key
    val basePack = "base_$body"

    when (state.selectedTab) {
        WardrobeTab.BODY_SKIN -> {
            StardewSectionHeader("Màu da")
            GridRows(items = SkinTone.entries, columns = 3) { skin ->
                val thumbKey = "$basePack:01_body/${cfg.gender.key}_${skin.key}_idle"
                StardewWardrobeTile(
                    label = skin.label,
                    selected = cfg.skinTone == skin,
                    thumbnail = state.thumbnails[thumbKey],
                    swatchColor = Color(skin.swatchColor),
                    onClick = { vm.updateSkinTone(skin) },
                )
            }
            StardewSectionHeader("Dáng người")
            GridRows(items = BodyType.entries, columns = 3) { b ->
                val thumbKey = "base_${b.key}:01_body/${cfg.gender.key}_${cfg.skinTone.key}_idle"
                StardewWardrobeTile(
                    label = b.label,
                    selected = cfg.bodyType == b,
                    thumbnail = state.thumbnails[thumbKey],
                    onClick = { vm.updateBodyType(b) },
                )
            }
        }

        WardrobeTab.FACE -> {
            StardewSectionHeader("Khuôn mặt")
            GridRows(items = FaceType.entries, columns = 3) { face ->
                val thumbKey = "$basePack:02_face/${face.key}_${cfg.skinTone.key}_idle"
                StardewWardrobeTile(
                    label = face.label,
                    selected = cfg.faceType == face,
                    thumbnail = state.thumbnails[thumbKey],
                    onClick = { vm.updateFaceType(face) },
                )
            }
        }

        WardrobeTab.HAIR -> {
            StardewSectionHeader("Màu tóc")
            GridRows(items = HairColor.entries, columns = 2) { hc ->
                StardewWardrobeTile(
                    label = hc.label,
                    selected = cfg.hairColor == hc,
                    swatchColor = Color(hc.swatchColor),
                    onClick = { vm.updateHairColor(hc) },
                )
            }
            StardewSectionHeader("Kiểu tóc")
            GridRows(items = HairStyle.entries, columns = 3) { hair ->
                val thumbKey = "$basePack:06_hair/${hair.key}_${cfg.hairColor.key}_idle"
                StardewWardrobeTile(
                    label = hair.label,
                    selected = cfg.hairStyle == hair,
                    thumbnail = state.thumbnails[thumbKey],
                    onClick = { vm.updateHairStyle(hair) },
                )
            }
        }

        WardrobeTab.TOPS -> {
            StardewSectionHeader("Áo")
            GridRows(items = TopStyle.entries, columns = 3) { top ->
                val thumbKey = "$basePack:05_tops/${top.key}_idle"
                StardewWardrobeTile(
                    label = top.label,
                    selected = cfg.topStyle == top,
                    thumbnail = state.thumbnails[thumbKey],
                    onClick = { vm.updateTopStyle(top) },
                )
            }
        }

        WardrobeTab.BOTTOMS -> {
            StardewSectionHeader("Quần / Váy")
            GridRows(items = BottomStyle.entries, columns = 3) { bottom ->
                val thumbKey = "$basePack:04_bottoms/${bottom.key}_idle"
                StardewWardrobeTile(
                    label = bottom.label,
                    selected = cfg.bottomStyle == bottom,
                    thumbnail = state.thumbnails[thumbKey],
                    onClick = { vm.updateBottomStyle(bottom) },
                )
            }
        }

        WardrobeTab.SHOES -> {
            StardewSectionHeader("Giày")
            GridRows(items = ShoeStyle.entries, columns = 3) { shoe ->
                val thumbKey = "$basePack:03_shoes/${shoe.key}_idle"
                StardewWardrobeTile(
                    label = shoe.label,
                    selected = cfg.shoeStyle == shoe,
                    thumbnail = state.thumbnails[thumbKey],
                    onClick = { vm.updateShoeStyle(shoe) },
                )
            }
        }

        WardrobeTab.GLASSES -> {
            StardewSectionHeader("Kính mắt")
            GridRows(items = GlassStyle.entries, columns = 2) { glass ->
                val thumbKey = if (glass == GlassStyle.NONE) "" else "$basePack:07_glasses/${glass.key}_idle"
                StardewWardrobeTile(
                    label = glass.label,
                    selected = cfg.glassStyle == glass,
                    thumbnail = state.thumbnails[thumbKey],
                    onClick = { vm.updateGlassStyle(glass) },
                )
            }
        }

        WardrobeTab.HATS -> {
            StardewSectionHeader("Mũ & Phụ kiện đầu")
            GridRows(items = HatStyle.entries, columns = 3) { hat ->
                val thumbKey = if (hat == HatStyle.NONE) "" else "$basePack:08_hats/${hat.key}_idle"
                StardewWardrobeTile(
                    label = hat.label,
                    selected = cfg.hatStyle == hat,
                    thumbnail = state.thumbnails[thumbKey],
                    onClick = { vm.updateHatStyle(hat) },
                )
            }
        }

        WardrobeTab.PROPS -> {
            StardewSectionHeader("Đạo cụ hoạt động (Lớp 9)")
            GridRows(items = PropStyle.entries, columns = 3) { prop ->
                val thumbKey = prop.compatibleAnim?.let { anim ->
                    "${ModularCharacterConfig.PROPS_ATLAS_PACK}:$body/09_props/${prop.key}_${anim.key}"
                } ?: ""
                StardewWardrobeTile(
                    label = prop.label,
                    selected = cfg.propStyle == prop,
                    thumbnail = state.thumbnails[thumbKey],
                    onClick = { vm.updatePropStyle(prop) },
                )
            }
        }
    }
}

@Composable
private fun <T> GridRows(
    items: List<T>,
    columns: Int,
    itemContent: @Composable (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowItems.forEach { item ->
                    Box(modifier = Modifier.weight(1f)) {
                        itemContent(item)
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
