package com.vpet.mobile

import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.BodyType
import com.vpet.mobile.model.BottomStyle
import com.vpet.mobile.model.FaceType
import com.vpet.mobile.model.Gender
import com.vpet.mobile.model.GlassStyle
import com.vpet.mobile.model.HairColor
import com.vpet.mobile.model.HairStyle
import com.vpet.mobile.model.HatStyle
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.PropStyle
import com.vpet.mobile.model.ShoeStyle
import com.vpet.mobile.model.SkinTone
import com.vpet.mobile.model.TopStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class CharacterConfigTest {
    @Test
    fun modularLayerPathsFollow8LayerOrder() {
        val cfg = ModularCharacterConfig(
            bodyType = BodyType.STANDARD,
            gender = Gender.FEMALE,
            skinTone = SkinTone.LIGHT,
            faceType = FaceType.ROUND,
            shoeStyle = ShoeStyle.SNEAKERS,
            bottomStyle = BottomStyle.PLEATED_SKIRT,
            topStyle = TopStyle.HOODIE,
            hairStyle = HairStyle.TWINTAILS,
            hairColor = HairColor.BROWN,
            glassStyle = GlassStyle.ROUND_GLASSES,
            hatStyle = HatStyle.STRAW_HAT,
        )

        val paths = cfg.modularLayerPaths(AnimType.SLEEP)
        assertEquals(8, paths.size)
        assertEquals("modular/standard/01_body/female_light_sleep.png", paths[0])
        assertEquals("modular/standard/02_face/round_light_sleep.png", paths[1])
        assertEquals("modular/standard/03_shoes/sneakers_sleep.png", paths[2])
        assertEquals("modular/standard/04_bottoms/pleated_skirt_sleep.png", paths[3])
        assertEquals("modular/standard/05_tops/hoodie_sleep.png", paths[4])
        assertEquals("modular/standard/06_hair/twintails_brown_sleep.png", paths[5])
        assertEquals("modular/standard/07_glasses/round_glasses_sleep.png", paths[6])
        assertEquals("modular/standard/08_hats/straw_hat_sleep.png", paths[7])
    }

    @Test
    fun allThreeBodyTypesResolvePureModularPaths() {
        for (body in BodyType.entries) {
            val cfg = ModularCharacterConfig(
                bodyType = body,
                glassStyle = GlassStyle.SUNGLASSES,
                hatStyle = HatStyle.CAP,
            )
            for (anim in AnimType.entries) {
                val paths = cfg.modularLayerPaths(anim)
                val expectedSize = when (anim) {
                    AnimType.WORK, AnimType.EAT, AnimType.CHILL -> 9
                    else -> 8
                }
                assertEquals(expectedSize, paths.size)
                assertEquals(true, paths.all { it.startsWith("modular/${body.key}/") })
            }
        }
    }

    @Test
    fun ninthPropLayerActivatesForWorkEatChill() {
        val cfg = ModularCharacterConfig(
            bodyType = BodyType.CHIBI,
            glassStyle = GlassStyle.ROUND_GLASSES,
            hatStyle = HatStyle.CAP,
        )
        assertEquals(
            "modular/chibi/09_props/desk_laptop_work.png",
            cfg.modularLayerPaths(AnimType.WORK).last(),
        )
        assertEquals(
            "modular/chibi/09_props/drink_boba_eat.png",
            cfg.modularLayerPaths(AnimType.EAT, propOverride = PropStyle.DRINK_BOBA).last(),
        )
        assertEquals(
            "modular/chibi/09_props/game_console_chill.png",
            cfg.modularLayerPaths(AnimType.CHILL).last(),
        )
    }

    @Test
    fun optionalAccessoriesOmittedWhenNone() {
        val cfg = ModularCharacterConfig(
            glassStyle = GlassStyle.NONE,
            hatStyle = HatStyle.NONE,
        )
        assertEquals(6, cfg.modularLayerPaths(AnimType.IDLE).size)
    }

    @Test
    fun legacyConfigJsonDeserializesSafely() {
        val legacyJson = """{"bodyType":"chibi","gender":"male","skinTone":"tan"}"""
        val parsed = ModularCharacterConfig.fromJsonString(legacyJson)
        assertEquals(BodyType.CHIBI, parsed.bodyType)
        assertEquals(Gender.MALE, parsed.gender)
        assertEquals(SkinTone.TAN, parsed.skinTone)
        assertEquals(PropStyle.NONE, parsed.propStyle)
    }
}
