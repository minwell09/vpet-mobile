package com.vpet.mobile

import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.FaceType
import com.vpet.mobile.model.GameSaveData
import com.vpet.mobile.model.MainSectionTab
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.PetActivity
import com.vpet.mobile.model.PetNote
import com.vpet.mobile.model.ShopCatalog
import com.vpet.mobile.model.ShopSubTab
import com.vpet.mobile.model.SkinTone
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CharacterConfigTest {

    @Test
    fun starterStateAndConsumableCatalogAreValid() {
        val save = GameSaveData()
        assertEquals(500, save.coins)
        assertEquals(85, save.stats.energy)
        assertEquals(80, save.stats.hunger)
        assertEquals(85, save.stats.mood)
        assertEquals(100, save.stats.health)
        assertEquals(16, ShopCatalog.foodItems.size)
        assertEquals(16, ShopCatalog.drinkItems.size)
        assertEquals(16, ShopCatalog.medicineItems.size)
        assertEquals(48, ShopCatalog.allConsumables.size)
    }

    @Test
    fun characterCustomizationTabsAreTemporarilyDisabled() {
        assertEquals(
            listOf(MainSectionTab.INTERACT, MainSectionTab.ANIMATIONS, MainSectionTab.SHOP),
            MainSectionTab.entries,
        )
        assertEquals(
            listOf(ShopSubTab.FOOD, ShopSubTab.DRINKS, ShopSubTab.MEDICINE),
            ShopSubTab.activeTabs,
        )
        assertTrue(ShopSubTab.OUTFITS.isCustomization)
        assertTrue(ShopSubTab.BLANKETS.isCustomization)
    }

    @Test
    fun allThirteenCatgirlAnimationsMatchManifestAndFiles() {
        assertEquals(16, AnimType.entries.size)
        assertEquals(6, AnimType.SWIM.loopStartFrame)
        assertEquals(24, AnimType.DRAG.frameCount)
        assertEquals(24, AnimType.JUMP.frameCount)
        assertEquals(24, AnimType.WAVE.frameCount)
        assertEquals(32, AnimType.CRY.frameCount)
        assertEquals(32, AnimType.DANCE.frameCount)

        // Old modular dist folder must be removed
        assertFalse("Old assets/dist directory should be removed", File("src/main/assets/dist").exists())

        val catgirlDir = File("src/main/assets/catgirl")
        assertTrue("Expected assets/catgirl directory", catgirlDir.isDirectory)

        val manifestFile = File(catgirlDir, "manifest.json")
        assertTrue("Expected assets/catgirl/manifest.json", manifestFile.isFile)
        val manifestJson = JSONObject(manifestFile.readText())
        val assetsArr = manifestJson.getJSONArray("assets")
        assertEquals(16, assetsArr.length())

        val manifestByAnim = mutableMapOf<String, JSONObject>()
        for (i in 0 until assetsArr.length()) {
            val obj = assetsArr.getJSONObject(i)
            manifestByAnim[obj.getString("animation")] = obj
        }

        for (anim in AnimType.entries) {
            val meta = manifestByAnim[anim.key]
            assertTrue("Missing animation '${anim.key}' in catgirl/manifest.json", meta != null)
            assertEquals(anim.defaultFps, meta!!.getInt("fps"))
            assertEquals(anim.frameCount, meta.getInt("frame_count"))
            assertEquals(anim.sheetRelativePath, meta.getString("spritesheet"))
            val sheetFile = File(catgirlDir, anim.sheetRelativePath)
            assertTrue("Missing spritesheet file ${sheetFile.path}", sheetFile.isFile)
        }

        // Cafe background exists
        assertTrue(
            "Missing cafe backdrop PNG",
            File(catgirlDir, "exports/bg_cafe_360x800.png").isFile,
        )

        // Every PetActivity maps to a valid AnimType
        assertEquals(8, PetActivity.entries.size)
        assertTrue(PetActivity.entries.all { it.anim in AnimType.entries })
    }

    @Test
    fun legacyDataStoreJsonDeserializesSafelyForInPlaceUpgrade() {
        val legacyCfg = ModularCharacterConfig.fromJsonString(
            """{"bodyType":"standard","skinTone":"light","faceType":"soft","hairStyle":"bob","propStyle":"game_console"}""",
        )
        assertEquals(SkinTone.WARM_IVORY, legacyCfg.skinTone)
        assertEquals(FaceType.GENTLE, legacyCfg.faceType)

        val legacySave = GameSaveData.fromJsonString(
            """{"coins":320,"energy":70,"hunger":65,"mood":80,"health":95,"unlockedIds":["outfit:ao_dai_trang"]}""",
        )
        assertEquals(320, legacySave.coins)
        assertEquals(70, legacySave.stats.energy)
    }

    @Test
    fun petNotesJsonRoundTripAndUiIconsPackAreIntact() {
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
        assertEquals(PetNote.MAX_CONTENT_LENGTH, decoded[0].content.length)
        assertEquals("Drink water", decoded[1].content)
        assertTrue(PetNote.listFromJsonString(null).isEmpty())
        assertTrue(PetNote.listFromJsonString("invalid-json").isEmpty())

        val uiIconsDir = File("src/main/assets/ui_icons")
        assertTrue("Expected assets/ui_icons directory", uiIconsDir.isDirectory)
        val uiJson = File(uiIconsDir, "ui_icons.json").readText()
        val requiredIcons = listOf(
            "ic_tab_stats", "ic_tab_play", "ic_tab_shop", "ic_tab_bag", "ic_tab_notes",
            "ic_stat_hunger", "ic_stat_energy", "ic_stat_mood", "ic_stat_health", "ic_coin",
            "ic_act_work", "ic_act_study", "ic_act_read", "ic_act_gaming", "ic_act_movie", "ic_act_sleep", "ic_act_chat",
            "ic_cat_food", "ic_cat_drink", "ic_cat_med",
            "ic_summon", "ic_bell_reminder", "ic_check_done", "ic_close_x",
        )
        for (icon in requiredIcons) {
            assertTrue("Missing UI icon '$icon' in ui_icons.json", uiJson.contains("\"$icon\""))
        }
    }
}
