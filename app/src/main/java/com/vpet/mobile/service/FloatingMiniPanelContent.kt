package com.vpet.mobile.service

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vpet.mobile.model.AtlasThumbnail
import com.vpet.mobile.model.GameSaveData
import com.vpet.mobile.model.GlassStyle
import com.vpet.mobile.model.HairStyle
import com.vpet.mobile.model.HatStyle
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.PetActivity
import com.vpet.mobile.model.ShopCatalog
import com.vpet.mobile.model.ShopConsumableItem
import com.vpet.mobile.model.ShopOutfitItem
import com.vpet.mobile.model.ShopSubTab
import com.vpet.mobile.model.TopStyle
import com.vpet.mobile.ui.components.StardewButton
import com.vpet.mobile.ui.components.StardewButtonStyle
import com.vpet.mobile.ui.components.StardewPanel
import com.vpet.mobile.ui.components.StardewWardrobeTile
import com.vpet.mobile.ui.theme.PixelBodyFont
import com.vpet.mobile.ui.theme.PixelDisplayFont
import com.vpet.mobile.ui.theme.StardewColors

enum class FloatingPanelTab(val label: String) {
    STATS("Stats"),
    INTERACT("Interact"),
    SHOP("Shop"),
    FOOD("Food"),
}

@Composable
fun FloatingMiniPanelContent(
    activeTab: FloatingPanelTab,
    config: ModularCharacterConfig,
    saveData: GameSaveData,
    thumbnails: Map<String, AtlasThumbnail>,
    feedbackMessage: String?,
    onSelectTab: (FloatingPanelTab) -> Unit,
    onClose: () -> Unit,
    onActivityClick: (PetActivity) -> Unit,
    onEquipTop: (TopStyle) -> Unit,
    onEquipHair: (HairStyle) -> Unit,
    onEquipHat: (HatStyle) -> Unit,
    onEquipGlass: (GlassStyle) -> Unit,
    onBuyOutfit: (ShopOutfitItem) -> Unit,
    onBuyConsumable: (ShopConsumableItem) -> Unit,
    onUseConsumable: (ShopConsumableItem) -> Unit,
) {
    var shopFilter by remember { mutableStateOf(ShopSubTab.OUTFITS) }

    StardewPanel(
        modifier = Modifier.fillMaxSize(),
        backgroundColor = StardewColors.Parchment.copy(alpha = 0.94f),
        outerWidth = 3.dp,
        bevelWidth = 2.dp,
        contentPadding = PaddingValues(6.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Header: Coins + Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .background(StardewColors.WoodBorderOuter)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "🪙 ${saveData.coins}",
                        fontFamily = PixelDisplayFont,
                        fontSize = 9.sp,
                        color = StardewColors.GoldenBright,
                        maxLines = 1,
                    )
                }
                StardewButton(
                    onClick = onClose,
                    style = StardewButtonStyle.ACTIVE_BRICK,
                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = "✕",
                        fontFamily = PixelBodyFont,
                        fontSize = 14.sp,
                        color = StardewColors.InkLight,
                    )
                }
            }

            // 4 Top Tabs: Stats | Interact | Shop | Food
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                FloatingPanelTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    StardewButton(
                        onClick = { onSelectTab(tab) },
                        selected = selected,
                        style = if (selected) StardewButtonStyle.ACTIVE_GOLD else StardewButtonStyle.WOOD_DARK,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = tab.label,
                            fontFamily = PixelBodyFont,
                            fontSize = 13.sp,
                            color = if (selected) StardewColors.InkCoffee else StardewColors.InkLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Optional feedback banner
            if (!feedbackMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StardewColors.WoodBorderOuter)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = feedbackMessage,
                        fontFamily = PixelBodyFont,
                        fontSize = 13.sp,
                        color = StardewColors.GoldenBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Scrollable Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                when (activeTab) {
                    FloatingPanelTab.STATS -> {
                        MiniStatsBody(
                            config = config,
                            saveData = saveData,
                            onEquipTop = onEquipTop,
                            onEquipHair = onEquipHair,
                            onEquipHat = onEquipHat,
                            onEquipGlass = onEquipGlass,
                        )
                    }

                    FloatingPanelTab.INTERACT -> {
                        MiniInteractBody(
                            onActivityClick = onActivityClick,
                        )
                    }

                    FloatingPanelTab.SHOP -> {
                        MiniShopBody(
                            bodyKey = config.bodyType.key,
                            saveData = saveData,
                            thumbnails = thumbnails,
                            shopFilter = shopFilter,
                            onFilterSelected = { shopFilter = it },
                            onBuyOutfit = onBuyOutfit,
                            onBuyConsumable = onBuyConsumable,
                        )
                    }

                    FloatingPanelTab.FOOD -> {
                        MiniFoodBagBody(
                            saveData = saveData,
                            thumbnails = thumbnails,
                            onUseConsumable = onUseConsumable,
                            onOpenShop = {
                                shopFilter = ShopSubTab.FOOD
                                onSelectTab(FloatingPanelTab.SHOP)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatsBody(
    config: ModularCharacterConfig,
    saveData: GameSaveData,
    onEquipTop: (TopStyle) -> Unit,
    onEquipHair: (HairStyle) -> Unit,
    onEquipHat: (HatStyle) -> Unit,
    onEquipGlass: (GlassStyle) -> Unit,
) {
    val stats = saveData.stats
    val isPoorCondition = stats.mood < 50 || stats.hunger < 40 || stats.health < 40

    // Status Header + Condition Indicator
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "Pet Status",
            fontFamily = PixelBodyFont,
            fontSize = 15.sp,
            color = StardewColors.BrickRed,
        )
        Box(
            modifier = Modifier
                .background(if (isPoorCondition) StardewColors.BrickRed else StardewColors.ForestGreen)
                .padding(horizontal = 5.dp, vertical = 1.dp),
        ) {
            Text(
                text = if (isPoorCondition) "Needs Care!" else "Feeling Good",
                fontFamily = PixelBodyFont,
                fontSize = 12.sp,
                color = StardewColors.InkLight,
                maxLines = 1,
            )
        }
    }

    // 4 Stat Progress Bars (0–100), warning red/amber when < 40
    StatProgressRow(
        label = "Hunger",
        value = stats.hunger,
        normalColor = StardewColors.GoldenStraw,
    )
    StatProgressRow(
        label = "Energy",
        value = stats.energy,
        normalColor = Color(0xFF4A90C2),
    )
    StatProgressRow(
        label = "Mood",
        value = stats.mood,
        normalColor = Color(0xFFD98A4E),
    )
    StatProgressRow(
        label = "Health",
        value = stats.health,
        normalColor = StardewColors.ForestGreen,
    )

    Spacer(Modifier.height(2.dp))
    Text(
        text = "Owned Wardrobe",
        fontFamily = PixelBodyFont,
        fontSize = 15.sp,
        color = StardewColors.BrickRed,
    )

    // Compact horizontal selectors: Outfits, Hair, Hats, Glasses
    val ownedTops = TopStyle.entries.filter { saveData.isTopUnlocked(it) }
    WardrobeHorizontalRow(
        categoryLabel = "Outfits",
        items = ownedTops,
        selectedItem = config.topStyle,
        itemLabel = { it.label },
        onSelect = onEquipTop,
    )

    WardrobeHorizontalRow(
        categoryLabel = "Hair",
        items = HairStyle.entries,
        selectedItem = config.hairStyle,
        itemLabel = { it.label },
        onSelect = onEquipHair,
    )

    val ownedHats = HatStyle.entries.filter { saveData.isHatUnlocked(it) }
    WardrobeHorizontalRow(
        categoryLabel = "Hats",
        items = ownedHats,
        selectedItem = config.hatStyle,
        itemLabel = { it.label },
        onSelect = onEquipHat,
    )

    WardrobeHorizontalRow(
        categoryLabel = "Glasses",
        items = GlassStyle.entries,
        selectedItem = config.glassStyle,
        itemLabel = { it.label },
        onSelect = onEquipGlass,
    )
}

@Composable
private fun StatProgressRow(
    label: String,
    value: Int,
    normalColor: Color,
) {
    val clamped = value.coerceIn(0, 100)
    val isLow = clamped < 40
    val barColor = when {
        clamped < 25 -> Color(0xFFD32F2F)
        isLow -> Color(0xFFE07A22)
        else -> normalColor
    }
    val labelColor = if (isLow) StardewColors.BrickRed else StardewColors.InkCoffee

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (isLow) "$label !" else label,
                fontFamily = PixelBodyFont,
                fontSize = 13.sp,
                color = labelColor,
                maxLines = 1,
            )
            Text(
                text = "$clamped/100",
                fontFamily = PixelBodyFont,
                fontSize = 13.sp,
                color = labelColor,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(StardewColors.WoodBorderOuter)
                .padding(1.5.dp)
                .background(StardewColors.ParchmentRecessed),
        ) {
            if (clamped > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped / 100f)
                        .fillMaxHeight()
                        .background(barColor),
                )
            }
        }
    }
}

@Composable
private fun <T> WardrobeHorizontalRow(
    categoryLabel: String,
    items: List<T>,
    selectedItem: T,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = categoryLabel,
            fontFamily = PixelBodyFont,
            fontSize = 13.sp,
            color = StardewColors.InkMuted,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items.forEach { item ->
                val active = item == selectedItem
                StardewButton(
                    onClick = { onSelect(item) },
                    selected = active,
                    style = if (active) StardewButtonStyle.FOREST_GREEN else StardewButtonStyle.PARCHMENT,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = itemLabel(item),
                        fontFamily = PixelBodyFont,
                        fontSize = 12.sp,
                        color = if (active) StardewColors.InkLight else StardewColors.InkCoffee,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private data class FloatingActivityEntry(
    val activity: PetActivity,
    val label: String,
    val effect: String,
)

private val FLOATING_ACTIVITIES = listOf(
    FloatingActivityEntry(PetActivity.WORK, "Work", "+50 Coins • -15 Energy"),
    FloatingActivityEntry(PetActivity.STUDY, "Study", "+30 Coins • -10 Energy"),
    FloatingActivityEntry(PetActivity.READ_BOOK, "Read Book", "+15 Mood • +10 Energy"),
    FloatingActivityEntry(PetActivity.PC_GAMING, "PC Gaming", "+20 Mood • -10 Energy"),
    FloatingActivityEntry(PetActivity.WATCH_MOVIE, "Watch Movie", "+25 Mood • -5 Hunger"),
    FloatingActivityEntry(PetActivity.REST_SLEEP, "Sleep", "+40 Energy"),
    FloatingActivityEntry(PetActivity.CHAT_CHEER, "Chat", "+10 Mood • +10 Coins"),
)

@Composable
private fun MiniInteractBody(
    onActivityClick: (PetActivity) -> Unit,
) {
    Text(
        text = "Activities",
        fontFamily = PixelBodyFont,
        fontSize = 15.sp,
        color = StardewColors.BrickRed,
    )
    FLOATING_ACTIVITIES.chunked(2).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            row.forEach { entry ->
                StardewButton(
                    onClick = { onActivityClick(entry.activity) },
                    style = StardewButtonStyle.PARCHMENT,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 5.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = entry.label,
                            fontFamily = PixelBodyFont,
                            fontSize = 14.sp,
                            color = StardewColors.InkCoffee,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = entry.effect,
                            fontFamily = PixelBodyFont,
                            fontSize = 11.sp,
                            color = StardewColors.InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun MiniShopBody(
    bodyKey: String,
    saveData: GameSaveData,
    thumbnails: Map<String, AtlasThumbnail>,
    shopFilter: ShopSubTab,
    onFilterSelected: (ShopSubTab) -> Unit,
    onBuyOutfit: (ShopOutfitItem) -> Unit,
    onBuyConsumable: (ShopConsumableItem) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        val shortLabels = mapOf(
            ShopSubTab.OUTFITS to "Outfits",
            ShopSubTab.FOOD to "Food",
            ShopSubTab.DRINKS to "Drinks",
            ShopSubTab.MEDICINE to "Med",
        )
        ShopSubTab.entries.forEach { tab ->
            val selected = tab == shopFilter
            StardewButton(
                onClick = { onFilterSelected(tab) },
                selected = selected,
                style = if (selected) StardewButtonStyle.ACTIVE_BRICK else StardewButtonStyle.PARCHMENT,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
            ) {
                Text(
                    text = shortLabels[tab] ?: tab.label,
                    fontFamily = PixelBodyFont,
                    fontSize = 12.sp,
                    color = if (selected) StardewColors.InkLight else StardewColors.InkCoffee,
                    maxLines = 1,
                )
            }
        }
    }

    when (shopFilter) {
        ShopSubTab.OUTFITS -> {
            val vnOutfitPack = "vn_outfits_$bodyKey"
            ShopCatalog.outfitsAndHats.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    row.forEach { item ->
                        val owned = saveData.unlockedIds.contains(item.unlockId)
                        val thumbKey = "$vnOutfitPack:${item.previewEntryKey()}"
                        StardewWardrobeTile(
                            label = item.name,
                            selected = owned,
                            thumbnail = thumbnails[thumbKey],
                            subtitle = if (owned) "Owned" else "🪙 ${item.price}",
                            badgeText = if (owned) "Owned" else null,
                            badgeColor = StardewColors.ForestGreen,
                            onClick = { onBuyOutfit(item) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        ShopSubTab.FOOD, ShopSubTab.DRINKS, ShopSubTab.MEDICINE -> {
            val list = when (shopFilter) {
                ShopSubTab.FOOD -> ShopCatalog.foodItems
                ShopSubTab.DRINKS -> ShopCatalog.drinkItems
                ShopSubTab.MEDICINE -> ShopCatalog.medicineItems
                else -> emptyList()
            }
            list.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    row.forEach { item ->
                        val qty = saveData.quantityOf(item.id)
                        val thumbKey = "${ModularCharacterConfig.VN_PROPS_ATLAS_PACK}:${item.thumbEntryKey}"
                        StardewWardrobeTile(
                            label = item.name,
                            selected = qty > 0,
                            thumbnail = thumbnails[thumbKey],
                            subtitle = "🪙 ${item.price}",
                            badgeText = if (qty > 0) "x$qty" else null,
                            badgeColor = StardewColors.WoodBorderOuter,
                            onClick = { onBuyConsumable(item) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MiniFoodBagBody(
    saveData: GameSaveData,
    thumbnails: Map<String, AtlasThumbnail>,
    onUseConsumable: (ShopConsumableItem) -> Unit,
    onOpenShop: () -> Unit,
) {
    val ownedItems = saveData.inventory.entries
        .filter { it.value > 0 }
        .mapNotNull { (id, qty) -> ShopCatalog.consumablesById[id]?.let { it to qty } }

    if (ownedItems.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Your Food & Med bag is empty!",
                fontFamily = PixelBodyFont,
                fontSize = 15.sp,
                color = StardewColors.InkMuted,
            )
            StardewButton(
                onClick = onOpenShop,
                style = StardewButtonStyle.ACTIVE_GOLD,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "Go to Shop",
                    fontFamily = PixelBodyFont,
                    fontSize = 15.sp,
                    color = StardewColors.InkCoffee,
                )
            }
        }
    } else {
        ownedItems.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                row.forEach { (item, qty) ->
                    val thumbKey = "${ModularCharacterConfig.VN_PROPS_ATLAS_PACK}:${item.thumbEntryKey}"
                    StardewWardrobeTile(
                        label = item.name,
                        selected = false,
                        thumbnail = thumbnails[thumbKey],
                        subtitle = if (item.animType.key == "heal") "Heal" else "Eat",
                        badgeText = "x$qty",
                        badgeColor = StardewColors.ForestGreen,
                        onClick = { onUseConsumable(item) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
