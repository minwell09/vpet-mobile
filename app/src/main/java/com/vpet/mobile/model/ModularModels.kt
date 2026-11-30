package com.vpet.mobile.model

import androidx.compose.ui.graphics.ImageBitmap
import org.json.JSONObject

enum class BodyType(
    val key: String,
    val label: String,
    val shortLabel: String,
    val propBodyKey: String,
) {
    TINY_CHIBI("tiny_chibi", "Tiny Chibi", "Mini", propBodyKey = "chibi"),
    CHIBI("chibi", "Chibi", "Chibi", propBodyKey = "chibi"),
    STANDARD("standard", "Standard", "Std", propBodyKey = "standard"),
    TALL("tall", "Tall", "Tall", propBodyKey = "tall"),
    ATHLETIC("athletic", "Athletic", "Fit", propBodyKey = "tall"),
    CURVY_SOFT("curvy_soft", "Curvy Soft", "Soft", propBodyKey = "standard"),
}

enum class Gender(val key: String, val label: String, val symbol: String) {
    FEMALE("female", "Female", "F"),
    MALE("male", "Male", "M"),
}

enum class SkinTone(
    val key: String,
    val label: String,
    val swatchColor: Long,
    val spriteToneKey: String,
) {
    PORCELAIN("porcelain", "Porcelain", 0xFFFFF5EBL, spriteToneKey = "light"),
    WARM_IVORY("warm_ivory", "Warm Ivory", 0xFFFFDFC4L, spriteToneKey = "light"),
    NATURAL_FAIR("natural_fair", "Natural Fair", 0xFFF8D1B5L, spriteToneKey = "light"),
    HONEY_TAN("honey_tan", "Honey Tan", 0xFFD99B66L, spriteToneKey = "tan"),
    GOLDEN_OLIVE("golden_olive", "Golden Olive", 0xFFC69C6DL, spriteToneKey = "tan"),
    DEEP_COCOA("deep_cocoa", "Deep Cocoa", 0xFF8D5524L, spriteToneKey = "dark"),
}

enum class FaceType(
    val key: String,
    val label: String,
    val fallbackKey: String,
) {
    ROUND("round", "Round", fallbackKey = "round"),
    SHARP("sharp", "Sharp", fallbackKey = "sharp"),
    GENTLE("gentle", "Gentle", fallbackKey = "soft"),
    CAT_EYE("cat_eye", "Cat Eye", fallbackKey = "sharp"),
}

enum class EyeColor(val key: String, val label: String, val swatchColor: Long) {
    BROWN("brown", "Brown", 0xFF6B4226L),
    BLACK("black", "Black", 0xFF1E293BL),
    BLUE("blue", "Blue", 0xFF3B82F6L),
    GREEN("green", "Green", 0xFF10B981L),
    AMBER("amber", "Amber", 0xFFD97706L),
    VIOLET("violet", "Violet", 0xFF8B5CF6L),
}

enum class FacialDetail(val key: String, val label: String) {
    NONE("none", "None"),
    ROSY_CHEEKS("rosy_cheeks", "Rosy Cheeks"),
    FRECKLES("freckles", "Freckles"),
    BEAUTY_MARK("beauty_mark", "Beauty Mark"),
    NOSE_BANDAID("nose_bandaid", "Nose Bandaid"),
    SLEEPY_EYES("sleepy_eyes", "Sleepy Eyes"),
}

enum class ShoeStyle(val key: String, val label: String) {
    SNEAKERS("sneakers", "Sneakers"),
    BOOTS("boots", "Boots"),
    LOAFERS("loafers", "Loafers"),
}

enum class BottomStyle(
    val key: String,
    val label: String,
    val isVnOutfit: Boolean = false,
) {
    PLEATED_SKIRT("pleated_skirt", "Pleated Skirt"),
    JEANS("jeans", "Jeans"),
    SHORTS("shorts", "Shorts"),
    AO_DAI_TRANG("ao_dai_trang", "White Ao Dai Pants", isVnOutfit = true),
    AO_DAI_DO_TET("ao_dai_do_tet", "Red Tet Ao Dai Pants", isVnOutfit = true),
    AO_BA_BA_NAU("ao_ba_ba_nau", "Brown Ao Ba Ba Pants", isVnOutfit = true),
    AO_BA_BA_HONG("ao_ba_ba_hong", "Pink Ao Ba Ba Pants", isVnOutfit = true),
    AO_CO_DO_SAO_VANG("ao_co_do_sao_vang", "Red Star Set Shorts", isVnOutfit = true),
    AO_DOAN_THANH_NIEN("ao_doan_thanh_nien", "Youth Union Pants", isVnOutfit = true),
    AO_TU_THAN("ao_tu_than", "Four-Panel Skirt", isVnOutfit = true),
    DONG_PHUC_HOC_SINH_VN("dong_phuc_hoc_sinh_vn", "School Uniform Bottom", isVnOutfit = true),
}

enum class TopStyle(
    val key: String,
    val label: String,
    val isVnOutfit: Boolean = false,
) {
    SHIRT("shirt", "Basic Shirt"),
    HOODIE("hoodie", "Hoodie"),
    JACKET("jacket", "Jacket"),
    AO_DAI_TRANG("ao_dai_trang", "White Ao Dai", isVnOutfit = true),
    AO_DAI_DO_TET("ao_dai_do_tet", "Red Tet Ao Dai", isVnOutfit = true),
    AO_BA_BA_NAU("ao_ba_ba_nau", "Brown Ao Ba Ba", isVnOutfit = true),
    AO_BA_BA_HONG("ao_ba_ba_hong", "Pink Ao Ba Ba", isVnOutfit = true),
    AO_CO_DO_SAO_VANG("ao_co_do_sao_vang", "Red Star Tee", isVnOutfit = true),
    AO_DOAN_THANH_NIEN("ao_doan_thanh_nien", "Youth Union Shirt", isVnOutfit = true),
    AO_TU_THAN("ao_tu_than", "Four-Panel Dress", isVnOutfit = true),
    DONG_PHUC_HOC_SINH_VN("dong_phuc_hoc_sinh_vn", "School Uniform", isVnOutfit = true),
}

enum class HairStyle(val key: String, val label: String) {
    BOB("bob", "Short Bob"),
    PONYTAIL("ponytail", "Ponytail"),
    TWINTAILS("twintails", "Twintails"),
    SPIKY("spiky", "Spiky"),
    PARTED("parted", "Parted"),
    WAVY("wavy", "Wavy"),
    MESSY_BUN("messy_bun", "Messy Bun"),
    WOLF_CUT("wolf_cut", "Wolf Cut"),
    SIDE_BRAID("side_braid", "Side Braid"),
    UNDERCUT("undercut", "Undercut"),
}

enum class HairColor(
    val key: String,
    val label: String,
    val swatchColor: Long,
    val spriteColorKey: String,
) {
    BROWN("brown", "Brown", 0xFF7F4F24L, spriteColorKey = "brown"),
    BLACK("black", "Black", 0xFF334155L, spriteColorKey = "black"),
    ASH_GREY("ash_grey", "Ash Grey", 0xFF94A3B8L, spriteColorKey = "black"),
    MILK_TEA("milk_tea", "Milk Tea", 0xFFD6B588L, spriteColorKey = "brown"),
    CRIMSON("crimson", "Crimson", 0xFFDC2626L, spriteColorKey = "brown"),
    SAKURA_PINK("sakura_pink", "Sakura Pink", 0xFFF472B6L, spriteColorKey = "brown"),
}

enum class GlassStyle(val key: String, val label: String) {
    NONE("none", "None"),
    ROUND_GLASSES("round_glasses", "Round Glasses"),
    SQUARE_GLASSES("square_glasses", "Square Glasses"),
    SUNGLASSES("sunglasses", "Sunglasses"),
}

enum class HatStyle(
    val key: String,
    val label: String,
    val isVnOutfit: Boolean = false,
) {
    NONE("none", "None"),
    CAP("cap", "Cap"),
    BEANIE("beanie", "Beanie"),
    RIBBON("ribbon", "Ribbon"),
    STRAW_HAT("straw_hat", "Straw Hat"),
    NON_LA("non_la", "Conical Hat", isVnOutfit = true),
    MU_COI("mu_coi", "Pith Helmet", isVnOutfit = true),
    KHAN_DONG_TET("khan_dong_tet", "Tet Headwrap", isVnOutfit = true),
    KHAN_RAN_NAM_BO("khan_ran_nam_bo", "Checkered Scarf", isVnOutfit = true),
    MU_LEN_HOA_CUC("mu_len_hoa_cuc", "Daisy Beanie", isVnOutfit = true),
    MU_TAI_BEO("mu_tai_beo", "Bucket Hat", isVnOutfit = true),
    NON_BAO_HIEM_XE_OM("non_bao_hiem_xe_om", "Scooter Helmet", isVnOutfit = true),
    NON_QUAI_THAO("non_quai_thao", "Flat Palm Hat", isVnOutfit = true),
}

enum class AnimType(
    val key: String,
    val label: String,
    val defaultFps: Int,
    val isLifestyle: Boolean = false,
) {
    IDLE("idle", "Idle", 4),
    BLINK("blink", "Blink", 8),
    YAWN("yawn", "Yawn", 6),
    SLEEP("sleep", "Sleep", 2),
    WAKEUP("wakeup", "Wakeup", 8),
    HAPPY("happy", "Happy", 8),
    SAD("sad", "Sad", 5),
    TALK("talk", "Talk", 8),
    WALK("walk", "Walk", 10),
    JUMP("jump", "Jump", 10),
    CLIMB("climb", "Climb", 8),
    DRAGGED("dragged", "Dragged", 10),
    WORK("work", "Work", 6, isLifestyle = true),
    EAT("eat", "Eat", 6, isLifestyle = true),
    CHILL("chill", "PC Gaming", 10, isLifestyle = true),
    WATCH_MOVIE("watch_movie", "Watch Movie", 6, isLifestyle = true),
    HEAL("heal", "Heal", 6, isLifestyle = true),
    THROWN("thrown", "Thrown", 12, isLifestyle = true),
    LAND_MATTRESS("land_mattress", "Mattress Land", 8, isLifestyle = true),
    READ_BOOK("read_book", "Read Book", 5, isLifestyle = true),
    STUDY("study", "Study", 6, isLifestyle = true),
    RESIST_DISMISS("resist_dismiss", "Resist", 12, isLifestyle = true),
    DISMISS_LONELY("dismiss_lonely", "Dismiss Lonely", 6, isLifestyle = true),
    DISMISS_HAPPY("dismiss_happy", "Dismiss Happy", 6, isLifestyle = true),
}

enum class PropStyle(
    val key: String,
    val label: String,
    val compatibleAnim: AnimType?,
    val propAnimSuffix: String? = null,
    val exactPropName: String? = null,
) {
    NONE("none", "None", null),
    DESK_LAPTOP("desk_laptop", "Laptop Desk", AnimType.WORK),
    DESK_BOOK("desk_book", "Study Desk", AnimType.WORK),
    FOOD_BURGER("food_burger", "Burger", AnimType.EAT),
    DRINK_BOBA("drink_boba", "Boba Tea", AnimType.EAT),
    PC_GAMING("pc_gaming", "PC Gaming", AnimType.CHILL),
    CINEMA_SEAT("cinema_seat", "Cinema Seat", AnimType.WATCH_MOVIE),
    WIND_TRAIL("wind_trail", "Wind Trail", AnimType.THROWN, propAnimSuffix = "thrown"),
    CRASH_MATTRESS("crash_mattress", "Crash Mattress", AnimType.LAND_MATTRESS, propAnimSuffix = "land"),
    BOOK_READ("book_read", "Open Book", AnimType.READ_BOOK, exactPropName = "book_read"),
    DESK_STUDY("desk_study", "Study Lamp Desk", AnimType.STUDY, exactPropName = "desk_study"),
    PANIC_SWEAT("panic_sweat", "Panic Sweat", AnimType.RESIST_DISMISS, propAnimSuffix = "resist"),
    DOOR_LONELY("door_lonely", "Lonely Door", AnimType.DISMISS_LONELY, exactPropName = "door_lonely_dismiss"),
    DOOR_HAPPY("door_happy", "Happy Door", AnimType.DISMISS_HAPPY, exactPropName = "door_happy_dismiss"),
    SPEECH_SPARK("speech_spark", "Speech Spark", AnimType.TALK),
    DUST_STEP("dust_step", "Dust Step", AnimType.WALK),
}

enum class LayerSlot(val folder: String) {
    BODY("01_body"),
    FACE("02_face"),
    SHOES("03_shoes"),
    BOTTOMS("04_bottoms"),
    TOPS("05_tops"),
    HAIR("06_hair"),
    GLASSES("07_glasses"),
    HATS("08_hats"),
    PROPS("09_props"),
}

data class AtlasLayerSpec(
    val slot: LayerSlot,
    val packName: String,
    val entryKey: String,
)

data class ModularCharacterConfig(
    val bodyType: BodyType = BodyType.STANDARD,
    val gender: Gender = Gender.FEMALE,
    val skinTone: SkinTone = SkinTone.WARM_IVORY,
    val faceType: FaceType = FaceType.ROUND,
    val eyeColor: EyeColor = EyeColor.BROWN,
    val facialDetail: FacialDetail = FacialDetail.NONE,
    val shoeStyle: ShoeStyle = ShoeStyle.SNEAKERS,
    val bottomStyle: BottomStyle = BottomStyle.JEANS,
    val topStyle: TopStyle = TopStyle.SHIRT,
    val hairStyle: HairStyle = HairStyle.BOB,
    val hairColor: HairColor = HairColor.BROWN,
    val glassStyle: GlassStyle = GlassStyle.NONE,
    val hatStyle: HatStyle = HatStyle.NONE,
    val propStyle: PropStyle = PropStyle.NONE,
) {
    /**
     * Resolves which built-in 9th-layer prop (`props_all`) should render for the given animation
     * when no custom VN consumable prop is active.
     */
    fun resolveActiveProp(anim: AnimType, propOverride: PropStyle? = null): PropStyle {
        if (propOverride != null) {
            return if (propOverride != PropStyle.NONE && propOverride.compatibleAnim == anim) {
                propOverride
            } else {
                PropStyle.NONE
            }
        }
        return when (anim) {
            AnimType.WORK -> if (propStyle.compatibleAnim == AnimType.WORK) propStyle else PropStyle.DESK_LAPTOP
            AnimType.EAT -> if (propStyle.compatibleAnim == AnimType.EAT) propStyle else PropStyle.FOOD_BURGER
            AnimType.CHILL -> PropStyle.PC_GAMING
            AnimType.WATCH_MOVIE -> PropStyle.CINEMA_SEAT
            AnimType.THROWN -> PropStyle.WIND_TRAIL
            AnimType.LAND_MATTRESS -> PropStyle.CRASH_MATTRESS
            AnimType.READ_BOOK -> PropStyle.BOOK_READ
            AnimType.STUDY -> PropStyle.DESK_STUDY
            AnimType.RESIST_DISMISS -> PropStyle.PANIC_SWEAT
            AnimType.DISMISS_LONELY -> PropStyle.DOOR_LONELY
            AnimType.DISMISS_HAPPY -> PropStyle.DOOR_HAPPY
            AnimType.TALK -> PropStyle.SPEECH_SPARK
            AnimType.WALK -> PropStyle.DUST_STEP
            else -> PropStyle.NONE
        }
    }

    /**
     * Ordered 9-layer Texture Atlas lookup specs from bottom (`01_body`) to top (`09_props`):
     * - 12 base animations route to `base_{bodyType}`.
     * - Lifestyle animations route to `lifestyle_{bodyType}`.
     * - Special VN outfits/hats route their specific layer to `vn_outfits_96_{bodyType}`.
     * - Layer 9 (`09_props`) routes to `vn_blankets_96` for `sleep`/`wakeup` when [equippedBlanketId]
     *   is provided, `vn_props_96` for consumables, or `props_all` for built-in props.
     */
    fun atlasLayerSpecs(
        anim: AnimType,
        propOverride: PropStyle? = null,
        customVnPropId: String? = null,
        equippedBlanketId: String? = null,
    ): List<AtlasLayerSpec> {
        val bodyKey = bodyType.key
        val propBody = bodyType.propBodyKey
        val skinKey = skinTone.spriteToneKey
        val hairColorKey = hairColor.spriteColorKey
        val charPack = if (anim.isLifestyle) "lifestyle_$bodyKey" else "base_$bodyKey"
        val vnOutfitPack = vnOutfitsPackFor(bodyType)
        val a = anim.key
        val activeProp = if (customVnPropId != null) PropStyle.NONE else resolveActiveProp(anim, propOverride)

        val bottomsPack = if (bottomStyle.isVnOutfit) vnOutfitPack else charPack
        val topsPack = if (topStyle.isVnOutfit) vnOutfitPack else charPack
        val hatsPack = if (hatStyle.isVnOutfit) vnOutfitPack else charPack

        return buildList {
            add(AtlasLayerSpec(LayerSlot.BODY, charPack, "01_body/${gender.key}_${skinKey}_$a"))
            add(AtlasLayerSpec(LayerSlot.FACE, charPack, "02_face/${faceType.key}_${skinKey}_$a"))
            add(AtlasLayerSpec(LayerSlot.SHOES, charPack, "03_shoes/${shoeStyle.key}_$a"))
            add(AtlasLayerSpec(LayerSlot.BOTTOMS, bottomsPack, "04_bottoms/${bottomStyle.key}_$a"))
            add(AtlasLayerSpec(LayerSlot.TOPS, topsPack, "05_tops/${topStyle.key}_$a"))
            add(AtlasLayerSpec(LayerSlot.HAIR, charPack, "06_hair/${hairStyle.key}_${hairColorKey}_$a"))
            if (glassStyle != GlassStyle.NONE) {
                add(AtlasLayerSpec(LayerSlot.GLASSES, charPack, "07_glasses/${glassStyle.key}_$a"))
            }
            if (hatStyle != HatStyle.NONE) {
                add(AtlasLayerSpec(LayerSlot.HATS, hatsPack, "08_hats/${hatStyle.key}_$a"))
            }
            if (!equippedBlanketId.isNullOrBlank() && (anim == AnimType.SLEEP || anim == AnimType.WAKEUP)) {
                add(AtlasLayerSpec(LayerSlot.PROPS, VN_BLANKETS_ATLAS_PACK, "${equippedBlanketId}_$a"))
            } else if (!customVnPropId.isNullOrBlank() && (anim == AnimType.EAT || anim == AnimType.HEAL)) {
                add(AtlasLayerSpec(LayerSlot.PROPS, VN_PROPS_ATLAS_PACK, "$propBody/09_props/${customVnPropId}_$a"))
            } else if (activeProp != PropStyle.NONE) {
                val propEntry = activeProp.exactPropName
                    ?: "${activeProp.key}_${activeProp.propAnimSuffix ?: a}"
                add(AtlasLayerSpec(LayerSlot.PROPS, PROPS_ATLAS_PACK, "$propBody/09_props/$propEntry"))
            }
        }
    }

    fun toJsonString(): String = JSONObject().apply {
        put("bodyType", bodyType.key)
        put("gender", gender.key)
        put("skinTone", skinTone.key)
        put("faceType", faceType.key)
        put("eyeColor", eyeColor.key)
        put("facialDetail", facialDetail.key)
        put("shoeStyle", shoeStyle.key)
        put("bottomStyle", bottomStyle.key)
        put("topStyle", topStyle.key)
        put("hairStyle", hairStyle.key)
        put("hairColor", hairColor.key)
        put("glassStyle", glassStyle.key)
        put("hatStyle", hatStyle.key)
        put("propStyle", propStyle.key)
    }.toString()

    companion object {
        const val PROPS_ATLAS_PACK = "props_all"
        const val VN_OUTFITS_ATLAS_PREFIX = "vn_outfits_96_"
        const val VN_PROPS_ATLAS_PACK = "vn_props_96"
        const val VN_BLANKETS_ATLAS_PACK = "vn_blankets_96"

        fun vnOutfitsPackFor(bodyType: BodyType): String = "$VN_OUTFITS_ATLAS_PREFIX${bodyType.key}"

        fun fromJsonString(raw: String?): ModularCharacterConfig {
            if (raw.isNullOrBlank()) return ModularCharacterConfig()
            return try {
                val obj = JSONObject(raw)
                val rawSkin = obj.optString("skinTone")
                val resolvedSkin = when (rawSkin) {
                    "light" -> SkinTone.WARM_IVORY
                    "tan" -> SkinTone.HONEY_TAN
                    "dark" -> SkinTone.DEEP_COCOA
                    else -> SkinTone.entries.firstOrNull { it.key == rawSkin } ?: SkinTone.WARM_IVORY
                }
                val rawFace = obj.optString("faceType")
                val resolvedFace = when (rawFace) {
                    "soft" -> FaceType.GENTLE
                    else -> FaceType.entries.firstOrNull { it.key == rawFace } ?: FaceType.ROUND
                }
                ModularCharacterConfig(
                    bodyType = BodyType.entries.firstOrNull { it.key == obj.optString("bodyType") } ?: BodyType.STANDARD,
                    gender = Gender.entries.firstOrNull { it.key == obj.optString("gender") } ?: Gender.FEMALE,
                    skinTone = resolvedSkin,
                    faceType = resolvedFace,
                    eyeColor = EyeColor.entries.firstOrNull { it.key == obj.optString("eyeColor") } ?: EyeColor.BROWN,
                    facialDetail = FacialDetail.entries.firstOrNull { it.key == obj.optString("facialDetail") } ?: FacialDetail.NONE,
                    shoeStyle = ShoeStyle.entries.firstOrNull { it.key == obj.optString("shoeStyle") } ?: ShoeStyle.SNEAKERS,
                    bottomStyle = BottomStyle.entries.firstOrNull { it.key == obj.optString("bottomStyle") } ?: BottomStyle.JEANS,
                    topStyle = TopStyle.entries.firstOrNull { it.key == obj.optString("topStyle") } ?: TopStyle.SHIRT,
                    hairStyle = HairStyle.entries.firstOrNull { it.key == obj.optString("hairStyle") } ?: HairStyle.BOB,
                    hairColor = HairColor.entries.firstOrNull { it.key == obj.optString("hairColor") } ?: HairColor.BROWN,
                    glassStyle = GlassStyle.entries.firstOrNull { it.key == obj.optString("glassStyle") } ?: GlassStyle.NONE,
                    hatStyle = HatStyle.entries.firstOrNull { it.key == obj.optString("hatStyle") } ?: HatStyle.NONE,
                    propStyle = when (val rawProp = obj.optString("propStyle")) {
                        "game_console" -> PropStyle.PC_GAMING
                        else -> PropStyle.entries.firstOrNull { it.key == rawProp } ?: PropStyle.NONE
                    },
                )
            } catch (_: Exception) {
                ModularCharacterConfig()
            }
        }
    }
}

data class AtlasFrameRect(
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
    val frames: Int,
) {
    val frameWidth: Int get() = if (frames > 0) (w / frames).coerceAtLeast(1) else 96
    val frameHeight: Int get() = h.coerceAtLeast(1)
}

data class AtlasLayerDrawable(
    val slot: LayerSlot,
    val packName: String,
    val entryKey: String,
    val atlasBitmap: ImageBitmap,
    val rect: AtlasFrameRect,
) {
    val frameCount: Int get() = rect.frames.coerceAtLeast(1)
    val frameWidth: Int get() = rect.frameWidth
    val frameHeight: Int get() = rect.frameHeight
}

data class AtlasThumbnail(
    val atlasBitmap: ImageBitmap,
    val x: Int,
    val y: Int,
    val frameWidth: Int = 96,
    val frameHeight: Int = 96,
    val croppedBitmap: ImageBitmap? = null,
)

data class ModularRenderBundle(
    val layers: List<AtlasLayerDrawable>,
    val frameCount: Int,
    val frameWidth: Int,
    val frameHeight: Int,
    val isModularMode: Boolean = true,
)
