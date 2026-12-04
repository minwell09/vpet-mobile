package com.vpet.mobile.brain

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Pronouns(
    val pet: String = "mình",
    val user: String = "cậu",
)

data class Quirks(
    val prefix: String = "",
    val suffix: String = "",
    val emoji: String = "",
)

data class TraitModifiers(
    val refusalEnergyThreshold: Int = 20,
    val refusalHungerThreshold: Int = 20,
    val affectionMultiplier: Double = 1.0,
)

data class CustomRule(
    val trigger: String,
    val reply: String,
    val anim: String,
)

data class UserProfile(
    val userName: String = "",
    val favFood: String = "",
    val personalityId: String = "cute",
    val pronouns: Pronouns = Pronouns(),
    val quirks: Quirks = Quirks(),
    val traitModifiers: TraitModifiers = TraitModifiers(),
    val customRules: List<CustomRule> = emptyList(),
)

class PersonalityManager(private val storageDir: File) {

    private val profileFile: File = File(storageDir, PROFILE_FILE_NAME)
    private var profile: UserProfile

    init {
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }
        profile = loadOrCreateDefault()
    }

    fun getProfile(): UserProfile = profile

    fun setUserName(name: String) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        profile = profile.copy(userName = cleaned)
        save()
    }

    fun setFavFood(food: String) {
        val cleaned = food.trim()
        if (cleaned.isEmpty()) return
        profile = profile.copy(favFood = cleaned)
        save()
    }

    /**
     * Merges a partial JSON override into the active profile and persists it to user_profile.json.
     */
    fun updateOverride(patchJson: JSONObject) {
        val currentJson = toJson(profile)

        val keys = patchJson.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val patchValue = patchJson.get(key)
            when (key) {
                "pronouns", "quirks", "traitModifiers" -> {
                    if (patchValue is JSONObject) {
                        val existingObj = currentJson.optJSONObject(key) ?: JSONObject()
                        val subKeys = patchValue.keys()
                        while (subKeys.hasNext()) {
                            val subKey = subKeys.next()
                            existingObj.put(subKey, patchValue.get(subKey))
                        }
                        currentJson.put(key, existingObj)
                    }
                }
                else -> currentJson.put(key, patchValue)
            }
        }

        profile = fromJson(currentJson)
        save()
    }

    /**
     * Matches normalized user input against user-defined customRules (checked FIRST before base intents).
     * Prefers the longest normalized trigger phrase if multiple rules match.
     */
    fun matchCustomRule(normalizedInput: String): CustomRule? {
        if (normalizedInput.isBlank() || profile.customRules.isEmpty()) return null
        val paddedInput = " $normalizedInput "
        var bestRule: CustomRule? = null
        var bestLength = -1

        for (rule in profile.customRules) {
            val normTrigger = TextNormalizer.normalize(rule.trigger)
            if (normTrigger.isEmpty()) continue
            val isMatch = normalizedInput == normTrigger || paddedInput.contains(" $normTrigger ")
            if (isMatch && normTrigger.length > bestLength) {
                bestLength = normTrigger.length
                bestRule = rule
            }
        }
        return bestRule
    }

    /**
     * Formats a reply template with active user profile placeholders and quirks.
     */
    fun formatReply(template: String): String {
        val displayUserName = profile.userName.ifBlank { profile.pronouns.user }
        val displayFavFood = profile.favFood.ifBlank { DEFAULT_FAV_FOOD }

        var result = template
            .replace("{pet}", profile.pronouns.pet)
            .replace("{user}", profile.pronouns.user)
            .replace("{user_name}", displayUserName)
            .replace("{fav_food}", displayFavFood)
            .trim()

        val prefix = profile.quirks.prefix.trim()
        val suffix = profile.quirks.suffix.trim()
        val emoji = profile.quirks.emoji.trim()

        if (prefix.isNotEmpty()) {
            result = "$prefix $result"
        }
        if (suffix.isNotEmpty()) {
            result = "$result $suffix"
        }
        if (emoji.isNotEmpty()) {
            result = "$result $emoji"
        }
        return result.trim()
    }

    private fun loadOrCreateDefault(): UserProfile {
        if (!profileFile.exists()) {
            val defaultProfile = UserProfile()
            profile = defaultProfile
            save()
            return defaultProfile
        }
        return try {
            val raw = profileFile.readText(Charsets.UTF_8)
            fromJson(JSONObject(raw))
        } catch (_: Exception) {
            val defaultProfile = UserProfile()
            profile = defaultProfile
            save()
            defaultProfile
        }
    }

    private fun save() {
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }
        profileFile.writeText(toJson(profile).toString(2), Charsets.UTF_8)
    }

    private fun fromJson(obj: JSONObject): UserProfile {
        val rawPersonality = obj.optString("personalityId", "cute").lowercase()
        val personalityId = if (rawPersonality in VALID_PERSONALITIES) rawPersonality else "cute"

        val pronounsObj = obj.optJSONObject("pronouns")
        val pronouns = Pronouns(
            pet = pronounsObj?.optString("pet", "mình")?.ifBlank { "mình" } ?: "mình",
            user = pronounsObj?.optString("user", "cậu")?.ifBlank { "cậu" } ?: "cậu",
        )

        val quirksObj = obj.optJSONObject("quirks")
        val quirks = Quirks(
            prefix = quirksObj?.optString("prefix", "") ?: "",
            suffix = quirksObj?.optString("suffix", "") ?: "",
            emoji = quirksObj?.optString("emoji", "") ?: "",
        )

        val traitsObj = obj.optJSONObject("traitModifiers")
        val traitModifiers = TraitModifiers(
            refusalEnergyThreshold = (traitsObj?.optInt("refusalEnergyThreshold", 20) ?: 20).coerceIn(0, 100),
            refusalHungerThreshold = (traitsObj?.optInt("refusalHungerThreshold", 20) ?: 20).coerceIn(0, 100),
            affectionMultiplier = (traitsObj?.optDouble("affectionMultiplier", 1.0) ?: 1.0).coerceIn(0.1, 5.0),
        )

        val rulesArr = obj.optJSONArray("customRules")
        val rules = mutableListOf<CustomRule>()
        if (rulesArr != null) {
            for (i in 0 until rulesArr.length()) {
                val rObj = rulesArr.optJSONObject(i) ?: continue
                val trigger = rObj.optString("trigger", "").trim()
                val reply = rObj.optString("reply", "").trim()
                val anim = PetBrain.sanitizeAnim(rObj.optString("anim", "idle"))
                if (trigger.isNotEmpty() && reply.isNotEmpty()) {
                    rules.add(CustomRule(trigger = trigger, reply = reply, anim = anim))
                }
            }
        }

        return UserProfile(
            userName = obj.optString("userName", ""),
            favFood = obj.optString("favFood", ""),
            personalityId = personalityId,
            pronouns = pronouns,
            quirks = quirks,
            traitModifiers = traitModifiers,
            customRules = rules,
        )
    }

    private fun toJson(p: UserProfile): JSONObject {
        val pronounsObj = JSONObject()
            .put("pet", p.pronouns.pet)
            .put("user", p.pronouns.user)

        val quirksObj = JSONObject()
            .put("prefix", p.quirks.prefix)
            .put("suffix", p.quirks.suffix)
            .put("emoji", p.quirks.emoji)

        val traitsObj = JSONObject()
            .put("refusalEnergyThreshold", p.traitModifiers.refusalEnergyThreshold)
            .put("refusalHungerThreshold", p.traitModifiers.refusalHungerThreshold)
            .put("affectionMultiplier", p.traitModifiers.affectionMultiplier)

        val rulesArr = JSONArray()
        for (rule in p.customRules) {
            rulesArr.put(
                JSONObject()
                    .put("trigger", rule.trigger)
                    .put("reply", rule.reply)
                    .put("anim", PetBrain.sanitizeAnim(rule.anim)),
            )
        }

        return JSONObject()
            .put("userName", p.userName)
            .put("favFood", p.favFood)
            .put("personalityId", p.personalityId)
            .put("pronouns", pronounsObj)
            .put("quirks", quirksObj)
            .put("traitModifiers", traitsObj)
            .put("customRules", rulesArr)
    }

    companion object {
        const val PROFILE_FILE_NAME = "user_profile.json"
        private const val DEFAULT_FAV_FOOD = "bánh cá"
        val VALID_PERSONALITIES = setOf("cute", "tsundere", "chill")
    }
}
