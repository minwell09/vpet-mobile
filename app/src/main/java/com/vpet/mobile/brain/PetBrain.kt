package com.vpet.mobile.brain

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.util.Calendar

data class BrainResponse(
    val reply: String,
    val anim: String,
    val statDelta: Map<String, Int>,
)

class PetBrain(
    brainJsonString: String,
    storageDir: File,
    private val hourProvider: () -> Int = { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) },
    epochSecProvider: () -> Long = { System.currentTimeMillis() / 1000L },
) {

    private val brainDataJson: JSONObject = JSONObject(brainJsonString)
    val personalityManager: PersonalityManager = PersonalityManager(storageDir)
    val memoryStats: MemoryStats = MemoryStats(storageDir, epochSecProvider)
    private val intentMatcher: IntentMatcher = IntentMatcher(brainDataJson)
    private val elizaFallback: ElizaFallback = ElizaFallback(brainDataJson)

    /**
     * Production Android constructor: loads read-only brain_data.json from assets
     * and persists per-user overrides & stats inside context.filesDir.
     */
    constructor(context: Context) : this(
        brainJsonString = context.assets
            .open(DEFAULT_ASSET_NAME)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() },
        storageDir = context.filesDir,
    )

    /**
     * 5-step offline pseudo-AI pipeline:
     * 1) Normalize input & apply offline stat decay
     * 2) Extract personal memory (userName / favFood)
     * 3) Check user_profile.json customRules (highest priority)
     * 4) Match base intent + Utility AI refusal check + Calendar hour awareness (23:00-04:00)
     * 5) ELIZA fallback -> Format reply with active user overrides -> Return BrainResponse
     */
    fun processInput(rawText: String): BrainResponse {
        memoryStats.applyOfflineDecay()

        // Step 1: Normalize input
        val normalized = TextNormalizer.normalize(rawText)
        val profileBeforeMemory = personalityManager.getProfile()

        if (normalized.isEmpty()) {
            val fallback = personalityManager.formatReply("{pet} đang lắng nghe {user_name} nè, {user} nói gì đi!")
            return BrainResponse(reply = fallback, anim = "idle", statDelta = emptyMap())
        }

        // Step 2: Extract personal memory
        val extracted = memoryStats.extractPersonalMemory(rawText, normalized, personalityManager)
        val profile = personalityManager.getProfile()

        // Step 3: Check user_profile.json customRules (highest priority)
        val matchedCustomRule = personalityManager.matchCustomRule(normalized)
        if (matchedCustomRule != null) {
            val formatted = personalityManager.formatReply(
                memoryStats.injectStatPlaceholders(matchedCustomRule.reply),
            )
            return BrainResponse(
                reply = formatted,
                anim = sanitizeAnim(matchedCustomRule.anim),
                statDelta = emptyMap(),
            )
        }

        // Acknowledge newly learned personal memory (name / favFood)
        if (extracted.learnedName != null || extracted.learnedFavFood != null) {
            val ackType = if (extracted.learnedName != null) "name" else "fav_food"
            val ackTemplate = pickMemoryAck(ackType, profile.personalityId)
            val appliedDelta = memoryStats.applyStatDelta(
                delta = mapOf("affection" to 2),
                affectionMultiplier = profile.traitModifiers.affectionMultiplier,
            )
            return BrainResponse(
                reply = personalityManager.formatReply(ackTemplate),
                anim = "happy",
                statDelta = appliedDelta,
            )
        }

        // Step 4: Match base intent + Calendar hour awareness (23:00-04:00) + Utility AI refusal check
        var matchedIntent = intentMatcher.matchIntent(normalized)
        val currentHour = hourProvider()
        val isLateNight = currentHour >= 23 || currentHour < 4

        if (isLateNight && (matchedIntent == null || matchedIntent.id == "greet" || matchedIntent.id == "play")) {
            matchedIntent = intentMatcher.getIntentById("late_night") ?: matchedIntent
        }

        if (matchedIntent != null) {
            val refusal = memoryStats.checkUtilityRefusal(
                intentId = matchedIntent.id,
                profile = profile,
                refusalsJson = brainDataJson.optJSONObject("refusals"),
                pickReply = intentMatcher::pickReply,
            )
            if (refusal != null) {
                return BrainResponse(
                    reply = personalityManager.formatReply(refusal.template),
                    anim = sanitizeAnim(refusal.anim),
                    statDelta = emptyMap(),
                )
            }

            val appliedDelta = memoryStats.applyStatDelta(
                delta = matchedIntent.statDelta,
                affectionMultiplier = profile.traitModifiers.affectionMultiplier,
            )
            val rawReply = intentMatcher.pickIntentReply(matchedIntent, profile.personalityId)
            val withStats = memoryStats.injectStatPlaceholders(rawReply)
            return BrainResponse(
                reply = personalityManager.formatReply(withStats),
                anim = sanitizeAnim(matchedIntent.anim),
                statDelta = appliedDelta,
            )
        }

        // Step 5: ELIZA fallback
        val eliza = elizaFallback.generate(
            rawText = rawText,
            normalizedText = normalized,
            personalityId = profileBeforeMemory.personalityId,
            pickReply = intentMatcher::pickReply,
        )
        return BrainResponse(
            reply = personalityManager.formatReply(eliza.template),
            anim = sanitizeAnim(eliza.anim),
            statDelta = emptyMap(),
        )
    }

    private fun pickMemoryAck(ackType: String, personalityId: String): String {
        val ackObj = brainDataJson.optJSONObject("memory_ack")?.optJSONObject(ackType)
        val arr = ackObj?.optJSONArray(personalityId) ?: ackObj?.optJSONArray("cute")
        if (arr != null && arr.length() > 0) {
            val pool = (0 until arr.length()).mapNotNull { idx ->
                arr.optString(idx, "").trim().takeIf { it.isNotEmpty() }
            }
            if (pool.isNotEmpty()) {
                return intentMatcher.pickReply(pool)
            }
        }
        return if (ackType == "name") {
            "{pet} đã nhớ tên {user_name} rồi nha!"
        } else {
            "{pet} đã nhớ món yêu thích {fav_food} của {user_name} rồi!"
        }
    }

    companion object {
        const val DEFAULT_ASSET_NAME = "brain_data.json"
        val ALLOWED_ANIMS: Set<String> = setOf("idle", "happy", "sad", "eat", "sleep", "angry", "think")

        fun sanitizeAnim(anim: String?): String {
            val normalized = anim?.trim()?.lowercase() ?: return "idle"
            return if (normalized in ALLOWED_ANIMS) normalized else "idle"
        }
    }
}
