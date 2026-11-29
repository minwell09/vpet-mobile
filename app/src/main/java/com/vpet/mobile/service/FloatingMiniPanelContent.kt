package com.vpet.mobile.service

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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vpet.mobile.model.AtlasThumbnail
import com.vpet.mobile.model.GameSaveData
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
    onEquipHat: (HatStyle) -> Unit,
    onBuyOutfit: (ShopOutfitItem) -> Unit,
    onBuyConsumable: (ShopConsumableItem) -> Unit,
    onUseConsumable: (ShopConsumableItem) -> Unit,
) {
    var shopFilter by remember { mutableStateOf(ShopSubTab.OUTFITS) }

    StardewPanel(
        modifier = Modifier.fillMaxSize(),
        backgroundColor = StardewColors.Parchment,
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

            // 3 Top Tabs: Interact | Shop | Food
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
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = tab.label,
                            fontFamily = PixelBodyFont,
                            fontSize = 14.sp,
                            color = if (selected) StardewColors.InkCoffee else StardewColors.InkLight,
                            maxLines = 1,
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
                    FloatingPanelTab.INTERACT -> {
                        MiniInteractBody(
                            config = config,
                            saveData = saveData,
                            onActivityClick = onActivityClick,
                            onEquipTop = onEquipTop,
                            onEquipHat = onEquipHat,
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
private fun MiniInteractBody(
    config: ModularCharacterConfig,
    saveData: GameSaveData,
    onActivityClick: (PetActivity) -> Unit,
    onEquipTop: (TopStyle) -> Unit,
    onEquipHat: (HatStyle) -> Unit,
) {
    Text(
        text = "Activities",
        fontFamily = PixelBodyFont,
        fontSize = 15.sp,
        color = StardewColors.BrickRed,
    )
    PetActivity.entries.chunked(2).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            row.forEach { act ->
                StardewButton(
                    onClick = { onActivityClick(act) },
                    style = StardewButtonStyle.PARCHMENT,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = act.title.replace(" (Laptop)", ""),
                            fontFamily = PixelBodyFont,
                            fontSize = 14.sp,
                            color = StardewColors.InkCoffee,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = act.subtitle,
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

    Spacer(Modifier.height(2.dp))
    Text(
        text = "Owned Outfits",
        fontFamily = PixelBodyFont,
        fontSize = 15.sp,
        color = StardewColors.BrickRed,
    )
    val ownedTops = TopStyle.entries.filter { saveData.isTopUnlocked(it) }
    ownedTops.chunked(2).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            row.forEach { top ->
                val active = config.topStyle == top
                StardewButton(
                    onClick = { onEquipTop(top) },
                    selected = active,
                    style = if (active) StardewButtonStyle.FOREST_GREEN else StardewButtonStyle.PARCHMENT,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = top.label,
                        fontFamily = PixelBodyFont,
                        fontSize = 13.sp,
                        color = if (active) StardewColors.InkLight else StardewColors.InkCoffee,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }

    Spacer(Modifier.height(2.dp))
    Text(
        text = "Owned Hats",
        fontFamily = PixelBodyFont,
        fontSize = 15.sp,
        color = StardewColors.BrickRed,
    )
    val ownedHats = HatStyle.entries.filter { saveData.isHatUnlocked(it) }
    ownedHats.chunked(2).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            row.forEach { hat ->
                val active = config.hatStyle == hat
                StardewButton(
                    onClick = { onEquipHat(hat) },
                    selected = active,
                    style = if (active) StardewButtonStyle.FOREST_GREEN else StardewButtonStyle.PARCHMENT,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = hat.label,
                        fontFamily = PixelBodyFont,
                        fontSize = 13.sp,
                        color = if (active) StardewColors.InkLight else StardewColors.InkCoffee,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
