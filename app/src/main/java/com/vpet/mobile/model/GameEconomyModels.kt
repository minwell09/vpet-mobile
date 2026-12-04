package com.vpet.mobile.model

import org.json.JSONArray
import org.json.JSONObject

enum class MainSectionTab(val label: String) {
    INTERACT("Interact"),
    ANIMATIONS("Animations"),
    SHOP("Shop"),
}

enum class WardrobeSubTab(val label: String, val iconName: String) {
    BODY("Body & Skin", "ic_cat_body"),
    FACE("Face & Eyes", "ic_cat_face"),
    HAIR("Hair", "ic_cat_hair"),
    TOPS("Tops", "ic_cat_outfit"),
    BOTTOMS("Bottoms", "ic_cat_wardrobe"),
    SHOES("Shoes", "ic_cat_wardrobe"),
    HATS("Hats", "ic_cat_hat"),
    GLASSES("Glasses", "ic_cat_face"),
}

enum class ShopSubTab(
    val label: String,
    val iconName: String,
    val isCustomization: Boolean = false,
) {
    OUTFITS("Outfits & Hats", "ic_cat_outfit", isCustomization = true),
    BLANKETS("Blankets", "ic_cat_blanket", isCustomization = true),
    FOOD("Food", "ic_cat_food"),
    DRINKS("Drinks", "ic_cat_drink"),
    MEDICINE("Medicine", "ic_cat_med"),
    ;

    companion object {
        val activeTabs: List<ShopSubTab> = entries.filterNot { it.isCustomization }
    }
}

enum class BlanketType(val label: String) {
    THIN("Thin Blanket"),
    PUFFY("Puffy Duvet"),
}

data class ShopBlanketItem(
    val id: String,
    val name: String,
    val type: BlanketType,
    val price: Int,
    val swatchColor: Long,
) {
    val thumbEntryKey: String
        get() = "icon_$id"
}

enum class ConsumableCategory(val label: String) {
    FOOD("Food"),
    DRINK("Drinks"),
    MEDICINE("Medicine"),
}

data class PetStats(
    val energy: Int = 85,
    val hunger: Int = 80,
    val mood: Int = 85,
    val health: Int = 100,
) {
    fun clamped(): PetStats = PetStats(
        energy = energy.coerceIn(0, 100),
        hunger = hunger.coerceIn(0, 100),
        mood = mood.coerceIn(0, 100),
        health = health.coerceIn(0, 100),
    )
}

data class GameSaveData(
    val coins: Int = DEFAULT_STARTING_COINS,
    val stats: PetStats = PetStats(),
    val unlockedIds: Set<String> = emptySet(),
    val inventory: Map<String, Int> = emptyMap(),
    val equippedBlanketId: String = DEFAULT_BLANKET_ID,
    val ownedBlanketIds: Set<String> = setOf(DEFAULT_BLANKET_ID),
) {
    fun isTopUnlocked(style: TopStyle): Boolean =
        !style.isVnOutfit || unlockedIds.contains(outfitUnlockId(style.key))

    fun isBottomUnlocked(style: BottomStyle): Boolean =
        !style.isVnOutfit || unlockedIds.contains(outfitUnlockId(style.key))

    fun isHatUnlocked(style: HatStyle): Boolean =
        !style.isVnOutfit || unlockedIds.contains(hatUnlockId(style.key))

    fun isBlanketOwned(blanketId: String): Boolean =
        blanketId == DEFAULT_BLANKET_ID || ownedBlanketIds.contains(blanketId)

    fun quantityOf(consumableId: String): Int = inventory[consumableId] ?: 0

    fun toJsonString(): String = JSONObject().apply {
        put("coins", coins)
        put("energy", stats.energy)
        put("hunger", stats.hunger)
        put("mood", stats.mood)
        put("health", stats.health)
        put("unlockedIds", JSONArray(unlockedIds.sorted()))
        val invObj = JSONObject()
        inventory.forEach { (k, v) ->
            if (v > 0) invObj.put(k, v)
        }
        put("inventory", invObj)
        put("equippedBlanketId", equippedBlanketId)
        put("ownedBlanketIds", JSONArray((ownedBlanketIds + DEFAULT_BLANKET_ID).sorted()))
    }.toString()

    companion object {
        const val DEFAULT_STARTING_COINS = 500
        const val DEFAULT_BLANKET_ID = "blanket_thin_cotton"

        fun outfitUnlockId(key: String): String = "outfit:$key"
        fun hatUnlockId(key: String): String = "hat:$key"

        fun fromJsonString(raw: String?): GameSaveData {
            if (raw.isNullOrBlank()) return GameSaveData()
            return try {
                val obj = JSONObject(raw)
                val unlocked = mutableSetOf<String>()
                val unlockedArr = obj.optJSONArray("unlockedIds")
                if (unlockedArr != null) {
                    for (i in 0 until unlockedArr.length()) {
                        val id = unlockedArr.optString(i)
                        if (id.isNotBlank()) unlocked.add(id)
                    }
                }
                val inv = mutableMapOf<String, Int>()
                val invObj = obj.optJSONObject("inventory")
                if (invObj != null) {
                    val keys = invObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val qty = invObj.optInt(k, 0)
                        if (qty > 0) inv[k] = qty
                    }
                }
                val ownedBlankets = mutableSetOf(DEFAULT_BLANKET_ID)
                val blanketsArr = obj.optJSONArray("ownedBlanketIds")
                if (blanketsArr != null) {
                    for (i in 0 until blanketsArr.length()) {
                        val id = blanketsArr.optString(i)
                        if (id.isNotBlank()) ownedBlankets.add(id)
                    }
                }
                val rawEquipped = obj.optString("equippedBlanketId", DEFAULT_BLANKET_ID)
                val equippedBlanket = if (rawEquipped.isNotBlank() && ownedBlankets.contains(rawEquipped)) {
                    rawEquipped
                } else {
                    DEFAULT_BLANKET_ID
                }
                GameSaveData(
                    coins = obj.optInt("coins", DEFAULT_STARTING_COINS).coerceAtLeast(0),
                    stats = PetStats(
                        energy = obj.optInt("energy", 85),
                        hunger = obj.optInt("hunger", 80),
                        mood = obj.optInt("mood", 85),
                        health = obj.optInt("health", 100),
                    ).clamped(),
                    unlockedIds = unlocked,
                    inventory = inv,
                    equippedBlanketId = equippedBlanket,
                    ownedBlanketIds = ownedBlankets,
                )
            } catch (_: Exception) {
                GameSaveData()
            }
        }
    }
}

data class PetNote(
    val id: String,
    val content: String,
    val remindAtMillis: Long? = null,
    val isUrgent: Boolean = false,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("content", content.take(MAX_CONTENT_LENGTH))
        if (remindAtMillis != null) {
            put("remindAtMillis", remindAtMillis)
        } else {
            put("remindAtMillis", JSONObject.NULL)
        }
        put("isUrgent", isUrgent)
        put("isCompleted", isCompleted)
        put("createdAtMillis", createdAtMillis)
    }

    companion object {
        const val MAX_CONTENT_LENGTH = 140
        const val REMINDER_FEE_COINS = 10
        const val FREEZE_FEE_COINS = 15

        fun fromJsonObject(obj: JSONObject): PetNote? {
            val id = obj.optString("id")
            val content = obj.optString("content").trim().take(MAX_CONTENT_LENGTH)
            if (id.isBlank() || content.isBlank()) return null
            val remindAt = if (obj.isNull("remindAtMillis")) {
                null
            } else {
                obj.optLong("remindAtMillis", -1L).takeIf { it > 0L }
            }
            return PetNote(
                id = id,
                content = content,
                remindAtMillis = remindAt,
                isUrgent = obj.optBoolean("isUrgent", false),
                isCompleted = obj.optBoolean("isCompleted", false),
                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
            )
        }

        fun listToJsonString(notes: List<PetNote>): String {
            val arr = JSONArray()
            notes.forEach { arr.put(it.toJsonObject()) }
            return arr.toString()
        }

        fun listFromJsonString(raw: String?): List<PetNote> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        fromJsonObject(obj)?.let { add(it) }
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

data class ShopOutfitItem(
    val unlockId: String,
    val name: String,
    val price: Int,
    val topStyle: TopStyle? = null,
    val bottomStyle: BottomStyle? = null,
    val hatStyle: HatStyle? = null,
) {
    fun previewEntryKey(): String = when {
        topStyle != null -> "05_tops/${topStyle.key}_idle"
        hatStyle != null -> "08_hats/${hatStyle.key}_idle"
        else -> ""
    }
}

data class ShopConsumableItem(
    val id: String,
    val name: String,
    val category: ConsumableCategory,
    val price: Int,
    val hungerDelta: Int = 0,
    val moodDelta: Int = 0,
    val healthDelta: Int = 0,
    val energyDelta: Int = 0,
) {
    val animType: AnimType
        get() = AnimType.HAPPY

    val iconName: String
        get() = when (category) {
            ConsumableCategory.FOOD -> "ic_cat_food"
            ConsumableCategory.DRINK -> "ic_cat_drink"
            ConsumableCategory.MEDICINE -> "ic_cat_med"
        }

    val thumbEntryKey: String
        get() = "thumb/$id"
}

enum class PetActivity(
    val title: String,
    val subtitle: String,
    val anim: AnimType,
    val coinsDelta: Int,
    val energyDelta: Int,
    val hungerDelta: Int,
    val moodDelta: Int,
    val healthDelta: Int = 0,
    val isOneShot: Boolean = false,
) {
    WORK_OFFICE(
        title = "Office Work",
        subtitle = "+50 Coins • -15 Energy",
        anim = AnimType.WORK_OFFICE,
        coinsDelta = 50,
        energyDelta = -15,
        hungerDelta = 0,
        moodDelta = 0,
    ),
    WORK_COOK(
        title = "Cooking",
        subtitle = "+30 Coins • +20 Hunger",
        anim = AnimType.WORK_COOK,
        coinsDelta = 30,
        energyDelta = -10,
        hungerDelta = 20,
        moodDelta = 5,
    ),
    WORK_DISHES(
        title = "Wash Dishes",
        subtitle = "+35 Coins • -10 Energy",
        anim = AnimType.WORK_DISHES,
        coinsDelta = 35,
        energyDelta = -10,
        hungerDelta = 0,
        moodDelta = 0,
    ),
    SWIM(
        title = "Swim",
        subtitle = "+25 Mood • +10 Health",
        anim = AnimType.SWIM,
        coinsDelta = 0,
        energyDelta = -15,
        hungerDelta = -5,
        moodDelta = 25,
        healthDelta = 10,
    ),
    DANCE(
        title = "Dance",
        subtitle = "+25 Mood • +10 Coins",
        anim = AnimType.DANCE,
        coinsDelta = 10,
        energyDelta = -10,
        hungerDelta = -5,
        moodDelta = 25,
    ),
    WAVE(
        title = "Say Hi",
        subtitle = "+15 Mood • +10 Coins",
        anim = AnimType.WAVE,
        coinsDelta = 10,
        energyDelta = 0,
        hungerDelta = 0,
        moodDelta = 15,
        isOneShot = true,
    ),
    CHAT(
        title = "Chat",
        subtitle = "+15 Mood • +10 Coins",
        anim = AnimType.TALK,
        coinsDelta = 10,
        energyDelta = 0,
        hungerDelta = 0,
        moodDelta = 15,
        isOneShot = true,
    ),
    REST(
        title = "Relax",
        subtitle = "+40 Energy • +10 Health",
        anim = AnimType.IDLE,
        coinsDelta = 0,
        energyDelta = 40,
        hungerDelta = 0,
        moodDelta = 10,
        healthDelta = 10,
    ),
}

object ShopCatalog {
    val outfitsAndHats: List<ShopOutfitItem> = listOf(
        // 8 Special Outfit Sets (unlocks matching Top + Bottom)
        ShopOutfitItem(
            unlockId = GameSaveData.outfitUnlockId(TopStyle.AO_DAI_TRANG.key),
            name = "White Ao Dai",
            price = 350,
            topStyle = TopStyle.AO_DAI_TRANG,
            bottomStyle = BottomStyle.AO_DAI_TRANG,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.outfitUnlockId(TopStyle.AO_DAI_DO_TET.key),
            name = "Red Tet Ao Dai",
            price = 400,
            topStyle = TopStyle.AO_DAI_DO_TET,
            bottomStyle = BottomStyle.AO_DAI_DO_TET,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.outfitUnlockId(TopStyle.AO_BA_BA_NAU.key),
            name = "Brown Ao Ba Ba",
            price = 250,
            topStyle = TopStyle.AO_BA_BA_NAU,
            bottomStyle = BottomStyle.AO_BA_BA_NAU,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.outfitUnlockId(TopStyle.AO_BA_BA_HONG.key),
            name = "Pink Ao Ba Ba",
            price = 260,
            topStyle = TopStyle.AO_BA_BA_HONG,
            bottomStyle = BottomStyle.AO_BA_BA_HONG,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.outfitUnlockId(TopStyle.AO_CO_DO_SAO_VANG.key),
            name = "Red Star Tee",
            price = 200,
            topStyle = TopStyle.AO_CO_DO_SAO_VANG,
            bottomStyle = BottomStyle.AO_CO_DO_SAO_VANG,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.outfitUnlockId(TopStyle.AO_DOAN_THANH_NIEN.key),
            name = "Youth Union Shirt",
            price = 220,
            topStyle = TopStyle.AO_DOAN_THANH_NIEN,
            bottomStyle = BottomStyle.AO_DOAN_THANH_NIEN,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.outfitUnlockId(TopStyle.AO_TU_THAN.key),
            name = "Four-Panel Dress",
            price = 380,
            topStyle = TopStyle.AO_TU_THAN,
            bottomStyle = BottomStyle.AO_TU_THAN,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.outfitUnlockId(TopStyle.DONG_PHUC_HOC_SINH_VN.key),
            name = "School Uniform",
            price = 240,
            topStyle = TopStyle.DONG_PHUC_HOC_SINH_VN,
            bottomStyle = BottomStyle.DONG_PHUC_HOC_SINH_VN,
        ),
        // 8 Special Hats
        ShopOutfitItem(
            unlockId = GameSaveData.hatUnlockId(HatStyle.NON_LA.key),
            name = "Conical Hat",
            price = 180,
            hatStyle = HatStyle.NON_LA,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.hatUnlockId(HatStyle.MU_COI.key),
            name = "Pith Helmet",
            price = 190,
            hatStyle = HatStyle.MU_COI,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.hatUnlockId(HatStyle.KHAN_DONG_TET.key),
            name = "Tet Headwrap",
            price = 260,
            hatStyle = HatStyle.KHAN_DONG_TET,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.hatUnlockId(HatStyle.KHAN_RAN_NAM_BO.key),
            name = "Checkered Scarf",
            price = 150,
            hatStyle = HatStyle.KHAN_RAN_NAM_BO,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.hatUnlockId(HatStyle.MU_LEN_HOA_CUC.key),
            name = "Daisy Beanie",
            price = 170,
            hatStyle = HatStyle.MU_LEN_HOA_CUC,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.hatUnlockId(HatStyle.MU_TAI_BEO.key),
            name = "Bucket Hat",
            price = 160,
            hatStyle = HatStyle.MU_TAI_BEO,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.hatUnlockId(HatStyle.NON_BAO_HIEM_XE_OM.key),
            name = "Scooter Helmet",
            price = 220,
            hatStyle = HatStyle.NON_BAO_HIEM_XE_OM,
        ),
        ShopOutfitItem(
            unlockId = GameSaveData.hatUnlockId(HatStyle.NON_QUAI_THAO.key),
            name = "Flat Palm Hat",
            price = 240,
            hatStyle = HatStyle.NON_QUAI_THAO,
        ),
    )

    val foodItems: List<ShopConsumableItem> = listOf(
        ShopConsumableItem("food_banh_mi", "Banh Mi", ConsumableCategory.FOOD, 25, hungerDelta = 22, moodDelta = 8),
        ShopConsumableItem("food_pho_bo", "Beef Pho", ConsumableCategory.FOOD, 45, hungerDelta = 35, moodDelta = 12),
        ShopConsumableItem("food_bun_bo_hue", "Spicy Beef Noodles", ConsumableCategory.FOOD, 45, hungerDelta = 34, moodDelta = 14),
        ShopConsumableItem("food_com_tam", "Broken Rice", ConsumableCategory.FOOD, 40, hungerDelta = 32, moodDelta = 10),
        ShopConsumableItem("food_bun_dau_mam_tom", "Vermicelli & Tofu", ConsumableCategory.FOOD, 50, hungerDelta = 38, moodDelta = 15),
        ShopConsumableItem("food_banh_chung", "Square Tet Cake", ConsumableCategory.FOOD, 50, hungerDelta = 40, moodDelta = 14),
        ShopConsumableItem("food_banh_xeo", "Crispy Pancake", ConsumableCategory.FOOD, 35, hungerDelta = 28, moodDelta = 12),
        ShopConsumableItem("food_goi_cuon", "Spring Rolls", ConsumableCategory.FOOD, 30, hungerDelta = 22, moodDelta = 10),
        ShopConsumableItem("food_banh_bao", "Steamed Bun", ConsumableCategory.FOOD, 25, hungerDelta = 20, moodDelta = 6),
        ShopConsumableItem("food_banh_trang_tron", "Rice Paper Salad", ConsumableCategory.FOOD, 25, hungerDelta = 18, moodDelta = 12),
        ShopConsumableItem("food_bap_nuong", "Grilled Corn", ConsumableCategory.FOOD, 20, hungerDelta = 16, moodDelta = 8),
        ShopConsumableItem("food_che_ba_mau", "Three-Color Dessert", ConsumableCategory.FOOD, 30, hungerDelta = 18, moodDelta = 16),
        ShopConsumableItem("food_nem_chua", "Cured Pork Roll", ConsumableCategory.FOOD, 25, hungerDelta = 18, moodDelta = 10),
        ShopConsumableItem("food_sua_chua_nep_cam", "Purple Rice Yogurt", ConsumableCategory.FOOD, 30, hungerDelta = 20, moodDelta = 14),
        ShopConsumableItem("food_xoai_lac", "Shaken Spicy Mango", ConsumableCategory.FOOD, 20, hungerDelta = 15, moodDelta = 12),
        ShopConsumableItem("food_xoi_la_chuoi", "Sticky Rice", ConsumableCategory.FOOD, 25, hungerDelta = 24, moodDelta = 8),
    )

    val drinkItems: List<ShopConsumableItem> = listOf(
        ShopConsumableItem("drink_ca_phe_sua_da", "Iced Milk Coffee", ConsumableCategory.DRINK, 25, hungerDelta = 10, moodDelta = 14, energyDelta = 12),
        ShopConsumableItem("drink_ca_phe_phin", "Phin Drip Coffee", ConsumableCategory.DRINK, 25, hungerDelta = 8, moodDelta = 12, energyDelta = 15),
        ShopConsumableItem("drink_tra_da_via_he", "Street Iced Tea", ConsumableCategory.DRINK, 15, hungerDelta = 8, moodDelta = 10),
        ShopConsumableItem("drink_tra_tac", "Kumquat Iced Tea", ConsumableCategory.DRINK, 20, hungerDelta = 10, moodDelta = 14),
        ShopConsumableItem("drink_nuoc_mia", "Sugarcane Juice", ConsumableCategory.DRINK, 20, hungerDelta = 14, moodDelta = 12, energyDelta = 8),
        ShopConsumableItem("drink_dua_tuoi", "Fresh Coconut", ConsumableCategory.DRINK, 30, hungerDelta = 16, moodDelta = 16, energyDelta = 8),
        ShopConsumableItem("drink_sua_tuoi_tran_chau", "Brown Sugar Boba", ConsumableCategory.DRINK, 35, hungerDelta = 18, moodDelta = 20),
        ShopConsumableItem("drink_tra_chanh", "Lime Iced Tea", ConsumableCategory.DRINK, 20, hungerDelta = 10, moodDelta = 12),
        ShopConsumableItem("drink_tra_dao_cam_sa", "Peach Lemongrass Tea", ConsumableCategory.DRINK, 30, hungerDelta = 12, moodDelta = 18),
        ShopConsumableItem("drink_tra_sen", "Lotus Iced Tea", ConsumableCategory.DRINK, 30, hungerDelta = 12, moodDelta = 16),
        ShopConsumableItem("drink_sinh_to_bo", "Avocado Smoothie", ConsumableCategory.DRINK, 35, hungerDelta = 22, moodDelta = 16),
        ShopConsumableItem("drink_rau_ma_dau_xanh", "Pennywort & Mung Bean", ConsumableCategory.DRINK, 25, hungerDelta = 14, moodDelta = 12, healthDelta = 5),
        ShopConsumableItem("drink_sua_dau_nanh", "Warm Soy Milk", ConsumableCategory.DRINK, 20, hungerDelta = 14, moodDelta = 10),
        ShopConsumableItem("drink_soda_chanh_muoi", "Salted Lime Soda", ConsumableCategory.DRINK, 25, hungerDelta = 10, moodDelta = 14, energyDelta = 6),
        ShopConsumableItem("drink_nuoc_sam", "Herbal Cooling Tea", ConsumableCategory.DRINK, 20, hungerDelta = 10, moodDelta = 12, healthDelta = 5),
        ShopConsumableItem("drink_nuoc_sau", "Dracontomelon Drink", ConsumableCategory.DRINK, 25, hungerDelta = 12, moodDelta = 15),
    )

    val medicineItems: List<ShopConsumableItem> = listOf(
        ShopConsumableItem("med_dau_gio_xanh", "Green Medicated Oil", ConsumableCategory.MEDICINE, 30, healthDelta = 22, energyDelta = 10),
        ShopConsumableItem("med_cao_sao_vang", "Golden Star Balm", ConsumableCategory.MEDICINE, 30, healthDelta = 24, energyDelta = 10),
        ShopConsumableItem("med_mieng_dan_ha_sot", "Cooling Fever Patch", ConsumableCategory.MEDICINE, 35, healthDelta = 28, energyDelta = 12),
        ShopConsumableItem("med_vien_sui_c", "Vitamin C Fizzy", ConsumableCategory.MEDICINE, 30, healthDelta = 20, energyDelta = 18),
        ShopConsumableItem("med_tra_gung_mat_ong", "Honey Ginger Tea", ConsumableCategory.MEDICINE, 35, healthDelta = 24, energyDelta = 14, moodDelta = 8),
        ShopConsumableItem("med_hop_so_cuu", "First Aid Kit", ConsumableCategory.MEDICINE, 60, healthDelta = 50, energyDelta = 20),
        ShopConsumableItem("med_bang_ca_nhan", "Adhesive Bandage", ConsumableCategory.MEDICINE, 25, healthDelta = 18, energyDelta = 6),
        ShopConsumableItem("med_khan_chuom_am", "Warm Compress", ConsumableCategory.MEDICINE, 30, healthDelta = 22, energyDelta = 12),
        ShopConsumableItem("med_nhiet_ke", "Thermometer Check", ConsumableCategory.MEDICINE, 25, healthDelta = 16, energyDelta = 8),
        ShopConsumableItem("med_nuoc_chanh_muoi_am", "Warm Salted Lime", ConsumableCategory.MEDICINE, 30, healthDelta = 20, energyDelta = 12),
        ShopConsumableItem("med_nuoc_yen_sao", "Bird's Nest Tonic", ConsumableCategory.MEDICINE, 60, healthDelta = 45, energyDelta = 30, moodDelta = 10),
        ShopConsumableItem("med_siro_ho_bao_thanh", "Herbal Cough Syrup", ConsumableCategory.MEDICINE, 40, healthDelta = 32, energyDelta = 10),
        ShopConsumableItem("med_thuoc_nho_mat", "Soothing Eye Drops", ConsumableCategory.MEDICINE, 30, healthDelta = 20, energyDelta = 14),
        ShopConsumableItem("med_tra_atiso", "Artichoke Detox Tea", ConsumableCategory.MEDICINE, 35, healthDelta = 26, energyDelta = 14),
        ShopConsumableItem("med_tui_chuom_nong", "Hot Water Bottle", ConsumableCategory.MEDICINE, 35, healthDelta = 24, energyDelta = 16, moodDelta = 6),
        ShopConsumableItem("med_vi_thuoc_cam", "Cold Relief Pack", ConsumableCategory.MEDICINE, 45, healthDelta = 36, energyDelta = 14),
    )

    val blankets: List<ShopBlanketItem> = listOf(
        // 4 Thin Blankets
        ShopBlanketItem("blanket_thin_cotton", "Cotton Striped Blanket", BlanketType.THIN, 0, 0xFFE8DDD0L),
        ShopBlanketItem("blanket_thin_linen", "Linen Cream Blanket", BlanketType.THIN, 120, 0xFFF5EFE6L),
        ShopBlanketItem("blanket_thin_bamboo", "Mint Bamboo Blanket", BlanketType.THIN, 140, 0xFFA7F3D0L),
        ShopBlanketItem("blanket_thin_lotus", "Hue Lotus Silk Blanket", BlanketType.THIN, 160, 0xFFFBCFE8L),
        // 4 Puffy Duvets
        ShopBlanketItem("blanket_puffy_white", "Fluffy White Duvet", BlanketType.PUFFY, 200, 0xFFF1F5F9L),
        ShopBlanketItem("blanket_puffy_con_cong", "Traditional Peacock Duvet", BlanketType.PUFFY, 250, 0xFF0D9488L),
        ShopBlanketItem("blanket_puffy_plaid", "Warm Plaid Duvet", BlanketType.PUFFY, 220, 0xFFDC2626L),
        ShopBlanketItem("blanket_puffy_bear", "Cozy Bear Duvet", BlanketType.PUFFY, 240, 0xFFB45309L),
    )
    val blanketsById: Map<String, ShopBlanketItem> = blankets.associateBy { it.id }

    val allConsumables: List<ShopConsumableItem> = foodItems + drinkItems + medicineItems
    val consumablesById: Map<String, ShopConsumableItem> = allConsumables.associateBy { it.id }
}
