package com.why.app.domain.challenge

import com.why.app.domain.model.ChallengeInstance
import com.why.app.domain.model.ChallengeResult
import kotlin.random.Random

/**
 * Level 2: Word unscramble / anagram puzzle.
 */
class WordUnscrambleProvider(
    private val random: Random = Random.Default,
) : ChallengeProvider {

    override val id: String = PROVIDER_ID
    override val supportedLevels: Set<Int> = setOf(2)

    override fun generate(level: Int, excludeIds: Set<String>): ChallengeInstance {
        val candidates = WORDS.filterNot { "${PROVIDER_ID}:${it.first}" in excludeIds }
            .ifEmpty { WORDS }
        val (key, word, clue) = candidates[random.nextInt(candidates.size)]
        val scrambled = scrambleGuaranteed(word)

        return ChallengeInstance(
            id = "${PROVIDER_ID}:$key",
            providerId = PROVIDER_ID,
            level = level,
            prompt = scrambled,
            hint = clue,
            expectedAnswer = word.lowercase(),
            metadata = mapOf("mode" to "unscramble"),
        )
    }

    override fun verify(instance: ChallengeInstance, submission: String): ChallengeResult {
        return if (submission.trim().lowercase() == instance.expectedAnswer.lowercase()) {
            ChallengeResult.Passed
        } else {
            ChallengeResult.Failed("Not quite. Rearrange all letters carefully.")
        }
    }

    private fun scrambleGuaranteed(word: String): String {
        val chars = word.uppercase().toMutableList()
        repeat(6) {
            chars.shuffle(random)
            val attempt = chars.joinToString("")
            if (attempt != word.uppercase()) {
                return attempt.toCharArray().joinToString(" ")
            }
        }
        return word.uppercase().reversed().toCharArray().joinToString(" ")
    }

    companion object {
        const val PROVIDER_ID = "word_unscramble"

        private val WORDS: List<Triple<String, String, String>> = listOf(
            Triple("w01", "CLARITY", "Clearness of thought"),
            Triple("w02", "BALANCE", "Evenly distributed attention"),
            Triple("w03", "SILENCE", "Absence of distraction"),
            Triple("w04", "PATTERN", "A repeated way of acting"),
            Triple("w05", "CONTROL", "Deliberate command over choices"),
            Triple("w06", "PURPOSE", "The reason something is done"),
            Triple("w07", "MINUTES", "Small units of spent time"),
            Triple("w08", "PRESENT", "Fully in the current moment"),
            Triple("w09", "IMPULSE", "A sudden urge without thought"),
            Triple("w10", "ROUTINE", "A sequence followed regularly"),
            Triple("w11", "FOCUSED", "Giving undivided attention"),
            Triple("w12", "BREATHE", "Slow down with air"),
            Triple("w13", "CHOICES", "Options you actively pick"),
            Triple("w14", "RESTFUL", "Calm and restoring energy"),
            Triple("w15", "MINDFUL", "Aware of what you are doing"),
            Triple("w16", "THOUGHT", "An idea formed in the mind"),
            Triple("w17", "REFLECT", "Think back carefully"),
            Triple("w18", "MEANING", "What something truly matters for"),
            Triple("w19", "QUALITY", "Value over quantity"),
            Triple("w20", "PATIENT", "Willing to wait calmly"),
            Triple("w21", "COURAGE", "Strength to step away"),
            Triple("w22", "HONESTY", "Being truthful with yourself"),
            Triple("w23", "GRAVITY", "Weight and seriousness"),
            Triple("w24", "COMPASS", "Tool that shows direction"),
        )
    }
}
