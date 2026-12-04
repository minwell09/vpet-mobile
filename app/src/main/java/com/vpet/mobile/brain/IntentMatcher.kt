package com.vpet.mobile.brain

import org.json.JSONObject
import kotlin.random.Random

data class IntentDefinition(
    val id: String,
    val anim: String,
    val keywords: List<String>,
    val statDelta: Map<String, Int>,
    val repliesByPersonality: Map<String, List<String>>,
)

class IntentMatcher(
    brainDataJson: JSONObject,
    private val random: Random = Random.Default,
) {

    private val intents: List<IntentDefinition> = parseIntents(brainDataJson)
    private val intentsById: Map<String, IntentDefinition> = intents.associateBy { it.id }
    private val recentReplies: ArrayDeque<String> = ArrayDeque(ANTI_REPEAT_CAPACITY + 1)

    fun getIntentById(id: String): IntentDefinition? = intentsById[id]

    /**
     * Weighted keyword matching:
     * - Matches keywords on word/phrase boundaries so single words don't falsely match substrings.
     * - Multi-word phrases score significantly higher than single words.
     */
    fun matchIntent(normalizedInput: String): IntentDefinition? {
        if (normalizedInput.isBlank()) return null
        val paddedInput = " $normalizedInput "

        var bestIntent: IntentDefinition? = null
        var bestScore = 0

        for (intent in intents) {
            var intentMaxKeywordScore = 0
            var matchedCount = 0

            for (keyword in intent.keywords) {
                if (keyword.isEmpty()) continue
                if (paddedInput.contains(" $keyword ")) {
                    val wordCount = keyword.count { it == ' ' } + 1
                    val score = (wordCount * wordCount * 10) + keyword.length
                    if (score > intentMaxKeywordScore) {
                        intentMaxKeywordScore = score
                    }
                    matchedCount++
                }
            }

            if (matchedCount > 0) {
                val totalScore = intentMaxKeywordScore + ((matchedCount - 1) * 3)
                if (totalScore > bestScore) {
                    bestScore = totalScore
                    bestIntent = intent
                }
            }
        }

        return bestIntent
    }

    /**
     * Picks a reply from the given pool while avoiding the last 5 used replies in RAM.
     */
    fun pickReply(pool: List<String>): String {
        if (pool.isEmpty()) return ""

        val candidates = pool.filter { it !in recentReplies }
        val effectivePool = if (candidates.isNotEmpty()) candidates else pool
        val chosen = effectivePool[random.nextInt(effectivePool.size)]

        recordReply(chosen)
        return chosen
    }

    fun pickIntentReply(intent: IntentDefinition, personalityId: String): String {
        val pool = intent.repliesByPersonality[personalityId]
            ?: intent.repliesByPersonality["cute"]
            ?: emptyList()
        return pickReply(pool)
    }

    private fun recordReply(reply: String) {
        if (recentReplies.size >= ANTI_REPEAT_CAPACITY) {
            recentReplies.removeFirst()
        }
        recentReplies.addLast(reply)
    }

    private fun parseIntents(root: JSONObject): List<IntentDefinition> {
        val arr = root.optJSONArray("intents") ?: return emptyList()
        val list = mutableListOf<IntentDefinition>()

        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").trim()
            if (id.isEmpty()) continue

            val anim = PetBrain.sanitizeAnim(obj.optString("anim", "idle"))

            val kwArr = obj.optJSONArray("keywords")
            val keywords = mutableListOf<String>()
            if (kwArr != null) {
                for (j in 0 until kwArr.length()) {
                    val kw = TextNormalizer.normalize(kwArr.optString(j, ""))
                    if (kw.isNotEmpty()) keywords.add(kw)
                }
            }

            val deltaObj = obj.optJSONObject("stat_delta")
            val statDelta = LinkedHashMap<String, Int>()
            if (deltaObj != null) {
                val keys = deltaObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    statDelta[k] = deltaObj.optInt(k, 0)
                }
            }

            val repliesObj = obj.optJSONObject("replies")
            val repliesMap = mutableMapOf<String, List<String>>()
            if (repliesObj != null) {
                val pKeys = repliesObj.keys()
                while (pKeys.hasNext()) {
                    val pKey = pKeys.next()
                    val rArr = repliesObj.optJSONArray(pKey) ?: continue
                    val rList = mutableListOf<String>()
                    for (rIdx in 0 until rArr.length()) {
                        val line = rArr.optString(rIdx, "").trim()
                        if (line.isNotEmpty()) rList.add(line)
                    }
                    repliesMap[pKey] = rList
                }
            }

            list.add(
                IntentDefinition(
                    id = id,
                    anim = anim,
                    keywords = keywords,
                    statDelta = statDelta,
                    repliesByPersonality = repliesMap,
                ),
            )
        }

        return list
    }

    companion object {
        const val ANTI_REPEAT_CAPACITY = 5
    }
}
