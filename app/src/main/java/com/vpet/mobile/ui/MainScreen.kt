package com.vpet.mobile.ui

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vpet.mobile.engine.CozyPreviewBackdrop
import com.vpet.mobile.engine.ModularCharacterCanvas
import com.vpet.mobile.model.BodyType
import com.vpet.mobile.model.BottomStyle
import com.vpet.mobile.model.EyeColor
import com.vpet.mobile.model.FaceType
import com.vpet.mobile.model.FacialDetail
import com.vpet.mobile.model.Gender
import com.vpet.mobile.model.GlassStyle
import com.vpet.mobile.model.HairColor
import com.vpet.mobile.model.HairStyle
import com.vpet.mobile.model.HatStyle
import com.vpet.mobile.model.MainSectionTab
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.PetActivity
import com.vpet.mobile.model.PetStats
import com.vpet.mobile.model.ShopCatalog
import com.vpet.mobile.model.ShopConsumableItem
import com.vpet.mobile.model.ShopSubTab
import com.vpet.mobile.model.ShoeStyle
import com.vpet.mobile.model.SkinTone
import com.vpet.mobile.model.TopStyle
import com.vpet.mobile.model.WardrobeSubTab
import com.vpet.mobile.ui.components.CozyItemCard
import com.vpet.mobile.ui.components.CozyPillChip
import com.vpet.mobile.ui.components.CozySectionHeader
import com.vpet.mobile.ui.components.PixelIcon
import com.vpet.mobile.ui.theme.CozyColors
import com.vpet.mobile.viewmodel.CharacterUiState
import com.vpet.mobile.viewmodel.CharacterViewModel

@Composable
fun MainScreen(
    state: CharacterUiState,
    vm: CharacterViewModel,
    onSummonPet: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CozyColors.SkyTop, CozyColors.SkyBottom),
                ),
            )
            .statusBarsPadding(),
    ) {
        // ZONE A: Cozy Scenic Stage & Readable Stat Pills (weight 0.45f)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.45f)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TopHeaderBar(
                coins = state.saveData.coins,
                onSummonPet = onSummonPet,
            )

            // 2x2 Readable Stat Pills with Custom Pixel Icons
            StatPillsGrid(stats = state.saveData.stats)

            // Scenic Stage with 136.dp HD Character & Floating Glass-Cream Pill Controls
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.5.dp, CozyColors.IvorySurface.copy(alpha = 0.85f), RoundedCornerShape(20.dp)),
            ) {
                CozyPreviewBackdrop(modifier = Modifier.fillMaxSize())

                val bundle = state.renderBundle
                if (state.isLoading) {
                    CircularProgressIndicator(
                        color = CozyColors.Terracotta,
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
                            .align(Alignment.Center)
                            .padding(bottom = 22.dp)
                            .size(136.dp),
                    )
                } else {
                    Text(
                        text = "Spritesheet unavailable",
                        fontSize = 13.sp,
                        color = CozyColors.TextPrimary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                // Top-Left Glass-Cream Status Pill: "Standard • Idle"
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CozyColors.IvorySurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, CozyColors.BorderWarm.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = "${state.config.bodyType.label} • ${state.activeAnim.label}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CozyColors.TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }

                // Top-Right Floating Glass-Cream Gender Toggles (18.dp HD icons)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Gender.entries.forEach { gender ->
                        val active = state.config.gender == gender
                        val iconName = if (gender == Gender.FEMALE) "ic_gender_female" else "ic_gender_male"
                        CozyPillChip(
                            label = "",
                            leadingIconName = iconName,
                            iconSize = 18.dp,
                            selected = active,
                            onClick = { vm.updateGender(gender) },
                            selectedContainerColor = CozyColors.Terracotta,
                            selectedContentColor = CozyColors.TextOnAccent,
                            unselectedContainerColor = CozyColors.IvorySurface.copy(alpha = 0.90f),
                            borderColor = if (active) CozyColors.Terracotta else CozyColors.BorderWarm.copy(alpha = 0.45f),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                        )
                    }
                }

                // Bottom-Center Scrollable 6 Body Variant Chips below the wooden platform
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    BodyType.entries.forEach { body ->
                        val active = state.config.bodyType == body
                        val available = state.availableBodyTypes.contains(body)
                        CozyPillChip(
                            label = body.shortLabel,
                            selected = active,
                            enabled = available,
                            onClick = { vm.updateBodyType(body) },
                            selectedContainerColor = CozyColors.BorderDeep,
                            selectedContentColor = CozyColors.TextOnAccent,
                            unselectedContainerColor = CozyColors.IvorySurface.copy(alpha = 0.92f),
                            borderColor = if (active) CozyColors.BorderDeep else CozyColors.BorderWarm.copy(alpha = 0.45f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                // Floating Reaction Badge (above bottom body chips)
                if (state.reactionBadge != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CozyColors.IvorySurface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, CozyColors.Terracotta),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 8.dp, bottom = 44.dp),
                    ) {
                        Text(
                            text = state.reactionBadge,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = CozyColors.Terracotta,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                // Feedback Pill Banner (above bottom body chips)
                if (state.feedbackBanner != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CozyColors.TextPrimary.copy(alpha = 0.90f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 44.dp, start = 12.dp, end = 12.dp),
                    ) {
                        Text(
                            text = state.feedbackBanner,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFDE68A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        // ZONE B: Refined Warm-Cream Bottom Sheet (Wardrobe / Shop / Interact)
        val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.55f)
                .shadow(elevation = 10.dp, shape = sheetShape),
            shape = sheetShape,
            color = CozyColors.CreamSheet,
            border = BorderStroke(1.dp, CozyColors.BorderSoft),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Primary 3-Tab Segmented Pill Bar with PixelIcons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CozyColors.CreamSoft)
                        .border(1.dp, CozyColors.BorderSoft, RoundedCornerShape(16.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MainSectionTab.entries.forEach { tab ->
                        val selected = state.selectedSection == tab
                        val iconName = when (tab) {
                            MainSectionTab.WARDROBE -> "ic_cat_wardrobe"
                            MainSectionTab.SHOP -> "ic_tab_shop"
                            MainSectionTab.INTERACT -> "ic_tab_play"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (selected) CozyColors.Terracotta else Color.Transparent)
                                .clickable { vm.selectSection(tab) },
                        ) {
                            PixelIcon(
                                name = iconName,
                                modifier = Modifier.size(16.dp),
                                fallbackTint = if (selected) CozyColors.TextOnAccent else CozyColors.TextSecondary,
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = tab.label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (selected) CozyColors.TextOnAccent else CozyColors.TextSecondary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                // Active Section Content
                when (state.selectedSection) {
                    MainSectionTab.WARDROBE -> WardrobeSection(
                        state = state,
                        vm = vm,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )

                    MainSectionTab.SHOP -> ShopSection(
                        state = state,
                        vm = vm,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )

                    MainSectionTab.INTERACT -> InteractSection(
                        state = state,
                        vm = vm,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TopHeaderBar(
    coins: Int,
    onSummonPet: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Coins Pill Badge
        Surface(
            shape = RoundedCornerShape(50),
            color = CozyColors.IvorySurface.copy(alpha = 0.95f),
            border = BorderStroke(1.2.dp, CozyColors.BorderWarm.copy(alpha = 0.6f)),
            shadowElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                PixelIcon(name = "ic_coin", modifier = Modifier.size(16.dp))
                Text(
                    text = "$coins",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CozyColors.TextPrimary,
                    maxLines = 1,
                )
            }
        }

        // Primary Summon Pet Pill Button
        Surface(
            onClick = onSummonPet,
            shape = RoundedCornerShape(50),
            color = CozyColors.SageGreen,
            border = BorderStroke(1.2.dp, CozyColors.SageGreenDark),
            shadowElevation = 3.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PixelIcon(
                    name = "ic_summon",
                    modifier = Modifier.size(16.dp),
                    fallbackTint = CozyColors.TextOnAccent,
                )
                Text(
                    text = "Summon Pet",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = CozyColors.TextOnAccent,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun StatPillsGrid(stats: PetStats) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StatPillCard(
                iconName = "ic_stat_hunger",
                label = "Hunger",
                value = stats.hunger,
                fillColor = CozyColors.StatHunger,
                trackColor = CozyColors.StatHungerBg,
                modifier = Modifier.weight(1f),
            )
            StatPillCard(
                iconName = "ic_stat_energy",
                label = "Energy",
                value = stats.energy,
                fillColor = CozyColors.StatEnergy,
                trackColor = CozyColors.StatEnergyBg,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StatPillCard(
                iconName = "ic_stat_mood",
                label = "Mood",
                value = stats.mood,
                fillColor = CozyColors.StatMood,
                trackColor = CozyColors.StatMoodBg,
                modifier = Modifier.weight(1f),
            )
            StatPillCard(
                iconName = "ic_stat_health",
                label = "Health",
                value = stats.health,
                fillColor = CozyColors.StatHealth,
                trackColor = CozyColors.StatHealthBg,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatPillCard(
    iconName: String,
    label: String,
    value: Int,
    fillColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val clamped = value.coerceIn(0, 100)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CozyColors.IvorySurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, CozyColors.BorderWarm.copy(alpha = 0.35f)),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PixelIcon(name = iconName, modifier = Modifier.size(14.dp), fallbackTint = fillColor)
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = CozyColors.TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Text(
                    text = "$clamped",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = fillColor,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(trackColor),
            ) {
                if (clamped > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(clamped / 100f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(fillColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun WardrobeSection(
    state: CharacterUiState,
    vm: CharacterViewModel,
    modifier: Modifier = Modifier,
) {
    val cfg = state.config
    val save = state.saveData
    val body = cfg.bodyType.key
    val basePack = "base_$body"
    val vnOutfitPack = ModularCharacterConfig.vnOutfitsPackFor(cfg.bodyType)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Pill-shaped category filter chips with PixelIcons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WardrobeSubTab.entries.forEach { tab ->
                CozyPillChip(
                    label = tab.label,
                    leadingIconName = tab.iconName,
                    selected = state.selectedWardrobeTab == tab,
                    onClick = { vm.selectWardrobeTab(tab) },
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (state.selectedWardrobeTab) {
                WardrobeSubTab.BODY -> {
                    CozySectionHeader("Body Type (6 Variants)")
                    GridRows(items = BodyType.entries, columns = 3) { bodyType ->
                        val available = state.availableBodyTypes.contains(bodyType)
                        CozyPillChip(
                            label = bodyType.label,
                            selected = cfg.bodyType == bodyType,
                            enabled = available,
                            onClick = { vm.updateBodyType(bodyType) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        )
                    }
                    CozySectionHeader("Skin Tone (6 Tones)")
                    GridRows(items = SkinTone.entries, columns = 3) { skin ->
                        CozyItemCard(
                            label = skin.label,
                            selected = cfg.skinTone == skin,
                            swatchColor = Color(skin.swatchColor),
                            onClick = { vm.updateSkinTone(skin) },
                        )
                    }
                }

                WardrobeSubTab.FACE -> {
                    CozySectionHeader("Eye Style (4 Styles)")
                    GridRows(items = FaceType.entries, columns = 2) { face ->
                        val thumbKey = "$basePack:02_face/${face.key}_${cfg.skinTone.spriteToneKey}_idle"
                        CozyItemCard(
                            label = face.label,
                            selected = cfg.faceType == face,
                            thumbnail = state.thumbnails[thumbKey],
                            onClick = { vm.updateFaceType(face) },
                        )
                    }
                    CozySectionHeader("Eye Color (6 Colors)")
                    GridRows(items = EyeColor.entries, columns = 3) { eyeColor ->
                        CozyItemCard(
                            label = eyeColor.label,
                            selected = cfg.eyeColor == eyeColor,
                            swatchColor = Color(eyeColor.swatchColor),
                            onClick = { vm.updateEyeColor(eyeColor) },
                        )
                    }
                    CozySectionHeader("Facial Detail (6 Styles)")
                    GridRows(items = FacialDetail.entries, columns = 3) { detail ->
                        CozyPillChip(
                            label = detail.label,
                            selected = cfg.facialDetail == detail,
                            onClick = { vm.updateFacialDetail(detail) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        )
                    }
                }

                WardrobeSubTab.HAIR -> {
                    CozySectionHeader("Hair Color (6 Colors)")
                    GridRows(items = HairColor.entries, columns = 3) { hc ->
                        CozyItemCard(
                            label = hc.label,
                            selected = cfg.hairColor == hc,
                            swatchColor = Color(hc.swatchColor),
                            onClick = { vm.updateHairColor(hc) },
                        )
                    }
                    CozySectionHeader("Hairstyles (10 Styles)")
                    GridRows(items = HairStyle.entries, columns = 3) { hair ->
                        val thumbKey = "$basePack:06_hair/${hair.key}_${cfg.hairColor.spriteColorKey}_idle"
                        CozyItemCard(
                            label = hair.label,
                            selected = cfg.hairStyle == hair,
                            thumbnail = state.thumbnails[thumbKey],
                            onClick = { vm.updateHairStyle(hair) },
                        )
                    }
                }

                WardrobeSubTab.TOPS -> {
                    CozySectionHeader("Tops & Outfits")
                    val ownedTops = TopStyle.entries.filter { save.isTopUnlocked(it) }
                    val lockedTops = TopStyle.entries.filterNot { save.isTopUnlocked(it) }
                    GridRows(items = ownedTops, columns = 3) { top ->
                        val pack = if (top.isVnOutfit) vnOutfitPack else basePack
                        val thumbKey = "$pack:05_tops/${top.key}_idle"
                        CozyItemCard(
                            label = top.label,
                            selected = cfg.topStyle == top,
                            thumbnail = state.thumbnails[thumbKey],
                            onClick = { vm.updateTopStyle(top) },
                        )
                    }
                    if (lockedTops.isNotEmpty()) {
                        CozySectionHeader("Unlock in Shop")
                        GridRows(items = lockedTops, columns = 3) { top ->
                            val thumbKey = "$vnOutfitPack:05_tops/${top.key}_idle"
                            CozyItemCard(
                                label = top.label,
                                selected = false,
                                thumbnail = state.thumbnails[thumbKey],
                                badgeText = "Shop",
                                badgeColor = CozyColors.Terracotta,
                                locked = true,
                                onClick = { vm.updateTopStyle(top) },
                            )
                        }
                    }
                }

                WardrobeSubTab.BOTTOMS -> {
                    CozySectionHeader("Bottoms")
                    val ownedBottoms = BottomStyle.entries.filter { save.isBottomUnlocked(it) }
                    val lockedBottoms = BottomStyle.entries.filterNot { save.isBottomUnlocked(it) }
                    GridRows(items = ownedBottoms, columns = 3) { bottom ->
                        val pack = if (bottom.isVnOutfit) vnOutfitPack else basePack
                        val thumbKey = "$pack:04_bottoms/${bottom.key}_idle"
                        CozyItemCard(
                            label = bottom.label,
                            selected = cfg.bottomStyle == bottom,
                            thumbnail = state.thumbnails[thumbKey],
                            onClick = { vm.updateBottomStyle(bottom) },
                        )
                    }
                    if (lockedBottoms.isNotEmpty()) {
                        CozySectionHeader("Unlock in Shop")
                        GridRows(items = lockedBottoms, columns = 3) { bottom ->
                            val thumbKey = "$vnOutfitPack:04_bottoms/${bottom.key}_idle"
                            CozyItemCard(
                                label = bottom.label,
                                selected = false,
                                thumbnail = state.thumbnails[thumbKey],
                                badgeText = "Shop",
                                badgeColor = CozyColors.Terracotta,
                                locked = true,
                                onClick = { vm.updateBottomStyle(bottom) },
                            )
                        }
                    }
                }

                WardrobeSubTab.SHOES -> {
                    CozySectionHeader("Shoes")
                    GridRows(items = ShoeStyle.entries, columns = 3) { shoe ->
                        val thumbKey = "$basePack:03_shoes/${shoe.key}_idle"
                        CozyItemCard(
                            label = shoe.label,
                            selected = cfg.shoeStyle == shoe,
                            thumbnail = state.thumbnails[thumbKey],
                            onClick = { vm.updateShoeStyle(shoe) },
                        )
                    }
                }

                WardrobeSubTab.HATS -> {
                    CozySectionHeader("Hats & Headwear")
                    val ownedHats = HatStyle.entries.filter { save.isHatUnlocked(it) }
                    val lockedHats = HatStyle.entries.filterNot { save.isHatUnlocked(it) }
                    GridRows(items = ownedHats, columns = 3) { hat ->
                        val pack = if (hat.isVnOutfit) vnOutfitPack else basePack
                        val thumbKey = if (hat == HatStyle.NONE) "" else "$pack:08_hats/${hat.key}_idle"
                        CozyItemCard(
                            label = hat.label,
                            selected = cfg.hatStyle == hat,
                            thumbnail = state.thumbnails[thumbKey],
                            onClick = { vm.updateHatStyle(hat) },
                        )
                    }
                    if (lockedHats.isNotEmpty()) {
                        CozySectionHeader("Unlock in Shop")
                        GridRows(items = lockedHats, columns = 3) { hat ->
                            val thumbKey = "$vnOutfitPack:08_hats/${hat.key}_idle"
                            CozyItemCard(
                                label = hat.label,
                                selected = false,
                                thumbnail = state.thumbnails[thumbKey],
                                badgeText = "Shop",
                                badgeColor = CozyColors.Terracotta,
                                locked = true,
                                onClick = { vm.updateHatStyle(hat) },
                            )
                        }
                    }
                }

                WardrobeSubTab.GLASSES -> {
                    CozySectionHeader("Glasses")
                    GridRows(items = GlassStyle.entries, columns = 2) { glass ->
                        val thumbKey = if (glass == GlassStyle.NONE) "" else "$basePack:07_glasses/${glass.key}_idle"
                        CozyItemCard(
                            label = glass.label,
                            selected = cfg.glassStyle == glass,
                            thumbnail = state.thumbnails[thumbKey],
                            onClick = { vm.updateGlassStyle(glass) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ShopSection(
    state: CharacterUiState,
    vm: CharacterViewModel,
    modifier: Modifier = Modifier,
) {
    val vnOutfitPack = ModularCharacterConfig.vnOutfitsPackFor(state.config.bodyType)
    val save = state.saveData

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ShopSubTab.entries.forEach { tab ->
                CozyPillChip(
                    label = tab.label,
                    leadingIconName = tab.iconName,
                    selected = state.selectedShopTab == tab,
                    onClick = { vm.selectShopTab(tab) },
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (state.selectedShopTab) {
                ShopSubTab.OUTFITS -> {
                    CozySectionHeader("Special Outfits & Hats")
                    GridRows(items = ShopCatalog.outfitsAndHats, columns = 3) { item ->
                        val owned = save.unlockedIds.contains(item.unlockId)
                        val thumbKey = "$vnOutfitPack:${item.previewEntryKey()}"
                        CozyItemCard(
                            label = item.name,
                            selected = owned,
                            thumbnail = state.thumbnails[thumbKey],
                            pillText = if (owned) "Owned" else "${item.price}",
                            pillIconName = if (owned) null else "ic_coin",
                            pillContainerColor = if (owned) CozyColors.StatHealthBg else CozyColors.GoldCoinBg,
                            pillTextColor = if (owned) CozyColors.SageGreenDark else CozyColors.TextPrimary,
                            onClick = { vm.purchaseOutfit(item) },
                        )
                    }
                }

                ShopSubTab.BLANKETS -> {
                    CozySectionHeader("Blankets & Puffy Duvets (8 Styles)")
                    GridRows(items = ShopCatalog.blankets, columns = 2) { item ->
                        val owned = save.isBlanketOwned(item.id)
                        val equipped = save.equippedBlanketId == item.id
                        val thumbKey = "${ModularCharacterConfig.VN_BLANKETS_ATLAS_PACK}:${item.thumbEntryKey}"
                        CozyItemCard(
                            label = item.name,
                            selected = equipped,
                            thumbnail = state.thumbnails[thumbKey],
                            swatchColor = Color(item.swatchColor),
                            pillText = when {
                                equipped -> "Equipped"
                                owned -> "Owned"
                                else -> "${item.price}"
                            },
                            pillIconName = if (equipped || owned) null else "ic_coin",
                            pillContainerColor = when {
                                equipped -> CozyColors.Terracotta
                                owned -> CozyColors.StatHealthBg
                                else -> CozyColors.GoldCoinBg
                            },
                            pillTextColor = when {
                                equipped -> CozyColors.TextOnAccent
                                owned -> CozyColors.SageGreenDark
                                else -> CozyColors.TextPrimary
                            },
                            badgeText = item.type.label,
                            badgeColor = CozyColors.BorderDeep,
                            onClick = { vm.purchaseBlanket(item) },
                        )
                    }
                }

                ShopSubTab.FOOD -> {
                    CozySectionHeader("Vietnamese Food (16 Dishes)")
                    ConsumableShopGrid(
                        items = ShopCatalog.foodItems,
                        state = state,
                        onBuy = vm::purchaseConsumable,
                    )
                }

                ShopSubTab.DRINKS -> {
                    CozySectionHeader("Vietnamese Drinks (16 Beverages)")
                    ConsumableShopGrid(
                        items = ShopCatalog.drinkItems,
                        state = state,
                        onBuy = vm::purchaseConsumable,
                    )
                }

                ShopSubTab.MEDICINE -> {
                    CozySectionHeader("Health & Medicine (16 Items)")
                    ConsumableShopGrid(
                        items = ShopCatalog.medicineItems,
                        state = state,
                        onBuy = vm::purchaseConsumable,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ConsumableShopGrid(
    items: List<ShopConsumableItem>,
    state: CharacterUiState,
    onBuy: (ShopConsumableItem) -> Unit,
) {
    GridRows(items = items, columns = 3) { item ->
        val ownedQty = state.saveData.quantityOf(item.id)
        val thumbKey = "${ModularCharacterConfig.VN_PROPS_ATLAS_PACK}:${item.thumbEntryKey}"
        CozyItemCard(
            label = item.name,
            selected = ownedQty > 0,
            thumbnail = state.thumbnails[thumbKey],
            pillText = "${item.price}",
            pillIconName = "ic_coin",
            pillContainerColor = CozyColors.GoldCoinBg,
            pillTextColor = CozyColors.TextPrimary,
            badgeText = if (ownedQty > 0) "x$ownedQty" else null,
            badgeColor = CozyColors.BorderDeep,
            onClick = { onBuy(item) },
        )
    }
}

private data class ActivityBadgeSpec(
    val text: String,
    val iconName: String,
    val bg: Color,
    val fg: Color,
)

@Composable
private fun InteractSection(
    state: CharacterUiState,
    vm: CharacterViewModel,
    modifier: Modifier = Modifier,
) {
    val ownedConsumables = state.saveData.inventory.entries
        .filter { it.value > 0 }
        .mapNotNull { (id, qty) -> ShopCatalog.consumablesById[id]?.let { it to qty } }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CozySectionHeader("Activities")
        GridRows(items = PetActivity.entries, columns = 2) { activity ->
            val active = state.activeAnim == activity.anim
            val (iconName, shortTitle, badges) = activityCardMeta(activity)
            Surface(
                onClick = { vm.performActivity(activity) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (active) CozyColors.StatHealthBg else CozyColors.IvorySurface,
                border = BorderStroke(
                    width = if (active) 1.5.dp else 1.dp,
                    color = if (active) CozyColors.SageGreen else CozyColors.BorderSoft,
                ),
                shadowElevation = if (active) 3.dp else 1.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        PixelIcon(name = iconName, modifier = Modifier.size(18.dp))
                        Text(
                            text = shortTitle,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = CozyColors.TextPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        badges.forEach { badge ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(badge.bg)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = badge.text,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badge.fg,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                PixelIcon(
                                    name = badge.iconName,
                                    modifier = Modifier.size(10.dp),
                                    fallbackTint = badge.fg,
                                )
                            }
                        }
                    }
                }
            }
        }

        CozySectionHeader("Consumable Bag (${ownedConsumables.sumOf { it.second }} items)")
        if (ownedConsumables.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CozyColors.IvorySurface,
                border = BorderStroke(1.dp, CozyColors.BorderSoft),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Your bag is empty. Buy Food, Drinks & Meds!",
                        fontSize = 12.sp,
                        color = CozyColors.TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    CozyPillChip(
                        label = "Open Shop",
                        leadingIconName = "ic_tab_shop",
                        selected = true,
                        onClick = vm::openShopConsumables,
                    )
                }
            }
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ownedConsumables, key = { it.first.id }) { (item, qty) ->
                    val thumbKey = "${ModularCharacterConfig.VN_PROPS_ATLAS_PACK}:${item.thumbEntryKey}"
                    CozyItemCard(
                        label = item.name,
                        selected = false,
                        thumbnail = state.thumbnails[thumbKey],
                        pillText = if (item.animType.key == "heal") "Heal" else "Use",
                        pillContainerColor = CozyColors.StatHealthBg,
                        pillTextColor = CozyColors.SageGreenDark,
                        badgeText = "x$qty",
                        badgeColor = CozyColors.SageGreen,
                        onClick = { vm.useConsumable(item) },
                        modifier = Modifier.width(100.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

private fun activityCardMeta(activity: PetActivity): Triple<String, String, List<ActivityBadgeSpec>> =
    when (activity) {
        PetActivity.WORK -> Triple(
            "ic_act_work",
            "Work",
            listOf(
                ActivityBadgeSpec("+50", "ic_coin", CozyColors.GoldCoinBg, Color(0xFFB45309)),
                ActivityBadgeSpec("-15", "ic_stat_energy", CozyColors.StatEnergyBg, Color(0xFF0369A1)),
            ),
        )
        PetActivity.STUDY -> Triple(
            "ic_act_study",
            "Study",
            listOf(
                ActivityBadgeSpec("+30", "ic_coin", CozyColors.GoldCoinBg, Color(0xFFB45309)),
                ActivityBadgeSpec("-10", "ic_stat_energy", CozyColors.StatEnergyBg, Color(0xFF0369A1)),
            ),
        )
        PetActivity.READ_BOOK -> Triple(
            "ic_act_read",
            "Read Book",
            listOf(
                ActivityBadgeSpec("+15", "ic_stat_mood", CozyColors.StatMoodBg, Color(0xFFBE185D)),
                ActivityBadgeSpec("+10", "ic_stat_energy", CozyColors.StatEnergyBg, Color(0xFF0369A1)),
            ),
        )
        PetActivity.PC_GAMING -> Triple(
            "ic_act_gaming",
            "PC Gaming",
            listOf(
                ActivityBadgeSpec("+20", "ic_stat_mood", CozyColors.StatMoodBg, Color(0xFFBE185D)),
                ActivityBadgeSpec("-10", "ic_stat_energy", CozyColors.StatEnergyBg, Color(0xFF0369A1)),
            ),
        )
        PetActivity.WATCH_MOVIE -> Triple(
            "ic_act_movie",
            "Watch Movie",
            listOf(
                ActivityBadgeSpec("+25", "ic_stat_mood", CozyColors.StatMoodBg, Color(0xFFBE185D)),
                ActivityBadgeSpec("-5", "ic_stat_hunger", CozyColors.StatHungerBg, Color(0xFFB45309)),
            ),
        )
        PetActivity.REST_SLEEP -> Triple(
            "ic_act_sleep",
            "Sleep",
            listOf(
                ActivityBadgeSpec("+40", "ic_stat_energy", CozyColors.StatEnergyBg, Color(0xFF0369A1)),
            ),
        )
        PetActivity.CHAT_CHEER -> Triple(
            "ic_act_chat",
            "Chat",
            listOf(
                ActivityBadgeSpec("+10", "ic_stat_mood", CozyColors.StatMoodBg, Color(0xFFBE185D)),
                ActivityBadgeSpec("+10", "ic_coin", CozyColors.GoldCoinBg, Color(0xFFB45309)),
            ),
        )
    }

@Composable
private fun <T> GridRows(
    items: List<T>,
    columns: Int,
    itemContent: @Composable (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
