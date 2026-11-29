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
import com.vpet.mobile.model.LayerSlot
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.PropStyle
import com.vpet.mobile.model.ShoeStyle
import com.vpet.mobile.model.SkinTone
import com.vpet.mobile.model.TopStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CharacterConfigTest {
    @Test
    fun baseAtlasSpecsFollow8LayerOrder() {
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

        val specs = cfg.atlasLayerSpecs(AnimType.SLEEP)
        assertEquals(8, specs.size)
        assertTrue(specs.all { it.packName == "base_standard" })
        assertEquals("01_body/female_light_sleep", specs[0].entryKey)
        assertEquals("02_face/round_light_sleep", specs[1].entryKey)
        assertEquals("03_shoes/sneakers_sleep", specs[2].entryKey)
        assertEquals("04_bottoms/pleated_skirt_sleep", specs[3].entryKey)
        assertEquals("05_tops/hoodie_sleep", specs[4].entryKey)
        assertEquals("06_hair/twintails_brown_sleep", specs[5].entryKey)
        assertEquals("07_glasses/round_glasses_sleep", specs[6].entryKey)
        assertEquals("08_hats/straw_hat_sleep", specs[7].entryKey)
    }

    @Test
    fun allThreeBodyTypesRouteToBaseLifestyleAndPropsAtlases() {
        for (body in BodyType.entries) {
            val cfg = ModularCharacterConfig(
                bodyType = body,
                glassStyle = GlassStyle.SUNGLASSES,
                hatStyle = HatStyle.CAP,
            )
            for (anim in AnimType.entries) {
                val specs = cfg.atlasLayerSpecs(anim)
                val expectedSize = if (anim.isLifestyle) 9 else 8
                assertEquals(expectedSize, specs.size)

                val expectedCharPack = if (anim.isLifestyle) "lifestyle_${body.key}" else "base_${body.key}"
                val charLayers = specs.filter { it.slot != LayerSlot.PROPS }
                assertTrue(charLayers.all { it.packName == expectedCharPack })

                if (anim.isLifestyle) {
                    val propLayer = specs.last()
                    assertEquals(LayerSlot.PROPS, propLayer.slot)
                    assertEquals("props_all", propLayer.packName)
                    assertTrue(propLayer.entryKey.startsWith("${body.key}/09_props/"))
                }
            }
        }
    }

    @Test
    fun allSixteenAnimationsHaveExpectedFpsAndLifestyleRouting() {
        assertEquals(16, AnimType.entries.size)
        assertEquals(10, AnimType.CHILL.defaultFps)
        assertEquals(6, AnimType.WATCH_MOVIE.defaultFps)
        assertTrue(AnimType.CHILL.isLifestyle)
        assertTrue(AnimType.WATCH_MOVIE.isLifestyle)
    }

    @Test
    fun ninthPropLayerResolvesExactKeysInPropsAll() {
        val cfg = ModularCharacterConfig(
            bodyType = BodyType.CHIBI,
            glassStyle = GlassStyle.ROUND_GLASSES,
            hatStyle = HatStyle.CAP,
        )
        assertEquals(
            "chibi/09_props/desk_laptop_work",
            cfg.atlasLayerSpecs(AnimType.WORK).last().entryKey,
        )
        assertEquals(
            "chibi/09_props/drink_boba_eat",
            cfg.atlasLayerSpecs(AnimType.EAT, propOverride = PropStyle.DRINK_BOBA).last().entryKey,
        )
        assertEquals(
            "chibi/09_props/pc_gaming_chill",
            cfg.atlasLayerSpecs(AnimType.CHILL).last().entryKey,
        )
        assertEquals(
            "chibi/09_props/cinema_seat_watch_movie",
            cfg.atlasLayerSpecs(AnimType.WATCH_MOVIE).last().entryKey,
        )
    }

    @Test
    fun optionalAccessoriesOmittedWhenNone() {
        val cfg = ModularCharacterConfig(
            glassStyle = GlassStyle.NONE,
            hatStyle = HatStyle.NONE,
        )
        assertEquals(6, cfg.atlasLayerSpecs(AnimType.IDLE).size)
    }

    @Test
    fun allGeneratedAtlasKeysExistInDistJsonAssets() {
        val distDir = File("src/main/assets/dist")
        assertTrue("Expected assets/dist directory at ${distDir.absolutePath}", distDir.isDirectory)

        val jsonCache = mutableMapOf<String, String>()
        fun packJson(packName: String): String =
            jsonCache.getOrPut(packName) { File(distDir, "$packName.json").readText() }

        for (body in BodyType.entries) {
            val cfg = ModularCharacterConfig(
                bodyType = body,
                glassStyle = GlassStyle.ROUND_GLASSES,
                hatStyle = HatStyle.STRAW_HAT,
            )
            for (anim in AnimType.entries) {
                for (spec in cfg.atlasLayerSpecs(anim)) {
                    val raw = packJson(spec.packName)
                    assertTrue(
                        "Missing key '${spec.entryKey}' in ${spec.packName}.json",
                        raw.contains("\"${spec.entryKey}\":"),
                    )
                }
            }
        }
    }
}
