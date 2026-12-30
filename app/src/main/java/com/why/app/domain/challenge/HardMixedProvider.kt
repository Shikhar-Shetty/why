package com.why.app.domain.challenge

import com.why.app.domain.model.ChallengeInstance
import com.why.app.domain.model.ChallengeResult
import kotlin.random.Random

/**
 * Level 5: Hard mixed-case punctuated phrases containing numbers, brackets, and symbols.
 */
class HardMixedProvider(
    private val random: Random = Random.Default,
) : ChallengeProvider {

    override val id: String = PROVIDER_ID
    override val supportedLevels: Set<Int> = setOf(5)

    override fun generate(level: Int, excludeIds: Set<String>): ChallengeInstance {
        val candidates = HARD_PHRASES.filterNot { "${PROVIDER_ID}:${it.first}" in excludeIds }
            .ifEmpty { HARD_PHRASES }
        val (key, phrase) = candidates[random.nextInt(candidates.size)]

        return ChallengeInstance(
            id = "${PROVIDER_ID}:$key",
            providerId = PROVIDER_ID,
            level = level,
            prompt = phrase,
            hint = "Exact match: case, numbers, and symbols. Each · represents a space.",
            expectedAnswer = phrase,
            metadata = mapOf("mode" to "typing"),
        )
    }

    override fun verify(instance: ChallengeInstance, submission: String): ChallengeResult {
        val actual = normalizeTypedPhrase(submission)
        val expected = normalizeTypedPhrase(instance.expectedAnswer)
        return if (actual == expected) {
            ChallengeResult.Passed
        } else {
            ChallengeResult.Failed("Every character, symbol, digit, and space (·) must match.")
        }
    }

    companion object {
        const val PROVIDER_ID = "hard_mixed"

        private val HARD_PHRASES: List<Pair<String, String>> = listOf(
            "h01" to "Stop [L5]: 100% focus > 5% drift; choose!",
            "h02" to "Cost = (time x attention); is it worth #1?",
            "h03" to "Why? Because habits loop @ 3:00pm - break it!",
            "h04" to "Rule #5: pause, verify & exit (no exceptions).",
            "h05" to "Check-in: {goal} != {scroll}; act on purpose!",
            "h06" to "20min lost != 20min rested - step away now.",
            "h07" to "Focus: [1] Breathe; [2] Name it; [3] Leave!",
            "h08" to "Don't trade tomorrow's calm for 30s of noise.",
            "h09" to "Signal/Noise: 1/99 - close the loop & reset.",
            "h10" to "Lvl-5 Check: \"Is this deliberate?\" [Y/N]",
            "h11" to "Attention = $1000/hr; spend < 5% on impulse.",
            "h12" to "Habit -> Trigger -> Loop; break @ Trigger!",
            "h13" to "Still here? Confirm: reason + limit = valid.",
            "h14" to "No autopilot: read, type, pause & decide!",
            "h15" to "Mind > Feed: keep 90% of today intentional.",
            "h16" to "Pause[5]: 3 deep breaths; then ask: \"Done?\"",
            "h17" to "Drift? Exit! Goal? Finish & close cleanly.",
            "h18" to "Final gate (5/5): trade friction for clarity.",
        )
    }
}
