package com.vpet.mobile

import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.BodyType
import com.vpet.mobile.model.BottomStyle
import com.vpet.mobile.model.EyeColor
import com.vpet.mobile.model.FaceType
import com.vpet.mobile.model.FacialDetail
import com.vpet.mobile.model.GameSaveData
import com.vpet.mobile.model.Gender
import com.vpet.mobile.model.GlassStyle
import com.vpet.mobile.model.HairColor
import com.vpet.mobile.model.HairStyle
import com.vpet.mobile.model.HatStyle
import com.vpet.mobile.model.LayerSlot
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.PetNote
import com.vpet.mobile.model.PropStyle
import com.vpet.mobile.model.ShopCatalog
import com.vpet.mobile.model.ShoeStyle
import com.vpet.mobile.model.SkinTone
import com.vpet.mobile.model.TopStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CharacterConfigTest {

    @Test
    fun starterStateHas500CoinsDefaultStatsAndLockedSpecialOutfits() {
        val save = GameSaveData()
        assertEquals(500, save.coins)
        assertEquals(85, save.stats.energy)
        assertEquals(80, save.stats.hunger)
        assertEquals(85, save.stats.mood)
        assertEquals(100, save.stats.health)
        assertTrue(save.isTopUnlocked(TopStyle.SHIRT))
        assertTrue(save.isBottomUnlocked(BottomStyle.JEANS))
        assertTrue(save.isHatUnlocked(HatStyle.NONE))
        assertFalse(save.isTopUnlocked(TopStyle.AO_DAI_TRANG))
        assertFalse(save.isHatUnlocked(HatStyle.NON_LA))
        assertEquals(16, ShopCatalog.foodItems.size)
        assertEquals(16, ShopCatalog.drinkItems.size)
        assertEquals(16, ShopCatalog.medicineItems.size)
        assertEquals(48, ShopCatalog.allConsumables.size)
        assertEquals(16, ShopCatalog.outfitsAndHats.size)
        assertEquals(8, ShopCatalog.blankets.size)
        assertEquals(GameSaveData.DEFAULT_BLANKET_ID, save.equippedBlanketId)
        assertTrue(save.isBlanketOwned(GameSaveData.DEFAULT_BLANKET_ID))
        assertFalse(save.isBlanketOwned("blanket_puffy_con_cong"))
    }

    @Test
    fun allTwentyFourAnimationsHaveExpectedFpsAndLifestyleRouting() {
        assertEquals(24, AnimType.entries.size)
        assertEquals(4, AnimType.IDLE.defaultFps)
        assertEquals(2, AnimType.SLEEP.defaultFps)
        assertEquals(10, AnimType.CHILL.defaultFps)
        assertEquals(6, AnimType.WATCH_MOVIE.defaultFps)
        assertEquals(6, AnimType.HEAL.defaultFps)
        assertEquals(12, AnimType.THROWN.defaultFps)
        assertEquals(8, AnimType.LAND_MATTRESS.defaultFps)
        assertEquals(5, AnimType.READ_BOOK.defaultFps)
        assertEquals(6, AnimType.STUDY.defaultFps)
        assertEquals(12, AnimType.RESIST_DISMISS.defaultFps)
        assertEquals(6, AnimType.DISMISS_LONELY.defaultFps)
        assertEquals(6, AnimType.DISMISS_HAPPY.defaultFps)
        assertEquals(8, AnimType.TALK.defaultFps)
        assertEquals(10, AnimType.WALK.defaultFps)
        assertTrue(AnimType.READ_BOOK.isLifestyle)
        assertTrue(AnimType.STUDY.isLifestyle)
        assertTrue(AnimType.RESIST_DISMISS.isLifestyle)
        assertTrue(AnimType.DISMISS_LONELY.isLifestyle)
        assertTrue(AnimType.DISMISS_HAPPY.isLifestyle)
    }

    @Test
    fun baseAtlasSpecsFollow8LayerOrder() {
        val cfg = ModularCharacterConfig(
            bodyType = BodyType.STANDARD,
            gender = Gender.FEMALE,
            skinTone = SkinTone.WARM_IVORY,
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
        assertEquals("08_hats/straw_hat_sleep", specs[7].entryKey)
    }

    @Test
    fun vnOutfitsAndConsumablesRouteToDedicatedAtlases() {
        val cfg = ModularCharacterConfig(
            bodyType = BodyType.CHIBI,
            topStyle = TopStyle.AO_DAI_TRANG,
            bottomStyle = BottomStyle.AO_DAI_TRANG,
            hatStyle = HatStyle.NON_LA,
        )

        val healSpecs = cfg.atlasLayerSpecs(AnimType.HEAL, customVnPropId = "med_dau_gio_xanh")
        assertEquals("vn_outfits_96_chibi", healSpecs.first { it.slot == LayerSlot.TOPS }.packName)
        assertEquals("vn_outfits_96_chibi", healSpecs.first { it.slot == LayerSlot.BOTTOMS }.packName)
        assertEquals("vn_outfits_96_chibi", healSpecs.first { it.slot == LayerSlot.HATS }.packName)
        val propLayer = healSpecs.last()
        assertEquals(LayerSlot.PROPS, propLayer.slot)
        assertEquals("vn_props_96", propLayer.packName)
        assertEquals("chibi/09_props/med_dau_gio_xanh_heal", propLayer.entryKey)
    }

    @Test
    fun ninthPropLayerResolvesExactKeysInPropsAll() {
        val cfg = ModularCharacterConfig(bodyType = BodyType.CHIBI)
        assertEquals("chibi/09_props/desk_laptop_work", cfg.atlasLayerSpecs(AnimType.WORK).last().entryKey)
        assertEquals("chibi/09_props/pc_gaming_chill", cfg.atlasLayerSpecs(AnimType.CHILL).last().entryKey)
        assertEquals("chibi/09_props/cinema_seat_watch_movie", cfg.atlasLayerSpecs(AnimType.WATCH_MOVIE).last().entryKey)
        assertEquals("chibi/09_props/wind_trail_thrown", cfg.atlasLayerSpecs(AnimType.THROWN).last().entryKey)
        assertEquals("chibi/09_props/crash_mattress_land", cfg.atlasLayerSpecs(AnimType.LAND_MATTRESS).last().entryKey)
        assertEquals("chibi/09_props/book_read", cfg.atlasLayerSpecs(AnimType.READ_BOOK).last().entryKey)
        assertEquals("chibi/09_props/desk_study", cfg.atlasLayerSpecs(AnimType.STUDY).last().entryKey)
        assertEquals("chibi/09_props/panic_sweat_resist", cfg.atlasLayerSpecs(AnimType.RESIST_DISMISS).last().entryKey)
        assertEquals("chibi/09_props/door_lonely_dismiss", cfg.atlasLayerSpecs(AnimType.DISMISS_LONELY).last().entryKey)
        assertEquals("chibi/09_props/door_happy_dismiss", cfg.atlasLayerSpecs(AnimType.DISMISS_HAPPY).last().entryKey)
        assertEquals("chibi/09_props/speech_spark_talk", cfg.atlasLayerSpecs(AnimType.TALK).last().entryKey)
        assertEquals("chibi/09_props/dust_step_walk", cfg.atlasLayerSpecs(AnimType.WALK).last().entryKey)

        val sleepWithBlanket = cfg.atlasLayerSpecs(AnimType.SLEEP, equippedBlanketId = "blanket_puffy_con_cong").last()
        assertEquals(ModularCharacterConfig.VN_BLANKETS_ATLAS_PACK, sleepWithBlanket.packName)
        assertEquals("blanket_puffy_con_cong_sleep", sleepWithBlanket.entryKey)

        val wakeupWithBlanket = cfg.atlasLayerSpecs(AnimType.WAKEUP, equippedBlanketId = "blanket_thin_cotton").last()
        assertEquals(ModularCharacterConfig.VN_BLANKETS_ATLAS_PACK, wakeupWithBlanket.packName)
        assertEquals("blanket_thin_cotton_wakeup", wakeupWithBlanket.entryKey)
    }

    @Test
    fun petNotesJsonRoundTripAndTruncationSafeDefaults() {
        val longText = "A".repeat(200)
        val notes = listOf(
            PetNote(
                id = "n1",
                content = longText,
                remindAtMillis = 1_700_000_000_000L,
                isUrgent = true,
                isCompleted = false,
                createdAtMillis = 1_699_999_000_000L,
            ),
            PetNote(
                id = "n2",
                content = "Drink water",
                remindAtMillis = null,
                isUrgent = false,
                isCompleted = true,
                createdAtMillis = 1_699_999_500_000L,
            ),
        )
        val encoded = PetNote.listToJsonString(notes)
        val decoded = PetNote.listFromJsonString(encoded)
        assertEquals(2, decoded.size)
        assertEquals("n1", decoded[0].id)
        assertEquals(PetNote.MAX_CONTENT_LENGTH, decoded[0].content.length)
        assertEquals(1_700_000_000_000L, decoded[0].remindAtMillis)
        assertTrue(decoded[0].isUrgent)
        assertFalse(decoded[0].isCompleted)
        assertEquals("n2", decoded[1].id)
        assertEquals("Drink water", decoded[1].content)
        assertEquals(null, decoded[1].remindAtMillis)
        assertTrue(decoded[1].isCompleted)
        assertTrue(PetNote.listFromJsonString(null).isEmpty())
        assertTrue(PetNote.listFromJsonString("invalid-json").isEmpty())
    }

    @Test
    fun expandedCustomizationAndUiIconsPackAreComplete() {
        assertEquals(6, BodyType.entries.size)
        assertEquals(6, SkinTone.entries.size)
        assertEquals(4, FaceType.entries.size)
        assertEquals(6, EyeColor.entries.size)
        assertEquals(6, FacialDetail.entries.size)
        assertEquals(10, HairStyle.entries.size)
        assertEquals(6, HairColor.entries.size)
        assertEquals(10, PetNote.REMINDER_FEE_COINS)
        assertEquals(15, PetNote.FREEZE_FEE_COINS)

        // Legacy JSON keys still deserialize cleanly
        val legacyCfg = ModularCharacterConfig.fromJsonString(
            """{"bodyType":"standard","skinTone":"light","faceType":"soft","hairStyle":"bob"}""",
        )
        assertEquals(SkinTone.WARM_IVORY, legacyCfg.skinTone)
        assertEquals(FaceType.GENTLE, legacyCfg.faceType)

        // Standalone ui_icons pack contains all 33 required icon entries
        val uiIconsDir = File("src/main/assets/ui_icons")
        assertTrue("Expected assets/ui_icons directory", uiIconsDir.isDirectory)
        val uiJson = File(uiIconsDir, "ui_icons.json").readText()
        val requiredIcons = listOf(
            "ic_tab_stats", "ic_tab_play", "ic_tab_shop", "ic_tab_bag", "ic_tab_notes",
            "ic_stat_hunger", "ic_stat_energy", "ic_stat_mood", "ic_stat_health", "ic_coin",
            "ic_act_work", "ic_act_study", "ic_act_read", "ic_act_gaming", "ic_act_movie", "ic_act_sleep", "ic_act_chat",
            "ic_cat_wardrobe", "ic_cat_body", "ic_cat_hair", "ic_cat_face", "ic_cat_outfit",
            "ic_cat_hat", "ic_cat_blanket", "ic_cat_food", "ic_cat_drink", "ic_cat_med",
            "ic_gender_female", "ic_gender_male", "ic_summon", "ic_bell_reminder", "ic_check_done", "ic_close_x",
        )
        for (icon in requiredIcons) {
            assertTrue("Missing UI icon '$icon' in ui_icons.json", uiJson.contains("\"$icon\""))
        }
    }

    @Test
    fun allGeneratedAtlasKeysExistInDistJsonAssets() {
        val distDir = File("src/main/assets/dist")
        assertTrue("Expected assets/dist directory at ${distDir.absolutePath}", distDir.isDirectory)

        val jsonCache = mutableMapOf<String, String>()
        fun packJson(packName: String): String =
            jsonCache.getOrPut(packName) { File(distDir, "$packName.json").readText() }

        for (body in BodyType.entries) {
            val baseCfg = ModularCharacterConfig(
                bodyType = body,
                glassStyle = GlassStyle.ROUND_GLASSES,
                hatStyle = HatStyle.STRAW_HAT,
            )
            val vnCfg = ModularCharacterConfig(
                bodyType = body,
                topStyle = TopStyle.AO_DAI_DO_TET,
                bottomStyle = BottomStyle.AO_DAI_DO_TET,
                hatStyle = HatStyle.NON_LA,
            )
            for (anim in AnimType.entries) {
                for (cfg in listOf(baseCfg, vnCfg)) {
                    for (spec in cfg.atlasLayerSpecs(anim)) {
                        val raw = packJson(spec.packName)
                        val directHit = raw.contains("\"${spec.entryKey}\":")
                        val fallbackKey = when (anim) {
                            AnimType.THROWN, AnimType.RESIST_DISMISS -> spec.entryKey.replace("_${anim.key}", "_dragged")
                            AnimType.LAND_MATTRESS -> spec.entryKey.replace("_land_mattress", "_jump")
                            AnimType.READ_BOOK, AnimType.STUDY -> spec.entryKey.replace("_${anim.key}", "_work")
                            AnimType.DISMISS_LONELY -> spec.entryKey.replace("_dismiss_lonely", "_sad")
                            AnimType.DISMISS_HAPPY -> spec.entryKey.replace("_dismiss_happy", "_happy")
                            else -> spec.entryKey
                        }
                        assertTrue(
                            "Missing key '${spec.entryKey}' (or fallback '$fallbackKey') in ${spec.packName}.json",
                            directHit || raw.contains("\"$fallbackKey\":"),
                        )
                    }
                }
            }
            val vnPropsJson = packJson(ModularCharacterConfig.VN_PROPS_ATLAS_PACK)
            for (item in ShopCatalog.allConsumables) {
                val animKey = "${body.propBodyKey}/09_props/${item.id}_${item.animType.key}"
                assertTrue("Missing VN prop key '$animKey'", vnPropsJson.contains("\"$animKey\":"))
                assertTrue("Missing VN thumb key '${item.thumbEntryKey}'", vnPropsJson.contains("\"${item.thumbEntryKey}\":"))
            }
        }

        val blanketsJson = packJson(ModularCharacterConfig.VN_BLANKETS_ATLAS_PACK)
        for (blanket in ShopCatalog.blankets) {
            assertTrue("Missing blanket sleep key '${blanket.id}_sleep'", blanketsJson.contains("\"${blanket.id}_sleep\":"))
            assertTrue("Missing blanket wakeup key '${blanket.id}_wakeup'", blanketsJson.contains("\"${blanket.id}_wakeup\":"))
            assertTrue("Missing blanket icon key '${blanket.thumbEntryKey}'", blanketsJson.contains("\"${blanket.thumbEntryKey}\":"))
        }
    }
}
