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
    val frameCount: Int,
    val sheetRelativePath: String,
    val loopStartFrame: Int = 0,
) {
    IDLE("idle", "Idle", 12, 16, "exports/catgirl_idle_sheet.png"),
    WALK("walk", "Walk", 12, 16, "exports/catgirl_walk_right_sheet.png"),
    WALK_RIGHT("walk_right", "Walk Right", 12, 16, "exports/catgirl_walk_right_sheet.png"),
    WALK_LEFT("walk_left", "Walk Left", 12, 16, "exports/catgirl_walk_left_sheet.png"),
    WALK_BACK("walk_back", "Walk Back", 12, 16, "exports/catgirl_walk_back_sheet.png"),
    JUMP("jump", "Jump", 12, 14, "exports/catgirl_jump_sheet.png"),
    WAVE("wave", "Wave", 12, 14, "exports/catgirl_wave_sheet.png"),
    SWIM("swim", "Swim", 12, 16, "exports/catgirl_swim_sheet.png", loopStartFrame = 6),
    WORK_OFFICE("work_office", "Office Work", 12, 16, "exports/catgirl_work_office_sheet.png"),
    WORK_COOK("work_cook", "Cooking", 12, 16, "exports/catgirl_work_cook_sheet.png"),
    WORK_DISHES("work_dishes", "Wash Dishes", 12, 16, "exports/catgirl_work_dishes_sheet.png"),
    TALK("talk", "Talk", 12, 16, "exports/catgirl_talk_sheet.png"),
    CRY("cry", "Cry", 12, 16, "exports/catgirl_cry_sheet.png"),
    HAPPY("happy", "Happy", 12, 16, "exports/catgirl_happy_sheet.png"),
    DANCE("dance", "Dance", 12, 16, "exports/catgirl_dance_sheet.png"),
    DRAG("drag", "Drag", 12, 24, "exports/catgirl_drag_sheet.png"),
}

enum class PropStyle(
    val key: String,
    val label: String,
    val compatibleAnim: AnimType?,
) {
    NONE("none", "None", null),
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
    fun resolveActiveProp(anim: AnimType, propOverride: PropStyle? = null): PropStyle = PropStyle.NONE

    /**
     * Single-sheet catgirl lookup spec (character customization is temporarily disabled).
     */
    fun atlasLayerSpecs(
        anim: AnimType,
        propOverride: PropStyle? = null,
        customVnPropId: String? = null,
        equippedBlanketId: String? = null,
    ): List<AtlasLayerSpec> = listOf(
        AtlasLayerSpec(
            slot = LayerSlot.BODY,
            packName = CATGIRL_PACK_NAME,
            entryKey = anim.key,
        ),
    )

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
        const val CATGIRL_PACK_NAME = "agent_pet_catgirl_96_v3"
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
                    propStyle = PropStyle.entries.firstOrNull { it.key == obj.optString("propStyle") } ?: PropStyle.NONE,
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
