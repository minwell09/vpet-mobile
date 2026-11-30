package com.vpet.mobile.service

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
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
import com.vpet.mobile.model.PetNote
import com.vpet.mobile.model.ShopBlanketItem
import com.vpet.mobile.model.ShopCatalog
import com.vpet.mobile.model.ShopConsumableItem
import com.vpet.mobile.model.ShopOutfitItem
import com.vpet.mobile.model.ShopSubTab
import com.vpet.mobile.model.TopStyle
import com.vpet.mobile.ui.components.CozyFloatingCard
import com.vpet.mobile.ui.components.CozyItemCard
import com.vpet.mobile.ui.components.CozyPillChip
import com.vpet.mobile.ui.components.PixelIcon
import com.vpet.mobile.ui.theme.CozyColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class FloatingPanelTab(val label: String, val iconName: String) {
    STATS("Stats", "ic_tab_stats"),
    PLAY("Play", "ic_tab_play"),
    SHOP("Shop", "ic_tab_shop"),
    BAG("Bag", "ic_tab_bag"),
    NOTES("Notes", "ic_tab_notes"),
}

private enum class ReminderPreset(val label: String, val delayMinutes: Int?) {
    NONE("No Timer", null),
    MIN_15("15m", 15),
    MIN_30("30m", 30),
    HOUR_1("1h", 60),
}

/**
 * Sleek Floating Action Pill Bar (Single Tap on Pet):
 * RoundedCornerShape(20.dp), soft cream #FFFDF7, subtle warm border #785A46, soft shadow,
 * 5 clean custom PixelIcon + label tabs (`Stats` | `Play` | `Shop` | `Bag` | `Notes`).
 */
@Composable
fun FloatingActionPillBar(
    onTabSelected: (FloatingPanelTab) -> Unit,
) {
    val pillShape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .shadow(elevation = 6.dp, shape = pillShape, ambientColor = Color(0x443E2723))
                .clip(pillShape)
                .background(CozyColors.IvorySurface)
                .border(1.5.dp, CozyColors.BorderWarm, pillShape)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FloatingPanelTab.entries.forEach { tab ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .wrapContentHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onTabSelected(tab) }
                        .padding(vertical = 2.dp),
                ) {
                    PixelIcon(
                        name = tab.iconName,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CozyColors.TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * Compact Cozy Floating Card (`width = 276.dp`, `maxHeight = 320.dp`):
 * Double-bevel ivory surface, Coins badge, centered title, circular 28.dp close button,
 * 5 clean tabs (`Stats` | `Play` | `Shop` | `Bag` | `Notes`), 100% custom PixelIcons.
 */
@Composable
fun FloatingMiniPanelContent(
    activeTab: FloatingPanelTab,
    config: ModularCharacterConfig,
    saveData: GameSaveData,
    notes: List<PetNote>,
    thumbnails: Map<String, AtlasThumbnail>,
    feedbackMessage: String?,
    onSelectTab: (FloatingPanelTab) -> Unit,
    onClose: () -> Unit,
    onActivityClick: (PetActivity) -> Unit,
    onEquipTop: (TopStyle) -> Unit,
    onEquipHair: (HairStyle) -> Unit,
    onEquipHat: (HatStyle) -> Unit,
    onEquipGlass: (GlassStyle) -> Unit,
    onEquipBlanket: (ShopBlanketItem) -> Unit,
    onBuyOutfit: (ShopOutfitItem) -> Unit,
    onBuyBlanket: (ShopBlanketItem) -> Unit,
    onBuyConsumable: (ShopConsumableItem) -> Unit,
    onUseConsumable: (ShopConsumableItem) -> Unit,
    onAddNote: (content: String, remindDelayMinutes: Int?, isUrgent: Boolean) -> Unit,
    onCompleteNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onInputFocusChanged: (Boolean) -> Unit,
) {
    var shopFilter by remember { mutableStateOf(ShopSubTab.OUTFITS) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp),
    ) {
        CozyFloatingCard(
            modifier = Modifier.fillMaxSize(),
            cornerRadius = 18.dp,
            surfaceAlpha = 0.96f,
            contentPadding = PaddingValues(10.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                // Header: Coins pill left | Subtle Title center | Circular 28.dp Close right
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Left: Coins pill badge
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CozyColors.GoldCoinBg,
                        border = BorderStroke(1.dp, CozyColors.StatHunger.copy(alpha = 0.45f)),
                        modifier = Modifier.align(Alignment.CenterStart),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            PixelIcon(name = "ic_coin", modifier = Modifier.size(13.dp))
                            Text(
                                text = "${saveData.coins}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CozyColors.TextPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    // Center: Subtle Title with PixelIcon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.align(Alignment.Center),
                    ) {
                        PixelIcon(name = activeTab.iconName, modifier = Modifier.size(15.dp))
                        Text(
                            text = activeTab.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = CozyColors.TextPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    // Right: Circular 28.dp Close Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(CozyColors.TerracottaSoft)
                            .border(1.dp, CozyColors.Terracotta.copy(alpha = 0.5f), CircleShape)
                            .clickable(onClick = onClose),
                    ) {
                        PixelIcon(
                            name = "ic_close_x",
                            modifier = Modifier.size(13.dp),
                            fallbackTint = CozyColors.Terracotta,
                        )
                    }
                }

                // 5 Compact PixelIcon+Label Tabs: Stats | Play | Shop | Bag | Notes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CozyColors.CreamSoft)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    FloatingPanelTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) CozyColors.Terracotta else Color.Transparent)
                                .clickable {
                                    if (tab != FloatingPanelTab.NOTES) {
                                        onInputFocusChanged(false)
                                    }
                                    onSelectTab(tab)
                                }
                                .padding(vertical = 4.dp),
                        ) {
                            PixelIcon(
                                name = tab.iconName,
                                modifier = Modifier.size(15.dp),
                                fallbackTint = if (selected) CozyColors.TextOnAccent else CozyColors.TextSecondary,
                            )
                            Text(
                                text = tab.label,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) CozyColors.TextOnAccent else CozyColors.TextSecondary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                // Optional feedback pill banner
                if (!feedbackMessage.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CozyColors.TextPrimary)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = feedbackMessage,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFDE68A),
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
                    verticalArrangement = Arrangement.spacedBy(6.dp),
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
                                onEquipBlanket = onEquipBlanket,
                            )
                        }

                        FloatingPanelTab.PLAY -> {
                            MiniPlayBody(onActivityClick = onActivityClick)
                        }

                        FloatingPanelTab.SHOP -> {
                            MiniShopBody(
                                bodyKey = config.bodyType.key,
                                saveData = saveData,
                                thumbnails = thumbnails,
                                shopFilter = shopFilter,
                                onFilterSelected = { shopFilter = it },
                                onBuyOutfit = onBuyOutfit,
                                onBuyBlanket = onBuyBlanket,
                                onBuyConsumable = onBuyConsumable,
                            )
                        }

                        FloatingPanelTab.BAG -> {
                            MiniBagBody(
                                saveData = saveData,
                                thumbnails = thumbnails,
                                onUseConsumable = onUseConsumable,
                                onOpenShop = {
                                    shopFilter = ShopSubTab.FOOD
                                    onSelectTab(FloatingPanelTab.SHOP)
                                },
                            )
                        }

                        FloatingPanelTab.NOTES -> {
                            MiniNotesBody(
                                notes = notes,
                                onAddNote = onAddNote,
                                onCompleteNote = onCompleteNote,
                                onDeleteNote = onDeleteNote,
                                onInputFocusChanged = onInputFocusChanged,
                            )
                        }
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
    onEquipBlanket: (ShopBlanketItem) -> Unit,
) {
    val stats = saveData.stats
    val isPoorCondition = stats.mood < 50 || stats.hunger < 40 || stats.health < 40

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "Pet Status",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = CozyColors.TextPrimary,
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (isPoorCondition) CozyColors.UrgentRedBg else CozyColors.StatHealthBg)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = if (isPoorCondition) "Needs Care!" else "Feeling Good",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isPoorCondition) CozyColors.UrgentRed else CozyColors.SageGreenDark,
                maxLines = 1,
            )
        }
    }

    // 4 Distinct Rounded Progress Bars with Custom PixelIcons & 100/100 values
    CozyStatProgressRow(
        iconName = "ic_stat_hunger",
        label = "Hunger",
        value = stats.hunger,
        fillColor = CozyColors.StatHunger,
        trackColor = CozyColors.StatHungerBg,
    )
    CozyStatProgressRow(
        iconName = "ic_stat_energy",
        label = "Energy",
        value = stats.energy,
        fillColor = CozyColors.StatEnergy,
        trackColor = CozyColors.StatEnergyBg,
    )
    CozyStatProgressRow(
        iconName = "ic_stat_mood",
        label = "Mood",
        value = stats.mood,
        fillColor = CozyColors.StatMood,
        trackColor = CozyColors.StatMoodBg,
    )
    CozyStatProgressRow(
        iconName = "ic_stat_health",
        label = "Health",
        value = stats.health,
        fillColor = CozyColors.StatHealth,
        trackColor = CozyColors.StatHealthBg,
    )

    Spacer(Modifier.height(2.dp))
    Text(
        text = "Owned Wardrobe",
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = CozyColors.TextPrimary,
    )

    val ownedTops = TopStyle.entries.filter { saveData.isTopUnlocked(it) }
    WardrobeCarouselRow(
        categoryLabel = "Outfits",
        items = ownedTops,
        selectedItem = config.topStyle,
        itemLabel = { it.label },
        onSelect = onEquipTop,
    )

    WardrobeCarouselRow(
        categoryLabel = "Hair",
        items = HairStyle.entries,
        selectedItem = config.hairStyle,
        itemLabel = { it.label },
        onSelect = onEquipHair,
    )

    val ownedHats = HatStyle.entries.filter { saveData.isHatUnlocked(it) }
    WardrobeCarouselRow(
        categoryLabel = "Hats",
        items = ownedHats,
        selectedItem = config.hatStyle,
        itemLabel = { it.label },
        onSelect = onEquipHat,
    )

    WardrobeCarouselRow(
        categoryLabel = "Glasses",
        items = GlassStyle.entries,
        selectedItem = config.glassStyle,
        itemLabel = { it.label },
        onSelect = onEquipGlass,
    )

    val ownedBlankets = ShopCatalog.blankets.filter { saveData.isBlanketOwned(it.id) }
    val equippedBlanket = ownedBlankets.firstOrNull { it.id == saveData.equippedBlanketId }
        ?: ownedBlankets.first()
    WardrobeCarouselRow(
        categoryLabel = "Blankets",
        items = ownedBlankets,
        selectedItem = equippedBlanket,
        itemLabel = { it.name },
        onSelect = onEquipBlanket,
    )
}

@Composable
private fun CozyStatProgressRow(
    iconName: String,
    label: String,
    value: Int,
    fillColor: Color,
    trackColor: Color,
) {
    val clamped = value.coerceIn(0, 100)
    val isLow = clamped < 35
    val activeFill = if (clamped < 20) CozyColors.UrgentRed else fillColor

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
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
                PixelIcon(name = iconName, modifier = Modifier.size(13.dp), fallbackTint = activeFill)
                Text(
                    text = if (isLow) "$label !" else label,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isLow) CozyColors.UrgentRed else CozyColors.TextPrimary,
                    maxLines = 1,
                )
            }
            Text(
                text = "$clamped/100",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isLow) CozyColors.UrgentRed else CozyColors.TextSecondary,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(trackColor),
        ) {
            if (clamped > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped / 100f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(activeFill),
                )
            }
        }
    }
}

@Composable
private fun <T> WardrobeCarouselRow(
    categoryLabel: String,
    items: List<T>,
    selectedItem: T,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = categoryLabel,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = CozyColors.TextSecondary,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            items.forEach { item ->
                val active = item == selectedItem
                CozyPillChip(
                    label = itemLabel(item),
                    selected = active,
                    onClick = { onSelect(item) },
                    selectedContainerColor = CozyColors.SageGreen,
                    selectedContentColor = CozyColors.TextOnAccent,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

private data class FloatingActivityBadge(
    val text: String,
    val iconName: String,
    val bg: Color,
    val fg: Color,
)

private data class FloatingActivityCardData(
    val activity: PetActivity,
    val iconName: String,
    val title: String,
    val badges: List<FloatingActivityBadge>,
)

private val FLOATING_ACTIVITY_CARDS = listOf(
    FloatingActivityCardData(
        activity = PetActivity.WORK,
        iconName = "ic_act_work",
        title = "Work",
        badges = listOf(
            FloatingActivityBadge("+50", "ic_coin", CozyColors.GoldCoinBg, Color(0xFFB45309)),
            FloatingActivityBadge("-15", "ic_stat_energy", CozyColors.StatEnergyBg, Color(0xFF0369A1)),
        ),
    ),
    FloatingActivityCardData(
        activity = PetActivity.STUDY,
        iconName = "ic_act_study",
        title = "Study",
        badges = listOf(
            FloatingActivityBadge("+30", "ic_coin", CozyColors.GoldCoinBg, Color(0xFFB45309)),
            FloatingActivityBadge("-10", "ic_stat_energy", CozyColors.StatEnergyBg, Color(0xFF0369A1)),
        ),
    ),
    FloatingActivityCardData(
        activity = PetActivity.READ_BOOK,
        iconName = "ic_act_read",
        title = "Read Book",
        badges = listOf(
            FloatingActivityBadge("+15", "ic_stat_mood", CozyColors.StatMoodBg, Color(0xFFBE185D)),
            FloatingActivityBadge("+10", "ic_stat_energy", CozyColors.StatEnergyBg, Color(0xFF0369A1)),
        ),
    ),
    FloatingActivityCardData(
        activity = PetActivity.PC_GAMING,
        iconName = "ic_act_gaming",
        title = "PC Gaming",
        badges = listOf(
            FloatingActivityBadge("+20", "ic_stat_mood", CozyColors.StatMoodBg, Color(0xFFBE185D)),
            FloatingActivityBadge("-10", "ic_stat_energy", CozyColors.StatEnergyBg, Color(0xFF0369A1)),
        ),
    ),
    FloatingActivityCardData(
        activity = PetActivity.WATCH_MOVIE,
        iconName = "ic_act_movie",
        title = "Watch Movie",
        badges = listOf(
            FloatingActivityBadge("+25", "ic_stat_mood", CozyColors.StatMoodBg, Color(0xFFBE185D)),
            FloatingActivityBadge("-5", "ic_stat_hunger", CozyColors.StatHungerBg, Color(0xFFB45309)),
        ),
    ),
    FloatingActivityCardData(
        activity = PetActivity.REST_SLEEP,
        iconName = "ic_act_sleep",
        title = "Sleep",
        badges = listOf(
            FloatingActivityBadge("+40", "ic_stat_energy", CozyColors.StatEnergyBg, Color(0xFF0369A1)),
        ),
    ),
    FloatingActivityCardData(
        activity = PetActivity.CHAT_CHEER,
        iconName = "ic_act_chat",
        title = "Chat",
        badges = listOf(
            FloatingActivityBadge("+10", "ic_stat_mood", CozyColors.StatMoodBg, Color(0xFFBE185D)),
            FloatingActivityBadge("+10", "ic_coin", CozyColors.GoldCoinBg, Color(0xFFB45309)),
        ),
    ),
)

@Composable
private fun MiniPlayBody(
    onActivityClick: (PetActivity) -> Unit,
) {
    FLOATING_ACTIVITY_CARDS.chunked(2).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            row.forEach { card ->
                Surface(
                    onClick = { onActivityClick(card.activity) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = CozyColors.CreamSheet,
                    border = BorderStroke(1.dp, CozyColors.BorderSoft),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            PixelIcon(name = card.iconName, modifier = Modifier.size(16.dp))
                            Text(
                                text = card.title,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = CozyColors.TextPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            card.badges.forEach { badge ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(badge.bg)
                                        .padding(horizontal = 5.dp, vertical = 1.5.dp),
                                ) {
                                    Text(
                                        text = badge.text,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badge.fg,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    PixelIcon(
                                        name = badge.iconName,
                                        modifier = Modifier.size(9.dp),
                                        fallbackTint = badge.fg,
                                    )
                                }
                            }
                        }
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
    onBuyBlanket: (ShopBlanketItem) -> Unit,
    onBuyConsumable: (ShopConsumableItem) -> Unit,
) {
    val shortLabels = mapOf(
        ShopSubTab.OUTFITS to "Outfits",
        ShopSubTab.BLANKETS to "Blankets",
        ShopSubTab.FOOD to "Food",
        ShopSubTab.DRINKS to "Drinks",
        ShopSubTab.MEDICINE to "Med",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ShopSubTab.entries.forEach { tab ->
            CozyPillChip(
                label = shortLabels[tab] ?: tab.label,
                leadingIconName = tab.iconName,
                selected = tab == shopFilter,
                onClick = { onFilterSelected(tab) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }

    when (shopFilter) {
        ShopSubTab.OUTFITS -> {
            val vnOutfitPack = "${ModularCharacterConfig.VN_OUTFITS_ATLAS_PREFIX}$bodyKey"
            ShopCatalog.outfitsAndHats.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEach { item ->
                        val owned = saveData.unlockedIds.contains(item.unlockId)
                        val thumbKey = "$vnOutfitPack:${item.previewEntryKey()}"
                        CozyItemCard(
                            label = item.name,
                            selected = owned,
                            thumbnail = thumbnails[thumbKey],
                            pillText = if (owned) "Owned" else "${item.price}",
                            pillIconName = if (owned) null else "ic_coin",
                            pillContainerColor = if (owned) CozyColors.StatHealthBg else CozyColors.GoldCoinBg,
                            pillTextColor = if (owned) CozyColors.SageGreenDark else CozyColors.TextPrimary,
                            onClick = { onBuyOutfit(item) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        ShopSubTab.BLANKETS -> {
            ShopCatalog.blankets.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEach { item ->
                        val owned = saveData.isBlanketOwned(item.id)
                        val equipped = saveData.equippedBlanketId == item.id
                        val thumbKey = "${ModularCharacterConfig.VN_BLANKETS_ATLAS_PACK}:${item.thumbEntryKey}"
                        CozyItemCard(
                            label = item.name,
                            selected = equipped,
                            thumbnail = thumbnails[thumbKey],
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
                            onClick = { onBuyBlanket(item) },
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEach { item ->
                        val qty = saveData.quantityOf(item.id)
                        val thumbKey = "${ModularCharacterConfig.VN_PROPS_ATLAS_PACK}:${item.thumbEntryKey}"
                        CozyItemCard(
                            label = item.name,
                            selected = qty > 0,
                            thumbnail = thumbnails[thumbKey],
                            pillText = "${item.price}",
                            pillIconName = "ic_coin",
                            pillContainerColor = CozyColors.GoldCoinBg,
                            pillTextColor = CozyColors.TextPrimary,
                            badgeText = if (qty > 0) "x$qty" else null,
                            badgeColor = CozyColors.BorderDeep,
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
private fun MiniBagBody(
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
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Your Bag is empty!",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = CozyColors.TextSecondary,
            )
            CozyPillChip(
                label = "Go to Shop",
                leadingIconName = "ic_tab_shop",
                selected = true,
                onClick = onOpenShop,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    } else {
        ownedItems.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                row.forEach { (item, qty) ->
                    val thumbKey = "${ModularCharacterConfig.VN_PROPS_ATLAS_PACK}:${item.thumbEntryKey}"
                    CozyItemCard(
                        label = item.name,
                        selected = false,
                        thumbnail = thumbnails[thumbKey],
                        pillText = if (item.animType.key == "heal") "Heal" else "Eat",
                        pillContainerColor = CozyColors.StatHealthBg,
                        pillTextColor = CozyColors.SageGreenDark,
                        badgeText = "x$qty",
                        badgeColor = CozyColors.SageGreen,
                        onClick = { onUseConsumable(item) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniNotesBody(
    notes: List<PetNote>,
    onAddNote: (content: String, remindDelayMinutes: Int?, isUrgent: Boolean) -> Unit,
    onCompleteNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onInputFocusChanged: (Boolean) -> Unit,
) {
    var draftText by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf(ReminderPreset.NONE) }
    var isUrgent by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    DisposableEffect(Unit) {
        onDispose {
            onInputFocusChanged(false)
        }
    }

    fun submitNote() {
        val cleaned = draftText.trim().take(PetNote.MAX_CONTENT_LENGTH)
        if (cleaned.isNotEmpty()) {
            onAddNote(cleaned, selectedPreset.delayMinutes, isUrgent)
            draftText = ""
            selectedPreset = ReminderPreset.NONE
            isUrgent = false
        }
        focusManager.clearFocus()
        onInputFocusChanged(false)
    }

    // Quick Note Input Bar
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CozyColors.CreamSheet,
        border = BorderStroke(1.dp, CozyColors.BorderWarm.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 24.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (draftText.isEmpty()) {
                    Text(
                        text = "Write a note or reminder...",
                        fontSize = 11.5.sp,
                        color = CozyColors.TextMuted,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = draftText,
                    onValueChange = { next ->
                        if (next.length <= PetNote.MAX_CONTENT_LENGTH) {
                            draftText = next
                        }
                    },
                    textStyle = TextStyle(
                        fontSize = 12.sp,
                        color = CozyColors.TextPrimary,
                        fontWeight = FontWeight.Medium,
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(CozyColors.Terracotta),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitNote() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            onInputFocusChanged(focusState.isFocused)
                        },
                )
            }

            // Save button
            Surface(
                onClick = { submitNote() },
                shape = RoundedCornerShape(50),
                color = if (draftText.isNotBlank()) CozyColors.SageGreen else CozyColors.BorderSoft,
            ) {
                Text(
                    text = "Save",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (draftText.isNotBlank()) CozyColors.TextOnAccent else CozyColors.TextMuted,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
        }
    }

    // Quick reminder chips: No Timer | 15m | 30m | 1h | Urgent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReminderPreset.entries.forEach { preset ->
            CozyPillChip(
                label = preset.label,
                selected = selectedPreset == preset,
                onClick = { selectedPreset = preset },
                selectedContainerColor = CozyColors.BorderDeep,
                selectedContentColor = CozyColors.TextOnAccent,
                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp),
            )
        }
        CozyPillChip(
            label = "Urgent",
            leadingIconName = "ic_bell_reminder",
            selected = isUrgent,
            onClick = { isUrgent = !isUrgent },
            selectedContainerColor = CozyColors.UrgentRed,
            selectedContentColor = CozyColors.TextOnAccent,
            unselectedContainerColor = CozyColors.UrgentRedBg,
            unselectedContentColor = CozyColors.UrgentRed,
            borderColor = CozyColors.UrgentRed.copy(alpha = 0.5f),
            contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp),
        )
    }

    // Active Notes List
    val activeNotes = notes.filterNot { it.isCompleted }
    val completedNotes = notes.filter { it.isCompleted }.take(3)

    if (activeNotes.isEmpty() && completedNotes.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "No notes yet. Reminders cost 10 Coins (Freeze: 15 Coins).",
                fontSize = 11.sp,
                color = CozyColors.TextMuted,
            )
        }
    } else {
        activeNotes.forEach { note ->
            NoteCardItem(
                note = note,
                timeFormatter = timeFormatter,
                onComplete = { onCompleteNote(note.id) },
                onDelete = { onDeleteNote(note.id) },
            )
        }
        if (completedNotes.isNotEmpty()) {
            Text(
                text = "Completed",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = CozyColors.TextMuted,
            )
            completedNotes.forEach { note ->
                NoteCardItem(
                    note = note,
                    timeFormatter = timeFormatter,
                    onComplete = {},
                    onDelete = { onDeleteNote(note.id) },
                )
            }
        }
    }
}

@Composable
private fun NoteCardItem(
    note: PetNote,
    timeFormatter: SimpleDateFormat,
    onComplete: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = when {
            note.isCompleted -> CozyColors.CreamSoft.copy(alpha = 0.7f)
            note.isUrgent -> CozyColors.UrgentRedBg.copy(alpha = 0.45f)
            else -> CozyColors.CreamSheet
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (!note.isCompleted && note.isUrgent) CozyColors.UrgentRed.copy(alpha = 0.55f) else CozyColors.BorderSoft,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            // Checkbox circle with ic_check_done
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (note.isCompleted) CozyColors.SageGreen else CozyColors.IvorySurface)
                    .border(
                        1.5.dp,
                        if (note.isCompleted) CozyColors.SageGreen else CozyColors.BorderWarm,
                        CircleShape,
                    )
                    .clickable(enabled = !note.isCompleted, onClick = onComplete),
            ) {
                if (note.isCompleted) {
                    PixelIcon(
                        name = "ic_check_done",
                        modifier = Modifier.size(12.dp),
                        fallbackTint = CozyColors.TextOnAccent,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = note.content,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (note.isCompleted) CozyColors.TextMuted else CozyColors.TextPrimary,
                    textDecoration = if (note.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!note.isCompleted && (note.remindAtMillis != null || note.isUrgent)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (note.remindAtMillis != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(CozyColors.StatEnergyBg)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                PixelIcon(
                                    name = "ic_bell_reminder",
                                    modifier = Modifier.size(9.dp),
                                    fallbackTint = Color(0xFF0369A1),
                                )
                                Text(
                                    text = timeFormatter.format(Date(note.remindAtMillis)),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0369A1),
                                    maxLines = 1,
                                )
                            }
                        }
                        if (note.isUrgent) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(CozyColors.UrgentRedBg)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = "Urgent",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CozyColors.UrgentRed,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Delete button with ic_close_x
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDelete),
            ) {
                PixelIcon(
                    name = "ic_close_x",
                    modifier = Modifier.size(11.dp),
                    fallbackTint = CozyColors.TextMuted,
                )
            }
        }
    }
}

/**
 * Proactive Pixel Speech Bubble displayed directly above the floating pet when a reminder fires.
 * Deducts 10 Coins on trigger (`Reminder (-10 Coins)`), offers `Done` (no reward/refund) and
 * `Freeze 10m (-15 Coins)` (disabled when coins < 15).
 */
@Composable
fun PetReminderSpeechBubble(
    note: PetNote,
    currentCoins: Int,
    onDone: () -> Unit,
    onFreeze: () -> Unit,
) {
    val canAffordFreeze = currentCoins >= PetNote.FREEZE_FEE_COINS
    val bubbleShape = RoundedCornerShape(14.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 6.dp, shape = bubbleShape, ambientColor = Color(0x443E2723))
                .clip(bubbleShape)
                .background(CozyColors.IvorySurface)
                .border(1.5.dp, CozyColors.BorderDeep, bubbleShape)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PixelIcon(
                        name = "ic_bell_reminder",
                        modifier = Modifier.size(13.dp),
                        fallbackTint = CozyColors.Terracotta,
                    )
                    Text(
                        text = "Reminder (-${PetNote.REMINDER_FEE_COINS} Coins)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CozyColors.Terracotta,
                        maxLines = 1,
                    )
                }
                Text(
                    text = note.content,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CozyColors.TextPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Done button (ic_check_done, no Coin add/refund)
                    Surface(
                        onClick = onDone,
                        modifier = Modifier.weight(0.9f),
                        shape = RoundedCornerShape(50),
                        color = CozyColors.SageGreen,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                        ) {
                            PixelIcon(
                                name = "ic_check_done",
                                modifier = Modifier.size(11.dp),
                                fallbackTint = CozyColors.TextOnAccent,
                            )
                            Spacer(Modifier.size(4.dp))
                            Text(
                                text = "Done",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = CozyColors.TextOnAccent,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    // Freeze 10m (-15 Coins) button
                    Surface(
                        onClick = onFreeze,
                        enabled = canAffordFreeze,
                        modifier = Modifier.weight(1.35f),
                        shape = RoundedCornerShape(50),
                        color = if (canAffordFreeze) CozyColors.GoldCoinBg else CozyColors.CreamSoft,
                        border = BorderStroke(
                            1.dp,
                            if (canAffordFreeze) CozyColors.BorderWarm.copy(alpha = 0.55f) else CozyColors.BorderSoft,
                        ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                        ) {
                            if (canAffordFreeze) {
                                PixelIcon(
                                    name = "ic_coin",
                                    modifier = Modifier.size(11.dp),
                                )
                                Spacer(Modifier.size(3.dp))
                                Text(
                                    text = "Freeze 10m (-${PetNote.FREEZE_FEE_COINS})",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CozyColors.TextPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            } else {
                                Text(
                                    text = "Not enough Coins",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CozyColors.TextMuted,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom pointer triangle pointing down toward the pet
        Canvas(modifier = Modifier.size(width = 18.dp, height = 9.dp)) {
            val triangle = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
                close()
            }
            drawPath(path = triangle, color = CozyColors.IvorySurface)
            val outline = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width / 2f, size.height)
                lineTo(size.width, 0f)
            }
            drawPath(
                path = outline,
                color = CozyColors.BorderDeep,
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
    }
}
