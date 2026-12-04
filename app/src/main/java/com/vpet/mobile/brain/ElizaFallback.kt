package com.vpet.mobile.brain

import org.json.JSONObject

data class ElizaResult(
    val template: String,
    val anim: String,
)

class ElizaFallback(brainDataJson: JSONObject) {

    private val emotionKeywords: Map<String, List<String>>
    private val templatesByEmotion: Map<String, Map<String, List<String>>>

    init {
        val elizaObj = brainDataJson.optJSONObject("eliza")
        emotionKeywords = parseEmotionKeywords(elizaObj?.optJSONObject("emotion_keywords"))
        templatesByEmotion = parseTemplates(elizaObj?.optJSONObject("templates"))
    }

    /**
     * Generates a Vietnamese ELIZA-style reflective response when no custom rule or base intent matches.
     * Detects emotion keywords to choose "sad", "happy", or "think" and flips Vietnamese pronouns.
     */
    fun generate(
        rawText: String,
        normalizedText: String,
        personalityId: String,
        pickReply: (List<String>) -> String,
    ): ElizaResult {
        val emotion = detectEmotion(normalizedText)
        val clause = reflectPronouns(rawText, normalizedText)

        val personalityPools = templatesByEmotion[emotion] ?: templatesByEmotion["think"]
        val pool = personalityPools?.get(personalityId)
            ?: personalityPools?.get("cute")
            ?: listOf("{pet} đang lắng nghe {user} về \"{clause}\" đây.")

        val selectedTemplate = pickReply(pool)
        val filled = selectedTemplate.replace("{clause}", clause)
        return ElizaResult(
            template = filled,
            anim = PetBrain.sanitizeAnim(emotion),
        )
    }

    fun detectEmotion(normalizedText: String): String {
        if (normalizedText.isBlank()) return "think"
        val padded = " $normalizedText "

        // Priority: sad -> happy -> think
        for (emotion in listOf("sad", "happy", "think")) {
            val keywords = emotionKeywords[emotion].orEmpty()
            for (kw in keywords) {
                if (kw.isNotEmpty() && padded.contains(" $kw ")) {
                    return emotion
                }
            }
        }
        return "think"
    }

    /**
     * Flips first-person Vietnamese pronouns in the captured clause to {user} / của {user}.
     */
    fun reflectPronouns(rawText: String, normalizedText: String): String {
        val base = rawText.trim().trimEnd('.', '!', '?', '…', ',')
        if (base.isEmpty()) return normalizedText.ifBlank { "chuyện này" }

        val tokens = base.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val output = ArrayList<String>(tokens.size)
        var i = 0

        while (i < tokens.size) {
            val current = tokens[i]
            val currentNorm = TextNormalizer.normalize(current)
            val next = tokens.getOrNull(i + 1)
            val nextNorm = next?.let { TextNormalizer.normalize(it) }

            // Handle possessive "của tôi" / "của mình" / "của em" / "của tớ"
            if (currentNorm == "cua" && nextNorm != null && nextNorm in FIRST_PERSON_PRONOUNS) {
                val trailingPunct = extractTrailingPunctuation(next)
                output.add("của {user}$trailingPunct")
                i += 2
                continue
            }

            if (currentNorm in FIRST_PERSON_PRONOUNS) {
                val leadingPunct = extractLeadingPunctuation(current)
                val trailingPunct = extractTrailingPunctuation(current)
                output.add("$leadingPunct{user}$trailingPunct")
                i += 1
                continue
            }

            output.add(current)
            i += 1
        }

        return output.joinToString(" ").trim()
    }

    private fun extractLeadingPunctuation(token: String): String {
        val sb = StringBuilder()
        for (ch in token) {
            if (!ch.isLetterOrDigit()) sb.append(ch) else break
        }
        return sb.toString()
    }

    private fun extractTrailingPunctuation(token: String): String {
        val sb = StringBuilder()
        for (idx in token.length - 1 downTo 0) {
            val ch = token[idx]
            if (!ch.isLetterOrDigit()) sb.append(ch) else break
        }
        return sb.reverse().toString()
    }

    private fun parseEmotionKeywords(obj: JSONObject?): Map<String, List<String>> {
        if (obj == null) return emptyMap()
        val result = mutableMapOf<String, List<String>>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val emotion = keys.next()
            val arr = obj.optJSONArray(emotion) ?: continue
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val kw = TextNormalizer.normalize(arr.optString(i, ""))
                if (kw.isNotEmpty()) list.add(kw)
            }
            result[emotion] = list
        }
        return result
    }

    private fun parseTemplates(obj: JSONObject?): Map<String, Map<String, List<String>>> {
        if (obj == null) return emptyMap()
        val result = mutableMapOf<String, Map<String, List<String>>>()
        val emotionKeys = obj.keys()
        while (emotionKeys.hasNext()) {
            val emotion = emotionKeys.next()
            val pObj = obj.optJSONObject(emotion) ?: continue
            val pMap = mutableMapOf<String, List<String>>()
            val pKeys = pObj.keys()
            while (pKeys.hasNext()) {
                val pKey = pKeys.next()
                val arr = pObj.optJSONArray(pKey) ?: continue
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val tpl = arr.optString(i, "").trim()
                    if (tpl.isNotEmpty()) list.add(tpl)
                }
                pMap[pKey] = list
            }
            result[emotion] = pMap
        }
        return result
    }

    companion object {
        private val FIRST_PERSON_PRONOUNS = setOf("toi", "minh", "em", "to", "tao")
    }
}
