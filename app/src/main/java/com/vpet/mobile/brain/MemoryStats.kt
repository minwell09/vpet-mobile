package com.vpet.mobile.brain

import org.json.JSONObject
import java.io.File
import kotlin.math.roundToInt

data class PetStatsSnapshot(
    val hunger: Int = 80,
    val energy: Int = 80,
    val affection: Int = 50,
    val lastSavedEpochSec: Long = 0L,
)

data class RefusalResult(
    val template: String,
    val anim: String,
)

data class MemoryExtraction(
    val learnedName: String? = null,
    val learnedFavFood: String? = null,
)

class MemoryStats(
    private val storageDir: File,
    private val epochSecProvider: () -> Long = { System.currentTimeMillis() / 1000L },
) {

    private val statsFile: File = File(storageDir, STATS_FILE_NAME)
    private var stats: PetStatsSnapshot

    init {
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }
        stats = loadOrCreateDefault()
    }

    fun getSnapshot(): PetStatsSnapshot = stats

    fun setStats(hunger: Int = stats.hunger, energy: Int = stats.energy, affection: Int = stats.affection) {
        stats = PetStatsSnapshot(
            hunger = hunger.coerceIn(0, 100),
            energy = energy.coerceIn(0, 100),
            affection = affection.coerceIn(0, 100),
            lastSavedEpochSec = epochSecProvider(),
        )
        save()
    }

    /**
     * Applies real-time offline decay based on elapsed minutes since lastSavedEpochSec.
     * Hunger decays 1 point per 10 minutes; Energy decays 1 point per 15 minutes.
     */
    fun applyOfflineDecay() {
        val now = epochSecProvider()
        val elapsedSec = (now - stats.lastSavedEpochSec).coerceAtLeast(0L)
        val elapsedMinutes = elapsedSec / 60L
        if (elapsedMinutes <= 0L) return

        val hungerDecay = (elapsedMinutes / HUNGER_DECAY_MINUTES).toInt()
        val energyDecay = (elapsedMinutes / ENERGY_DECAY_MINUTES).toInt()

        if (hungerDecay > 0 || energyDecay > 0) {
            stats = stats.copy(
                hunger = (stats.hunger - hungerDecay).coerceIn(0, 100),
                energy = (stats.energy - energyDecay).coerceIn(0, 100),
                lastSavedEpochSec = now,
            )
            save()
        }
    }

    /**
     * Applies stat deltas with affectionMultiplier for positive affection gains,
     * clamps values to 0..100, persists to pet_stats.json, and returns the applied delta map.
     */
    fun applyStatDelta(delta: Map<String, Int>, affectionMultiplier: Double): Map<String, Int> {
        if (delta.isEmpty()) return emptyMap()

        val applied = LinkedHashMap<String, Int>()
        var newHunger = stats.hunger
        var newEnergy = stats.energy
        var newAffection = stats.affection

        for ((key, rawValue) in delta) {
            when (key) {
                "hunger" -> {
                    val clamped = (newHunger + rawValue).coerceIn(0, 100)
                    val diff = clamped - newHunger
                    newHunger = clamped
                    if (diff != 0) applied["hunger"] = diff
                }
                "energy" -> {
                    val clamped = (newEnergy + rawValue).coerceIn(0, 100)
                    val diff = clamped - newEnergy
                    newEnergy = clamped
                    if (diff != 0) applied["energy"] = diff
                }
                "affection" -> {
                    val scaled = if (rawValue > 0) {
                        (rawValue * affectionMultiplier).roundToInt().coerceAtLeast(1)
                    } else {
                        rawValue
                    }
                    val clamped = (newAffection + scaled).coerceIn(0, 100)
                    val diff = clamped - newAffection
                    newAffection = clamped
                    if (diff != 0) applied["affection"] = diff
                }
            }
        }

        stats = PetStatsSnapshot(
            hunger = newHunger,
            energy = newEnergy,
            affection = newAffection,
            lastSavedEpochSec = epochSecProvider(),
        )
        save()
        return applied
    }

    /**
     * Utility AI check: blocks active intents when energy or hunger falls below
     * PersonalityManager's overridden thresholds.
     */
    fun checkUtilityRefusal(
        intentId: String,
        profile: UserProfile,
        refusalsJson: JSONObject?,
        pickReply: (List<String>) -> String,
    ): RefusalResult? {
        if (intentId !in ACTIVE_INTENTS) return null

        val refusalAnim = if (profile.personalityId == "tsundere") "angry" else "sad"
        val thresholds = profile.traitModifiers

        if (stats.energy < thresholds.refusalEnergyThreshold) {
            val pool = readRefusalPool(refusalsJson, "low_energy", profile.personalityId)
            val template = injectStatPlaceholders(
                if (pool.isNotEmpty()) pickReply(pool) else "{pet} mệt rồi, cho {pet} nghỉ một chút nhé!",
            )
            return RefusalResult(template = template, anim = refusalAnim)
        }

        if (stats.hunger < thresholds.refusalHungerThreshold) {
            val pool = readRefusalPool(refusalsJson, "low_hunger", profile.personalityId)
            val template = injectStatPlaceholders(
                if (pool.isNotEmpty()) pickReply(pool) else "{pet} đói bụng quá, cho {pet} ăn trước nhé!",
            )
            return RefusalResult(template = template, anim = refusalAnim)
        }

        return null
    }

    /**
     * Substitutes {hunger}, {energy}, {affection} placeholders in status or refusal templates.
     */
    fun injectStatPlaceholders(template: String): String {
        return template
            .replace("{hunger}", stats.hunger.toString())
            .replace("{energy}", stats.energy.toString())
            .replace("{affection}", stats.affection.toString())
    }

    /**
     * Extracts and persists userName and favFood from normalized patterns such as
     * "ten toi la ..." and "toi thich an ...".
     */
    fun extractPersonalMemory(
        rawText: String,
        normalizedText: String,
        personalityManager: PersonalityManager,
    ): MemoryExtraction {
        val learnedName = extractPhraseAfterPrefixes(rawText, normalizedText, NAME_PREFIXES, maxWords = 3)
            ?.takeIf { it.isNotBlank() }
        val learnedFood = extractPhraseAfterPrefixes(rawText, normalizedText, FOOD_PREFIXES, maxWords = 4)
            ?.takeIf { it.isNotBlank() }

        if (learnedName != null) {
            personalityManager.setUserName(learnedName)
        }
        if (learnedFood != null) {
            personalityManager.setFavFood(learnedFood)
        }

        return MemoryExtraction(
            learnedName = learnedName,
            learnedFavFood = learnedFood,
        )
    }

    private fun extractPhraseAfterPrefixes(
        rawText: String,
        normalizedText: String,
        prefixes: List<String>,
        maxWords: Int,
    ): String? {
        for (prefix in prefixes) {
            val idx = normalizedText.indexOf(prefix)
            if (idx < 0) continue
            // Ensure prefix starts at word boundary
            if (idx > 0 && normalizedText[idx - 1] != ' ') continue

            val afterNorm = normalizedText.substring(idx + prefix.length).trim()
            if (afterNorm.isEmpty()) continue

            val normWords = afterNorm
                .split(Regex("\\s+"))
                .takeWhile { it !in STOP_WORDS }
                .take(maxWords)
            if (normWords.isEmpty()) continue

            // Try to preserve original Vietnamese diacritics/casing from rawText
            val preserved = findMatchingRawSpan(rawText, normWords)
            return preserved ?: normWords.joinToString(" ")
        }
        return null
    }

    private fun findMatchingRawSpan(rawText: String, targetNormWords: List<String>): String? {
        val rawTokens = rawText
            .trim()
            .split(Regex("\\s+"))
            .map { it.trim { ch -> !ch.isLetterOrDigit() } }
            .filter { it.isNotEmpty() }

        if (rawTokens.size < targetNormWords.size) return null

        val rawNormTokens = rawTokens.map { TextNormalizer.normalize(it) }
        for (start in 0..(rawNormTokens.size - targetNormWords.size)) {
            var matched = true
            for (offset in targetNormWords.indices) {
                if (rawNormTokens[start + offset] != targetNormWords[offset]) {
                    matched = false
                    break
                }
            }
            if (matched) {
                return rawTokens.subList(start, start + targetNormWords.size).joinToString(" ")
            }
        }
        return null
    }

    private fun readRefusalPool(refusalsJson: JSONObject?, reasonKey: String, personalityId: String): List<String> {
        val reasonObj = refusalsJson?.optJSONObject(reasonKey) ?: return emptyList()
        val arr = reasonObj.optJSONArray(personalityId)
            ?: reasonObj.optJSONArray("cute")
            ?: return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val item = arr.optString(i, "").trim()
            if (item.isNotEmpty()) result.add(item)
        }
        return result
    }

    private fun loadOrCreateDefault(): PetStatsSnapshot {
        val now = epochSecProvider()
        if (!statsFile.exists()) {
            val initial = PetStatsSnapshot(lastSavedEpochSec = now)
            stats = initial
            save()
            return initial
        }
        return try {
            val obj = JSONObject(statsFile.readText(Charsets.UTF_8))
            PetStatsSnapshot(
                hunger = obj.optInt("hunger", 80).coerceIn(0, 100),
                energy = obj.optInt("energy", 80).coerceIn(0, 100),
                affection = obj.optInt("affection", 50).coerceIn(0, 100),
                lastSavedEpochSec = obj.optLong("lastSavedEpochSec", now),
            )
        } catch (_: Exception) {
            val initial = PetStatsSnapshot(lastSavedEpochSec = now)
            stats = initial
            save()
            initial
        }
    }

    private fun save() {
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }
        val obj = JSONObject()
            .put("hunger", stats.hunger)
            .put("energy", stats.energy)
            .put("affection", stats.affection)
            .put("lastSavedEpochSec", stats.lastSavedEpochSec)
        statsFile.writeText(obj.toString(2), Charsets.UTF_8)
    }

    companion object {
        const val STATS_FILE_NAME = "pet_stats.json"
        private const val HUNGER_DECAY_MINUTES = 10L
        private const val ENERGY_DECAY_MINUTES = 15L
        private val ACTIVE_INTENTS = setOf("play", "dress_up")

        private val NAME_PREFIXES = listOf(
            "ten cua toi la ",
            "ten cua minh la ",
            "ten toi la ",
            "toi ten la ",
            "ten minh la ",
            "minh ten la ",
            "goi toi la ",
            "goi minh la ",
        )

        private val FOOD_PREFIXES = listOf(
            "mon an yeu thich cua toi la ",
            "mon yeu thich cua toi la ",
            "mon an yeu thich la ",
            "toi rat thich an ",
            "minh rat thich an ",
            "toi thich an ",
            "minh thich an ",
            "thich an nhat la ",
        )

        private val STOP_WORDS = setOf("va", "nhung", "nha", "nhe", "ne", "a", "ah", "lam", "qua", "nhat")
    }
}
