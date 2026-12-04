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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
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
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.MainSectionTab
import com.vpet.mobile.model.PetActivity
import com.vpet.mobile.model.PetStats
import com.vpet.mobile.model.ShopCatalog
import com.vpet.mobile.model.ShopConsumableItem
import com.vpet.mobile.model.ShopSubTab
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

            // Scenic Cafe Stage with 136.dp HD Catgirl Character
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.5.dp, CozyColors.IvorySurface.copy(alpha = 0.85f), RoundedCornerShape(20.dp)),
            ) {
                CozyPreviewBackdrop(
                    modifier = Modifier.fillMaxSize(),
                    cafeBackdrop = state.cafeBackdrop,
                )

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
                            .padding(top = 12.dp)
                            .size(144.dp),
                    )
                } else {
                    Text(
                        text = "Spritesheet unavailable",
                        fontSize = 13.sp,
                        color = CozyColors.TextPrimary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                // Top-Left Glass-Cream Status Pill: "Catgirl • Idle"
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CozyColors.IvorySurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, CozyColors.BorderWarm.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = "Catgirl • ${state.activeAnim.label}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CozyColors.TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }

                // Floating Reaction Badge
                if (state.reactionBadge != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CozyColors.IvorySurface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, CozyColors.Terracotta),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 10.dp, bottom = 10.dp),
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

                // Feedback Pill Banner
                if (state.feedbackBanner != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CozyColors.TextPrimary.copy(alpha = 0.90f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp, start = 12.dp, end = 12.dp),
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

        // ZONE B: Refined Warm-Cream Bottom Sheet (Interact / Animations / Shop)
        // Character customization (Wardrobe) is temporarily disabled.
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
                            MainSectionTab.INTERACT -> "ic_tab_play"
                            MainSectionTab.ANIMATIONS -> "ic_act_chat"
                            MainSectionTab.SHOP -> "ic_tab_shop"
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
                    MainSectionTab.INTERACT -> InteractSection(
                        state = state,
                        vm = vm,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )

                    MainSectionTab.ANIMATIONS -> AnimationsSection(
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
private fun AnimationsSection(
    state: CharacterUiState,
    vm: CharacterViewModel,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CozySectionHeader("Catgirl Animations (${AnimType.entries.size})")
        GridRows(items = AnimType.entries, columns = 3) { anim ->
            val selected = state.activeAnim == anim
            CozyPillChip(
                label = anim.label,
                selected = selected,
                onClick = { vm.previewAnimation(anim) },
                selectedContainerColor = CozyColors.Terracotta,
                selectedContentColor = CozyColors.TextOnAccent,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun ShopSection(
    state: CharacterUiState,
    vm: CharacterViewModel,
    modifier: Modifier = Modifier,
) {
    val activeShopTab = if (state.selectedShopTab.isCustomization) ShopSubTab.FOOD else state.selectedShopTab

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
            ShopSubTab.activeTabs.forEach { tab ->
                CozyPillChip(
                    label = tab.label,
                    leadingIconName = tab.iconName,
                    selected = activeShopTab == tab,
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
            when (activeShopTab) {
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

                else -> Unit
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
        CozyItemCard(
            label = item.name,
            selected = ownedQty > 0,
            iconName = item.iconName,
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
private fun PseudoAiChatCard(
    chatReply: String?,
    personalityId: String,
    onSendMessage: (String) -> Unit,
    onSelectPersonality: (String) -> Unit,
) {
    var inputText by remember { mutableStateOf("") }
    val personalities = listOf("cute" to "Cute", "tsundere" to "Tsundere", "chill" to "Chill")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CozyColors.IvorySurface,
        border = BorderStroke(1.dp, CozyColors.BorderSoft),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    PixelIcon(name = "ic_act_chat", modifier = Modifier.size(16.dp))
                    Text(
                        text = "Chat (Ngụy AI)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = CozyColors.TextPrimary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    personalities.forEach { (id, label) ->
                        val selected = personalityId == id
                        Surface(
                            onClick = { onSelectPersonality(id) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) CozyColors.Terracotta else CozyColors.CreamSoft,
                            border = BorderStroke(
                                1.dp,
                                if (selected) CozyColors.Terracotta else CozyColors.BorderSoft,
                            ),
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) CozyColors.TextOnAccent else CozyColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            if (!chatReply.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = CozyColors.CreamSoft,
                    border = BorderStroke(1.dp, CozyColors.BorderWarm.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = chatReply,
                        fontSize = 12.sp,
                        color = CozyColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = "Nhắn gì đó cho bé...",
                            fontSize = 12.sp,
                            color = CozyColors.TextSecondary,
                        )
                    },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 12.5.sp,
                        color = CozyColors.TextPrimary,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank()) {
                                onSendMessage(inputText)
                                inputText = ""
                            }
                        },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CozyColors.Terracotta,
                        unfocusedBorderColor = CozyColors.BorderSoft,
                        focusedContainerColor = CozyColors.CreamSoft,
                        unfocusedContainerColor = CozyColors.CreamSoft,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSendMessage(inputText)
                            inputText = ""
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = CozyColors.Terracotta,
                ) {
                    Text(
                        text = "Gửi",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = CozyColors.TextOnAccent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }
        }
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PseudoAiChatCard(
            chatReply = state.chatReply,
            personalityId = state.personalityId,
            onSendMessage = vm::sendChatMessage,
            onSelectPersonality = vm::setPersonality,
        )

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
                    CozyItemCard(
                        label = item.name,
                        selected = false,
                        iconName = item.iconName,
                        pillText = "Use",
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
        PetActivity.WORK_OFFICE -> Triple(
            "ic_act_work",
            "Office Work",
            listOf(
                ActivityBadgeSpec("+50", "ic_coin", CozyColors.GoldCoinBg, Color(0xFFB45309)),
                ActivityBadgeSpec("-15", "ic_stat_energy", CozyColors.StatEnergyBg, Color(0xFF0369A1)),
            ),
        )
        PetActivity.WORK_COOK -> Triple(
            "ic_cat_food",
            "Cooking",
            listOf(
                ActivityBadgeSpec("+30", "ic_coin", CozyColors.GoldCoinBg, Color(0xFFB45309)),
                ActivityBadgeSpec("+20", "ic_stat_hunger", CozyColors.StatHungerBg, Color(0xFFB45309)),
            ),
        )
        PetActivity.WORK_DISHES -> Triple(
            "ic_act_study",
            "Wash Dishes",
            listOf(
                ActivityBadgeSpec("+35", "ic_coin", CozyColors.GoldCoinBg, Color(0xFFB45309)),
                ActivityBadgeSpec("-10", "ic_stat_energy", CozyColors.StatEnergyBg, Color(0xFF0369A1)),
            ),
        )
        PetActivity.SWIM -> Triple(
            "ic_act_gaming",
            "Swim",
            listOf(
                ActivityBadgeSpec("+25", "ic_stat_mood", CozyColors.StatMoodBg, Color(0xFFBE185D)),
                ActivityBadgeSpec("+10", "ic_stat_health", CozyColors.StatHealthBg, CozyColors.SageGreenDark),
            ),
        )
        PetActivity.DANCE -> Triple(
            "ic_act_movie",
            "Dance",
            listOf(
                ActivityBadgeSpec("+25", "ic_stat_mood", CozyColors.StatMoodBg, Color(0xFFBE185D)),
                ActivityBadgeSpec("+10", "ic_coin", CozyColors.GoldCoinBg, Color(0xFFB45309)),
            ),
        )
        PetActivity.WAVE -> Triple(
            "ic_act_chat",
            "Say Hi",
            listOf(
                ActivityBadgeSpec("+15", "ic_stat_mood", CozyColors.StatMoodBg, Color(0xFFBE185D)),
                ActivityBadgeSpec("+10", "ic_coin", CozyColors.GoldCoinBg, Color(0xFFB45309)),
            ),
        )
        PetActivity.CHAT -> Triple(
            "ic_act_read",
            "Chat",
            listOf(
                ActivityBadgeSpec("+15", "ic_stat_mood", CozyColors.StatMoodBg, Color(0xFFBE185D)),
                ActivityBadgeSpec("+10", "ic_coin", CozyColors.GoldCoinBg, Color(0xFFB45309)),
            ),
        )
        PetActivity.REST -> Triple(
            "ic_act_sleep",
            "Relax",
            listOf(
                ActivityBadgeSpec("+40", "ic_stat_energy", CozyColors.StatEnergyBg, Color(0xFF0369A1)),
                ActivityBadgeSpec("+10", "ic_stat_health", CozyColors.StatHealthBg, CozyColors.SageGreenDark),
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
