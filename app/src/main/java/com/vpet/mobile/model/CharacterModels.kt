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
    SHORT("short", "Ngắn"),
    MEDIUM("medium", "Vừa"),
    LONG("long", "Dài"),
}

enum class SkinTone(val key: String, val label: String, val swatchColor: Long) {
    LIGHT("light", "Sáng", 0xFFFFE2D1L),
    TAN("tan", "Ngăm", 0xFFB57C58L),
    DARK("dark", "Nâu", 0xFF634133L),
}

enum class AnimType(val key: String, val label: String) {
    IDLE("idle", "Idle"),
    WALK("walk", "Walk"),
    JUMP("jump", "Jump"),
    TALK("talk", "Talk"),
    HAPPY("happy", "Happy"),
    SAD("sad", "Sad"),
    SLEEP("sleep", "Sleep"),
    BLINK("blink", "Blink"),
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
    fun spritesheetFileName(): String =
        "${bodyType.key}_${gender.key}_${hairStyle.key}_${skinTone.key}_${animType.key}.png"

    fun baseKey(): String =
        "${bodyType.key}_${gender.key}_${hairStyle.key}_${skinTone.key}"

    fun toJsonString(fps: Int): String {
        val json = JSONObject().apply {
            put("body_type", bodyType.key)
            put("gender", gender.key)
            put("hair_style", hairStyle.key)
            put("skin_tone", skinTone.key)
            put("anim_name", animType.key)
            put("fps", fps)
            put("spritesheet_file", spritesheetFileName())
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
    data class Ready(val sheet: SpriteSheetFrames) : SpriteLoadState
    data class Missing(val fileName: String) : SpriteLoadState
    data class Error(val message: String) : SpriteLoadState
}
