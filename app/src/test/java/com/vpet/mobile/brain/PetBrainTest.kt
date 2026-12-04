package com.vpet.mobile.brain

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PetBrainTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun loadBrainJson(): String {
        val assetFile = File("src/main/assets/brain_data.json")
        assertTrue("Expected brain_data.json at ${assetFile.absolutePath}", assetFile.isFile)
        return assetFile.readText(Charsets.UTF_8)
    }

    private fun createBrain(
        hour: Int = 14,
        epochSec: Long = 1_700_000_000L,
        dir: File = tempFolder.newFolder(),
    ): PetBrain {
        return PetBrain(
            brainJsonString = loadBrainJson(),
            storageDir = dir,
            hourProvider = { hour },
            epochSecProvider = { epochSec },
        )
    }

    @Test
    fun scenario1_accentedAndUnaccentedVietnameseMatchSameIntent() {
        assertEquals("di ngu thoi", TextNormalizer.normalize("Đi ngủ thôi!!!"))
        assertEquals("doi bung qua di", TextNormalizer.normalize("Đói bụng quá đi..."))

        val brain = createBrain(hour = 10)
        val accented = brain.processInput("Xin chào buổi sáng!")
        val unaccented = brain.processInput("xin chao buoi sang")

        assertEquals("happy", accented.anim)
        assertEquals("happy", unaccented.anim)
        assertTrue(accented.anim in PetBrain.ALLOWED_ANIMS)
        assertTrue(unaccented.anim in PetBrain.ALLOWED_ANIMS)
        assertTrue((accented.statDelta["affection"] ?: 0) > 0)
        assertTrue(accented.reply.isNotBlank())
        assertTrue(unaccented.reply.isNotBlank())
    }

    @Test
    fun scenario2_mobileSlangExpansionAndIntentMatching() {
        val normalized = TextNormalizer.normalize("mk ko bt ntn, ng đó có ăn đc k?")
        assertEquals("minh khong binh thuong nhu the nao nguoi do co an duoc khong", normalized)
        assertEquals("khong duoc", TextNormalizer.normalize("hok dk"))

        val brain = createBrain(hour = 14)
        val response = brain.processInput("bạn khỏe ko? hôm nay ntn rồi?")
        assertEquals("think", response.anim)
        assertTrue(response.anim in PetBrain.ALLOWED_ANIMS)
        assertTrue(
            "Expected check_status reply with stat numbers, got: ${response.reply}",
            response.reply.contains("80"),
        )
    }

    @Test
    fun scenario3_nameAndFavoriteFoodMemoryLearningAndPersistence() {
        val storageDir = tempFolder.newFolder()
        val brain = createBrain(hour = 12, dir = storageDir)

        val nameResp = brain.processInput("Tên tôi là Khoa")
        assertEquals("happy", nameResp.anim)
        assertTrue(nameResp.reply.contains("Khoa"))
        assertEquals("Khoa", brain.personalityManager.getProfile().userName)

        val foodResp = brain.processInput("Tôi thích ăn phở bò")
        assertEquals("happy", foodResp.anim)
        assertTrue(foodResp.reply.contains("phở bò"))
        assertEquals("phở bò", brain.personalityManager.getProfile().favFood)

        // Reload a fresh PetBrain from the same storage directory to verify JSON persistence
        val reloadedBrain = createBrain(hour = 12, dir = storageDir)
        assertEquals("Khoa", reloadedBrain.personalityManager.getProfile().userName)
        assertEquals("phở bò", reloadedBrain.personalityManager.getProfile().favFood)

        val feedResp = reloadedBrain.processInput("cho ăn cơm đi")
        assertEquals("eat", feedResp.anim)
        assertTrue((feedResp.statDelta["hunger"] ?: 0) > 0)
    }

    @Test
    fun scenario4_lowEnergyRefusalBlocksActiveIntent() {
        val brain = createBrain(hour = 15)
        brain.memoryStats.setStats(hunger = 80, energy = 10, affection = 50)

        val cuteRefusal = brain.processInput("đi chơi game đi")
        assertEquals("sad", cuteRefusal.anim)
        assertTrue(cuteRefusal.statDelta.isEmpty())
        assertTrue(cuteRefusal.reply.isNotBlank())

        // Switch to tsundere: refusal anim should be "angry"
        brain.personalityManager.updateOverride(JSONObject().put("personalityId", "tsundere"))
        val tsundereRefusal = brain.processInput("chơi cùng mình đi")
        assertEquals("angry", tsundereRefusal.anim)
        assertTrue(tsundereRefusal.statDelta.isEmpty())
    }

    @Test
    fun scenario5_lateNightHourAwarenessTriggersLateNightResponse() {
        val lateNightBrain = createBrain(hour = 1)
        val response = lateNightBrain.processInput("xin chào bạn ơi")

        assertEquals("sleep", response.anim)
        assertTrue(response.anim in PetBrain.ALLOWED_ANIMS)
        assertTrue(
            "Expected late-night sleep reminder, got: ${response.reply}",
            TextNormalizer.stripDiacritics(response.reply).let {
                it.contains("ngu") || it.contains("khuya") || it.contains("dem")
            },
        )
    }

    @Test
    fun scenario6_elizaVentingFlipsPronounsAndDetectsSadEmotion() {
        val brain = createBrain(hour = 16)
        val response = brain.processInput("Hôm nay tôi rất buồn vì dự án của tôi quá áp lực")

        assertEquals("sad", response.anim)
        assertTrue(response.anim in PetBrain.ALLOWED_ANIMS)
        assertTrue(
            "Expected flipped pronoun 'cậu' in ELIZA reply: ${response.reply}",
            response.reply.contains("cậu"),
        )
        assertTrue(
            "Expected flipped possessive 'của cậu' in ELIZA reply: ${response.reply}",
            response.reply.contains("của cậu"),
        )
        assertFalse(
            "Should not retain raw first-person 'của tôi' in reflected clause: ${response.reply}",
            response.reply.contains("của tôi"),
        )
    }

    @Test
    fun scenario7_switchPersonalityToTsundereWithCustomPronouns() {
        val brain = createBrain(hour = 11)
        val patch = JSONObject()
            .put("personalityId", "tsundere")
            .put(
                "pronouns",
                JSONObject()
                    .put("pet", "bổn tiểu thư")
                    .put("user", "ngươi"),
            )
            .put(
                "quirks",
                JSONObject()
                    .put("prefix", "[Tsun]")
                    .put("emoji", "😤"),
            )

        brain.personalityManager.updateOverride(patch)
        val response = brain.processInput("xin chào")

        assertEquals("happy", response.anim)
        assertTrue("Expected prefix quirk: ${response.reply}", response.reply.startsWith("[Tsun]"))
        assertTrue("Expected emoji quirk: ${response.reply}", response.reply.endsWith("😤"))
        assertTrue(
            "Expected custom pet pronoun 'bổn tiểu thư': ${response.reply}",
            response.reply.contains("bổn tiểu thư"),
        )
        assertTrue(
            "Expected custom user pronoun 'ngươi': ${response.reply}",
            response.reply.contains("ngươi"),
        )
    }

    @Test
    fun scenario8_userTaughtCustomRuleTakesHighestPriorityOverBaseIntents() {
        val brain = createBrain(hour = 11)
        val customRules = JSONArray().put(
            JSONObject()
                .put("trigger", "xin chào bí mật")
                .put("reply", "Mật mã xác nhận! {pet} chào sếp {user_name}!")
                .put("anim", "think"),
        )

        brain.personalityManager.updateOverride(
            JSONObject()
                .put("userName", "An")
                .put("customRules", customRules),
        )

        val response = brain.processInput("Xin chào bí mật nha!")
        assertEquals("think", response.anim)
        assertEquals("Mật mã xác nhận! mình chào sếp An!", response.reply)
        assertTrue(response.statDelta.isEmpty())
    }
}
