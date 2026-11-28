package com.vpet.mobile.model

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONObject

enum class BodyType(val key: String, val label: String) {
    CHIBI("chibi", "Chibi"),
    STANDARD("standard", "Chuẩn"),
    TALL("tall", "Cao"),
}

enum class Gender(val key: String, val label: String, val symbol: String) {
    FEMALE("female", "Nữ", "♀"),
    MALE("male", "Nam", "♂"),
}

enum class HairStyle(val key: String, val label: String) {
    SHORT("short", "Tóc Ngắn"),
    MEDIUM("medium", "Tóc Vừa"),
    LONG("long", "Tóc Dài"),
}

enum class SkinTone(val key: String, val label: String, val swatchColor: Long) {
    LIGHT("light", "Sáng", 0xFFFFE2D1L),
    TAN("tan", "Ngăm", 0xFFB57C58L),
    DARK("dark", "Nâu", 0xFF634133L),
}

/**
 * Internal animations used by the Ambient Preview Behavior (`idle`, `blink`, `happy`, `talk`)
 * plus remaining `vper` animation keys for completeness.
 */
enum class AnimType(val key: String, val label: String) {
    IDLE("idle", "Idle"),
    BLINK("blink", "Blink"),
    HAPPY("happy", "Happy"),
    TALK("talk", "Talk"),
    WALK("walk", "Walk"),
    JUMP("jump", "Jump"),
    SAD("sad", "Sad"),
    SLEEP("sleep", "Sleep"),
    CLIMB("climb", "Climb"),
}

/**
 * Default selection matches an asset guaranteed to exist in `vper/`:
 * `standard_female_long_light_idle.png`.
 */
data class CharacterConfig(
    val bodyType: BodyType = BodyType.STANDARD,
    val gender: Gender = Gender.FEMALE,
    val hairStyle: HairStyle = HairStyle.LONG,
    val skinTone: SkinTone = SkinTone.LIGHT,
    val animType: AnimType = AnimType.IDLE,
) {
    fun spritesheetFileName(overrideAnim: AnimType = animType): String =
        "${bodyType.key}_${gender.key}_${hairStyle.key}_${skinTone.key}_${overrideAnim.key}.png"

    fun baseKey(): String =
        "${bodyType.key}_${gender.key}_${hairStyle.key}_${skinTone.key}"

    fun toJsonString(characterName: String): String {
        val cleanName = characterName.trim().ifEmpty { "VPet Hero" }
        val json = JSONObject().apply {
            put("character_name", cleanName)
            put("body_type", bodyType.key)
            put("gender", gender.key)
            put("hair_style", hairStyle.key)
            put("skin_tone", skinTone.key)
            put("default_spritesheet", spritesheetFileName(AnimType.IDLE))
        }
        return json.toString(2)
    }
}

class SpriteSheetFrames(
    val fileName: String,
    val bitmaps: List<Bitmap>,
    val rawPngBytes: ByteArray,
    val frameWidth: Int,
    val frameHeight: Int,
) {
    val imageBitmaps: List<ImageBitmap> = bitmaps.map { it.asImageBitmap() }
    val frameCount: Int get() = bitmaps.size

    fun recycle() {
        bitmaps.forEach { bmp ->
            if (!bmp.isRecycled) {
                bmp.recycle()
            }
        }
    }
}

sealed interface SpriteLoadState {
    data object Loading : SpriteLoadState
    data class Ready(val sheet: SpriteSheetFrames, val activeAnim: AnimType) : SpriteLoadState
    data class Missing(val fileName: String) : SpriteLoadState
    data class Error(val message: String) : SpriteLoadState
}
