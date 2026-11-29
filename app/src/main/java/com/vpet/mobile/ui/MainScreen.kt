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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vpet.mobile.engine.CozyPreviewBackdrop
import com.vpet.mobile.engine.ModularCharacterCanvas
import com.vpet.mobile.model.BodyType
import com.vpet.mobile.model.BottomStyle
import com.vpet.mobile.model.FaceType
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
fun MainScreen(
    state: CharacterUiState,
    vm: CharacterViewModel,
    onSummonPet: () -> Unit,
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
        // ZONE A: Top Preview Stage (weight 0.44f)
        StardewPanel(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.44f),
            backgroundColor = StardewColors.WoodPlaque,
            contentPadding = PaddingValues(6.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                // Top Status Bar: Coins + Compact Stat Bars + Summon Pet button
                TopStatusBar(
                    coins = state.saveData.coins,
                    stats = state.saveData.stats,
                    onSummonPet = onSummonPet,
                )

                // Center Stage: Pixel Sky + Clouds + Wooden Platform + 104dp Character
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
                            text = "Spritesheet unavailable",
                            fontFamily = PixelBodyFont,
                            fontSize = 16.sp,
                            color = StardewColors.InkCoffee,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    // Top-Left Badge: "Standard • Idle"
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(5.dp)
                            .background(StardewColors.WoodBorderOuter.copy(alpha = 0.82f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "${state.config.bodyType.label} • ${state.activeAnim.label}",
                            fontFamily = PixelBodyFont,
                            fontSize = 14.sp,
                            color = StardewColors.InkLight,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    // Top-Right Quick Toggles: Gender (♀ / ♂) + Body Type (Chibi / Std / Tall)
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Gender.entries.forEach { gender ->
                                val active = state.config.gender == gender
                                StardewButton(
                                    onClick = { vm.updateGender(gender) },
                                    selected = active,
                                    style = if (active) StardewButtonStyle.ACTIVE_GOLD else StardewButtonStyle.PARCHMENT,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = gender.symbol,
                                        fontFamily = PixelBodyFont,
                                        fontSize = 14.sp,
                                        color = StardewColors.InkCoffee,
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            BodyType.entries.forEach { body ->
                                val active = state.config.bodyType == body
                                StardewButton(
                                    onClick = { vm.updateBodyType(body) },
                                    selected = active,
                                    style = if (active) StardewButtonStyle.ACTIVE_BRICK else StardewButtonStyle.PARCHMENT,
                                    contentPadding = PaddingValues(horizontal = 5.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = body.shortLabel,
                                        fontFamily = PixelBodyFont,
                                        fontSize = 12.sp,
                                        color = if (active) StardewColors.InkLight else StardewColors.InkCoffee,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // Floating Reaction Badge
                    if (state.reactionBadge != null) {
                        StardewPanel(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(5.dp),
                            backgroundColor = StardewColors.ParchmentLight,
                            outerWidth = 2.dp,
                            bevelWidth = 1.dp,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = state.reactionBadge,
                                fontFamily = PixelBodyFont,
                                fontSize = 16.sp,
                                color = StardewColors.BrickRed,
                            )
                        }
                    }

                    // Crisp Pixel Feedback Banner (Coins spent/earned, stats restored)
                    if (state.feedbackBanner != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 5.dp)
                                .background(StardewColors.WoodBorderOuter.copy(alpha = 0.88f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = state.feedbackBanner,
                                fontFamily = PixelBodyFont,
                                fontSize = 14.sp,
                                color = StardewColors.GoldenBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // ZONE B: Bottom Navigation Tabs (weight 0.56f) — Wardrobe | Shop | Interact
        StardewPanel(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.56f),
            backgroundColor = StardewColors.Parchment,
            contentPadding = PaddingValues(6.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Primary 3-Tab Navigation Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MainSectionTab.entries.forEach { tab ->
                        val selected = state.selectedSection == tab
                        val icon = when (tab) {
                            MainSectionTab.WARDROBE -> "👕"
                            MainSectionTab.SHOP -> "🛍"
                            MainSectionTab.INTERACT -> "⚡"
                        }
                        StardewButton(
                            onClick = { vm.selectSection(tab) },
                            selected = selected,
                            style = if (selected) StardewButtonStyle.ACTIVE_BRICK else StardewButtonStyle.WOOD_DARK,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "$icon ${tab.label}",
                                fontFamily = PixelBodyFont,
                                fontSize = 16.sp,
                                color = StardewColors.InkLight,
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
private fun TopStatusBar(
    coins: Int,
    stats: PetStats,
    onSummonPet: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Coins Badge
            StardewPanel(
                backgroundColor = StardewColors.ParchmentLight,
                outerWidth = 2.dp,
                bevelWidth = 1.dp,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "🪙 $coins",
                    fontFamily = PixelDisplayFont,
                    fontSize = 10.sp,
                    color = StardewColors.InkCoffee,
                    maxLines = 1,
                )
            }

            // Primary Summon Pet Button
            StardewButton(
                onClick = onSummonPet,
                style = StardewButtonStyle.FOREST_GREEN,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "✨ Summon Pet",
                    fontFamily = PixelBodyFont,
                    fontSize = 16.sp,
                    color = StardewColors.InkLight,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        // Compact 4 Stat Bars (Hunger, Energy, Mood, Health)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CompactStatBar("Hunger", stats.hunger, Color(0xFFE07A2F), Modifier.weight(1f))
            CompactStatBar("Energy", stats.energy, Color(0xFFD9B22B), Modifier.weight(1f))
            CompactStatBar("Mood", stats.mood, Color(0xFF4BA3D9), Modifier.weight(1f))
            CompactStatBar("Health", stats.health, Color(0xFF47A652), Modifier.weight(1f))
        }
    }
}

@Composable
private fun CompactStatBar(
    label: String,
    value: Int,
    fillColor: Color,
    modifier: Modifier = Modifier,
) {
    val clamped = value.coerceIn(0, 100)
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                fontFamily = PixelBodyFont,
                fontSize = 12.sp,
                color = StardewColors.InkLight,
                maxLines = 1,
            )
            Text(
                text = "$clamped",
                fontFamily = PixelBodyFont,
                fontSize = 12.sp,
                color = StardewColors.GoldenBright,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(StardewColors.WoodBorderOuter)
                .padding(1.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped / 100f)
                    .fillMaxHeight()
                    .background(fillColor),
            )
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
    val vnOutfitPack = "vn_outfits_$body"

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Sub-category bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            WardrobeSubTab.entries.forEach { tab ->
                val selected = state.selectedWardrobeTab == tab
                StardewButton(
                    onClick = { vm.selectWardrobeTab(tab) },
                    selected = selected,
                    style = if (selected) StardewButtonStyle.ACTIVE_GOLD else StardewButtonStyle.PARCHMENT,
                    modifier = Modifier.widthIn(min = 66.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = tab.label,
                        fontFamily = PixelBodyFont,
                        fontSize = 15.sp,
                        color = StardewColors.InkCoffee,
                        maxLines = 1,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            when (state.selectedWardrobeTab) {
                WardrobeSubTab.HAIR -> {
                    StardewSectionHeader("Hair Color")
                    GridRows(items = HairColor.entries, columns = 2) { hc ->
                        StardewWardrobeTile(
                            label = hc.label,
                            selected = cfg.hairColor == hc,
                            swatchColor = Color(hc.swatchColor),
                            onClick = { vm.updateHairColor(hc) },
                        )
                    }
                    StardewSectionHeader("Hairstyles")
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

                WardrobeSubTab.FACE -> {
                    StardewSectionHeader("Face Style")
                    GridRows(items = FaceType.entries, columns = 3) { face ->
                        val thumbKey = "$basePack:02_face/${face.key}_${cfg.skinTone.key}_idle"
                        StardewWardrobeTile(
                            label = face.label,
                            selected = cfg.faceType == face,
                            thumbnail = state.thumbnails[thumbKey],
                            onClick = { vm.updateFaceType(face) },
                        )
                    }
                    StardewSectionHeader("Skin Tone")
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
                }

                WardrobeSubTab.TOPS -> {
                    StardewSectionHeader("Tops & Outfits")
                    val ownedTops = TopStyle.entries.filter { save.isTopUnlocked(it) }
                    val lockedTops = TopStyle.entries.filterNot { save.isTopUnlocked(it) }
                    GridRows(items = ownedTops, columns = 3) { top ->
                        val pack = if (top.isVnOutfit) vnOutfitPack else basePack
                        val thumbKey = "$pack:05_tops/${top.key}_idle"
                        StardewWardrobeTile(
                            label = top.label,
                            selected = cfg.topStyle == top,
                            thumbnail = state.thumbnails[thumbKey],
                            onClick = { vm.updateTopStyle(top) },
                        )
                    }
                    if (lockedTops.isNotEmpty()) {
                        StardewSectionHeader("Unlock in Shop")
                        GridRows(items = lockedTops, columns = 3) { top ->
                            val thumbKey = "$vnOutfitPack:05_tops/${top.key}_idle"
                            StardewWardrobeTile(
                                label = top.label,
                                selected = false,
                                thumbnail = state.thumbnails[thumbKey],
                                badgeText = "🔒 Shop",
                                badgeColor = StardewColors.BrickRed,
                                locked = true,
                                onClick = { vm.updateTopStyle(top) },
                            )
                        }
                    }
                }

                WardrobeSubTab.BOTTOMS -> {
                    StardewSectionHeader("Bottoms")
                    val ownedBottoms = BottomStyle.entries.filter { save.isBottomUnlocked(it) }
                    val lockedBottoms = BottomStyle.entries.filterNot { save.isBottomUnlocked(it) }
                    GridRows(items = ownedBottoms, columns = 3) { bottom ->
                        val pack = if (bottom.isVnOutfit) vnOutfitPack else basePack
                        val thumbKey = "$pack:04_bottoms/${bottom.key}_idle"
                        StardewWardrobeTile(
                            label = bottom.label,
                            selected = cfg.bottomStyle == bottom,
                            thumbnail = state.thumbnails[thumbKey],
                            onClick = { vm.updateBottomStyle(bottom) },
                        )
                    }
                    if (lockedBottoms.isNotEmpty()) {
                        StardewSectionHeader("Unlock in Shop")
                        GridRows(items = lockedBottoms, columns = 3) { bottom ->
                            val thumbKey = "$vnOutfitPack:04_bottoms/${bottom.key}_idle"
                            StardewWardrobeTile(
                                label = bottom.label,
                                selected = false,
                                thumbnail = state.thumbnails[thumbKey],
                                badgeText = "🔒 Shop",
                                badgeColor = StardewColors.BrickRed,
                                locked = true,
                                onClick = { vm.updateBottomStyle(bottom) },
                            )
                        }
                    }
                }

                WardrobeSubTab.SHOES -> {
                    StardewSectionHeader("Shoes")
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

                WardrobeSubTab.HATS -> {
                    StardewSectionHeader("Hats & Headwear")
                    val ownedHats = HatStyle.entries.filter { save.isHatUnlocked(it) }
                    val lockedHats = HatStyle.entries.filterNot { save.isHatUnlocked(it) }
                    GridRows(items = ownedHats, columns = 3) { hat ->
                        val pack = if (hat.isVnOutfit) vnOutfitPack else basePack
                        val thumbKey = if (hat == HatStyle.NONE) "" else "$pack:08_hats/${hat.key}_idle"
                        StardewWardrobeTile(
                            label = hat.label,
                            selected = cfg.hatStyle == hat,
                            thumbnail = state.thumbnails[thumbKey],
                            onClick = { vm.updateHatStyle(hat) },
                        )
                    }
                    if (lockedHats.isNotEmpty()) {
                        StardewSectionHeader("Unlock in Shop")
                        GridRows(items = lockedHats, columns = 3) { hat ->
                            val thumbKey = "$vnOutfitPack:08_hats/${hat.key}_idle"
                            StardewWardrobeTile(
                                label = hat.label,
                                selected = false,
                                thumbnail = state.thumbnails[thumbKey],
                                badgeText = "🔒 Shop",
                                badgeColor = StardewColors.BrickRed,
                                locked = true,
                                onClick = { vm.updateHatStyle(hat) },
                            )
                        }
                    }
                }

                WardrobeSubTab.GLASSES -> {
                    StardewSectionHeader("Glasses")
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
            }
        }
    }
}

@Composable
private fun ShopSection(
    state: CharacterUiState,
    vm: CharacterViewModel,
    modifier: Modifier = Modifier,
) {
    val body = state.config.bodyType.key
    val vnOutfitPack = "vn_outfits_$body"
    val save = state.saveData

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Shop Sub-categories
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ShopSubTab.entries.forEach { tab ->
                val selected = state.selectedShopTab == tab
                StardewButton(
                    onClick = { vm.selectShopTab(tab) },
                    selected = selected,
                    style = if (selected) StardewButtonStyle.ACTIVE_GOLD else StardewButtonStyle.PARCHMENT,
                    modifier = Modifier.widthIn(min = 76.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = tab.label,
                        fontFamily = PixelBodyFont,
                        fontSize = 15.sp,
                        color = StardewColors.InkCoffee,
                        maxLines = 1,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            when (state.selectedShopTab) {
                ShopSubTab.OUTFITS -> {
                    StardewSectionHeader("Special Outfits & Hats")
                    GridRows(items = ShopCatalog.outfitsAndHats, columns = 3) { item ->
                        val owned = save.unlockedIds.contains(item.unlockId)
                        val thumbKey = "$vnOutfitPack:${item.previewEntryKey()}"
                        StardewWardrobeTile(
                            label = item.name,
                            selected = owned,
                            thumbnail = state.thumbnails[thumbKey],
                            subtitle = if (owned) "Owned" else "🪙 ${item.price}",
                            badgeText = if (owned) "Owned" else null,
                            badgeColor = StardewColors.ForestGreen,
                            onClick = { vm.purchaseOutfit(item) },
                        )
                    }
                }

                ShopSubTab.FOOD -> {
                    StardewSectionHeader("Vietnamese Food (16 Dishes)")
                    ConsumableShopGrid(
                        items = ShopCatalog.foodItems,
                        state = state,
                        onBuy = vm::purchaseConsumable,
                    )
                }

                ShopSubTab.DRINKS -> {
                    StardewSectionHeader("Vietnamese Drinks (16 Beverages)")
                    ConsumableShopGrid(
                        items = ShopCatalog.drinkItems,
                        state = state,
                        onBuy = vm::purchaseConsumable,
                    )
                }

                ShopSubTab.MEDICINE -> {
                    StardewSectionHeader("Health & Medicine (16 Items)")
                    ConsumableShopGrid(
                        items = ShopCatalog.medicineItems,
                        state = state,
                        onBuy = vm::purchaseConsumable,
                    )
                }
            }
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
        StardewWardrobeTile(
            label = item.name,
            selected = ownedQty > 0,
            thumbnail = state.thumbnails[thumbKey],
            subtitle = "🪙 ${item.price}",
            badgeText = if (ownedQty > 0) "x$ownedQty" else null,
            badgeColor = StardewColors.WoodBorderOuter,
            onClick = { onBuy(item) },
        )
    }
}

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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StardewSectionHeader("Activities")
        GridRows(items = PetActivity.entries, columns = 2) { activity ->
            val active = state.activeAnim == activity.anim
            StardewButton(
                onClick = { vm.performActivity(activity) },
                selected = active,
                style = if (active) StardewButtonStyle.FOREST_GREEN else StardewButtonStyle.PARCHMENT,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = activity.title,
                        fontFamily = PixelBodyFont,
                        fontSize = 16.sp,
                        color = if (active) StardewColors.InkLight else StardewColors.InkCoffee,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = activity.subtitle,
                        fontFamily = PixelBodyFont,
                        fontSize = 12.sp,
                        color = if (active) StardewColors.GoldenBright else StardewColors.InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        StardewSectionHeader("Consumable Bag (${ownedConsumables.sumOf { it.second }} items)")
        if (ownedConsumables.isEmpty()) {
            StardewPanel(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = StardewColors.ParchmentRecessed,
                outerWidth = 2.dp,
                bevelWidth = 1.dp,
                contentPadding = PaddingValues(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Your bag is empty. Buy Food, Drinks & Medicine!",
                        fontFamily = PixelBodyFont,
                        fontSize = 15.sp,
                        color = StardewColors.InkMuted,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    StardewButton(
                        onClick = vm::openShopConsumables,
                        style = StardewButtonStyle.ACTIVE_GOLD,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "Open Shop",
                            fontFamily = PixelBodyFont,
                            fontSize = 15.sp,
                            color = StardewColors.InkCoffee,
                        )
                    }
                }
            }
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(ownedConsumables, key = { it.first.id }) { (item, qty) ->
                    val thumbKey = "${ModularCharacterConfig.VN_PROPS_ATLAS_PACK}:${item.thumbEntryKey}"
                    StardewWardrobeTile(
                        label = item.name,
                        selected = false,
                        thumbnail = state.thumbnails[thumbKey],
                        subtitle = if (item.animType.key == "heal") "Heal" else "Use",
                        badgeText = "x$qty",
                        badgeColor = StardewColors.ForestGreen,
                        onClick = { vm.useConsumable(item) },
                        modifier = Modifier.width(96.dp),
                    )
                }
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
