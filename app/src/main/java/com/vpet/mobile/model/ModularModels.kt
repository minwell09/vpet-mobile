package com.vpet.mobile.model

import androidx.compose.ui.graphics.ImageBitmap
import org.json.JSONObject

enum class BodyType(val key: String, val label: String) {
    CHIBI("chibi", "Chibi"),
    STANDARD("standard", "Standard"),
    TALL("tall", "Tall"),
}

enum class Gender(val key: String, val label: String, val symbol: String) {
    FEMALE("female", "Nữ", "♀"),
    MALE("male", "Nam", "♂"),
}

enum class SkinTone(val key: String, val label: String, val swatchColor: Long) {
    LIGHT("light", "Sáng", 0xFFFFE2D1L),
    TAN("tan", "Ngăm", 0xFFB57C58L),
    DARK("dark", "Nâu", 0xFF634133L),
}

enum class FaceType(val key: String, val label: String) {
    ROUND("round", "Tròn"),
    SHARP("sharp", "Sắc"),
    SOFT("soft", "Mềm"),
}

enum class ShoeStyle(val key: String, val label: String) {
    SNEAKERS("sneakers", "Sneakers"),
    BOOTS("boots", "Boots"),
    LOAFERS("loafers", "Loafers"),
}

enum class BottomStyle(val key: String, val label: String) {
    PLEATED_SKIRT("pleated_skirt", "Váy xếp"),
    JEANS("jeans", "Jeans"),
    SHORTS("shorts", "Shorts"),
}

enum class TopStyle(val key: String, val label: String) {
    SHIRT("shirt", "Sơ mi"),
    HOODIE("hoodie", "Hoodie"),
    JACKET("jacket", "Áo khoác"),
}

enum class HairStyle(val key: String, val label: String) {
    BOB("bob", "Bob"),
    PONYTAIL("ponytail", "Đuôi ngựa"),
    TWINTAILS("twintails", "Hai bím"),
    SPIKY("spiky", "Tóc dựng"),
    PARTED("parted", "Rẽ ngôi"),
    WAVY("wavy", "Xoăn sóng"),
}

enum class HairColor(val key: String, val label: String, val swatchColor: Long) {
    BROWN("brown", "Nâu", 0xFF6B4226L),
    BLACK("black", "Đen", 0xFF232026L),
}

enum class GlassStyle(val key: String, val label: String) {
    NONE("none", "Không"),
    ROUND_GLASSES("round_glasses", "Kính tròn"),
    SQUARE_GLASSES("square_glasses", "Kính vuông"),
    SUNGLASSES("sunglasses", "Kính râm"),
}

enum class HatStyle(val key: String, val label: String) {
    NONE("none", "Không"),
    CAP("cap", "Lưỡi trai"),
    BEANIE("beanie", "Mũ len"),
    RIBBON("ribbon", "Nơ tóc"),
    STRAW_HAT("straw_hat", "Mũ rơm"),
}

enum class AnimType(
    val key: String,
    val label: String,
    val defaultFps: Int,
    val isLifestyle: Boolean = false,
) {
    IDLE("idle", "Idle", 6),
    BLINK("blink", "Blink", 8),
    YAWN("yawn", "Yawn", 6),
    SLEEP("sleep", "Sleep", 6),
    WAKEUP("wakeup", "Wakeup", 8),
    HAPPY("happy", "Happy", 8),
    SAD("sad", "Sad", 5),
    TALK("talk", "Talk", 8),
    WALK("walk", "Walk", 8),
    JUMP("jump", "Jump", 10),
    CLIMB("climb", "Climb", 8),
    DRAGGED("dragged", "Dragged", 10),
    WORK("work", "Work", 6, isLifestyle = true),
    EAT("eat", "Eat", 6, isLifestyle = true),
    CHILL("chill", "PC Gaming", 10, isLifestyle = true),
    WATCH_MOVIE("watch_movie", "Watch Movie", 6, isLifestyle = true),
}

enum class PropStyle(
    val key: String,
    val label: String,
    val compatibleAnim: AnimType?,
) {
    NONE("none", "Không", null),
    DESK_LAPTOP("desk_laptop", "Bàn Laptop", AnimType.WORK),
    DESK_BOOK("desk_book", "Bàn Sách", AnimType.WORK),
    FOOD_BURGER("food_burger", "Burger", AnimType.EAT),
    DRINK_BOBA("drink_boba", "Trà sữa", AnimType.EAT),
    PC_GAMING("pc_gaming", "PC Gaming", AnimType.CHILL),
    CINEMA_SEAT("cinema_seat", "Ghế Rạp Phim", AnimType.WATCH_MOVIE),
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

enum class WardrobeTab(val label: String, val icon: String) {
    BODY_SKIN("Cơ thể & Da", "☺"),
    FACE("Khuôn mặt", "◕"),
    HAIR("Tóc", "✿"),
    TOPS("Áo", "👕"),
    BOTTOMS("Quần/Váy", "👖"),
    SHOES("Giày", "👟"),
    GLASSES("Kính", "👓"),
    HATS("Mũ", "🎩"),
    PROPS("Đạo cụ", "🎒"),
}

data class AtlasLayerSpec(
    val slot: LayerSlot,
    val packName: String,
    val entryKey: String,
)

data class ModularCharacterConfig(
    val bodyType: BodyType = BodyType.STANDARD,
    val gender: Gender = Gender.FEMALE,
    val skinTone: SkinTone = SkinTone.LIGHT,
    val faceType: FaceType = FaceType.ROUND,
    val shoeStyle: ShoeStyle = ShoeStyle.SNEAKERS,
    val bottomStyle: BottomStyle = BottomStyle.PLEATED_SKIRT,
    val topStyle: TopStyle = TopStyle.SHIRT,
    val hairStyle: HairStyle = HairStyle.BOB,
    val hairColor: HairColor = HairColor.BROWN,
    val glassStyle: GlassStyle = GlassStyle.NONE,
    val hatStyle: HatStyle = HatStyle.NONE,
    val propStyle: PropStyle = PropStyle.NONE,
) {
    /**
     * Resolves which 9th-layer prop (`09_props`) should render for the given animation.
     * Automatically activates matching props for `work`, `eat`, `chill`, and `watch_movie` states.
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
            else -> PropStyle.NONE
        }
    }

    /**
     * Ordered 9-layer Texture Atlas lookup specs from bottom (`01_body`) to top (`09_props`):
     * - 12 base animations route to `base_{chibi|standard|tall}`.
     * - 4 lifestyle animations (`work`, `eat`, `chill`, `watch_movie`) route to `lifestyle_{chibi|standard|tall}`.
     * - Layer 9 (`09_props`) routes to `props_all` with key `{body}/09_props/{prop}_{anim}`.
     */
    fun atlasLayerSpecs(anim: AnimType, propOverride: PropStyle? = null): List<AtlasLayerSpec> {
        val bodyKey = bodyType.key
        val charPack = if (anim.isLifestyle) "lifestyle_$bodyKey" else "base_$bodyKey"
        val a = anim.key
        val activeProp = resolveActiveProp(anim, propOverride)
        return buildList {
            add(AtlasLayerSpec(LayerSlot.BODY, charPack, "01_body/${gender.key}_${skinTone.key}_$a"))
            add(AtlasLayerSpec(LayerSlot.FACE, charPack, "02_face/${faceType.key}_${skinTone.key}_$a"))
            add(AtlasLayerSpec(LayerSlot.SHOES, charPack, "03_shoes/${shoeStyle.key}_$a"))
            add(AtlasLayerSpec(LayerSlot.BOTTOMS, charPack, "04_bottoms/${bottomStyle.key}_$a"))
            add(AtlasLayerSpec(LayerSlot.TOPS, charPack, "05_tops/${topStyle.key}_$a"))
            add(AtlasLayerSpec(LayerSlot.HAIR, charPack, "06_hair/${hairStyle.key}_${hairColor.key}_$a"))
            if (glassStyle != GlassStyle.NONE) {
                add(AtlasLayerSpec(LayerSlot.GLASSES, charPack, "07_glasses/${glassStyle.key}_$a"))
            }
            if (hatStyle != HatStyle.NONE) {
                add(AtlasLayerSpec(LayerSlot.HATS, charPack, "08_hats/${hatStyle.key}_$a"))
            }
            if (activeProp != PropStyle.NONE) {
                add(AtlasLayerSpec(LayerSlot.PROPS, PROPS_ATLAS_PACK, "$bodyKey/09_props/${activeProp.key}_$a"))
            }
        }
    }

    fun toJsonString(): String = JSONObject().apply {
        put("bodyType", bodyType.key)
        put("gender", gender.key)
        put("skinTone", skinTone.key)
        put("faceType", faceType.key)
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

        fun fromJsonString(raw: String?): ModularCharacterConfig {
            if (raw.isNullOrBlank()) return ModularCharacterConfig()
            return try {
                val obj = JSONObject(raw)
                ModularCharacterConfig(
                    bodyType = BodyType.entries.firstOrNull { it.key == obj.optString("bodyType") } ?: BodyType.STANDARD,
                    gender = Gender.entries.firstOrNull { it.key == obj.optString("gender") } ?: Gender.FEMALE,
                    skinTone = SkinTone.entries.firstOrNull { it.key == obj.optString("skinTone") } ?: SkinTone.LIGHT,
                    faceType = FaceType.entries.firstOrNull { it.key == obj.optString("faceType") } ?: FaceType.ROUND,
                    shoeStyle = ShoeStyle.entries.firstOrNull { it.key == obj.optString("shoeStyle") } ?: ShoeStyle.SNEAKERS,
                    bottomStyle = BottomStyle.entries.firstOrNull { it.key == obj.optString("bottomStyle") } ?: BottomStyle.PLEATED_SKIRT,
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
    val frameWidth: Int get() = if (frames > 0) (w / frames).coerceAtLeast(1) else 48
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
    val frameWidth: Int = 48,
    val frameHeight: Int = 48,
)

data class ModularRenderBundle(
    val layers: List<AtlasLayerDrawable>,
    val frameCount: Int,
    val frameWidth: Int,
    val frameHeight: Int,
    val isModularMode: Boolean = true,
)
