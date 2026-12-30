package com.why.app.domain.challenge

import com.why.app.domain.model.ChallengeInstance
import com.why.app.domain.model.ChallengeResult
import kotlin.random.Random

/**
 * Normalizes mobile-keyboard typing quirks so valid answers match reliably:
 * - middle dot (·) and NBSP treated as normal spaces
 * - smart/curly quotes & apostrophes mapped to ASCII
 * - en-dash, em-dash, and minus sign mapped to ASCII hyphen (-)
 * - multiplication sign (×) mapped to x
 * - repeated spaces collapsed and trimmed
 */
internal fun normalizeTypedPhrase(input: String): String =
    input
        .replace('\u00B7', ' ') // middle dot ·
        .replace('\u00A0', ' ') // non-breaking space
        .replace('\u2018', '\'')
        .replace('\u2019', '\'')
        .replace('\u201C', '"')
        .replace('\u201D', '"')
        .replace('\u2014', '-') // em-dash —
        .replace('\u2013', '-') // en-dash –
        .replace('\u2212', '-') // minus −
        .replace('\u00D7', 'x') // multiplication ×
        .replace(Regex("\\s+"), " ")
        .trim()

/**
 * Level 1: Short phrases with deliberate punctuation to slow mindless tapping.
 */
class PunctuatedTypingProvider(
    private val random: Random = Random.Default,
) : ChallengeProvider {

    override val id: String = PROVIDER_ID
    override val supportedLevels: Set<Int> = setOf(1)

    override fun generate(level: Int, excludeIds: Set<String>): ChallengeInstance {
        val candidates = PHRASES.filterNot { "${PROVIDER_ID}:${it.first}" in excludeIds }
            .ifEmpty { PHRASES }
        val (key, phrase) = candidates[random.nextInt(candidates.size)]

        return ChallengeInstance(
            id = "${PROVIDER_ID}:$key",
            providerId = PROVIDER_ID,
            level = level,
            prompt = phrase,
            hint = "Type exactly (punctuation & case). Each · represents a space.",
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
            ChallengeResult.Failed("Match every letter, punctuation mark, and space (·).")
        }
    }

    companion object {
        const val PROVIDER_ID = "punctuated_typing"

        private val PHRASES: List<Pair<String, String>> = listOf(
            "p01" to "Pause; breathe: choose intentionally.",
            "p02" to "Wait - is this worth my next 10 minutes?",
            "p03" to "Don't scroll by habit; decide & act!",
            "p04" to "My time matters: focus, then rest.",
            "p05" to "Stop (briefly); ask: \"Why now?\"",
            "p06" to "Check, finish, exit - not endless drift.",
            "p07" to "One task first; the feed can wait!",
            "p08" to "Am I bored, tired, or truly curious?",
            "p09" to "Intent > impulse: keep my focus sharp.",
            "p10" to "Read carefully; don't skim past thought.",
            "p11" to "Quiet mind; clear choice; calm exit.",
            "p12" to "Less noise, more signal - stay present.",
            "p13" to "Is this urgent, or just loud?",
            "p14" to "Attention is finite; spend it well!",
            "p15" to "Think once, act once - avoid the loop.",
            "p16" to "What's the exact goal for this visit?",
            "p17" to "Not now, maybe later; back to work.",
            "p18" to "Small friction creates space: use it.",
            "p19" to "Do I need this, or just a break?",
            "p20" to "Clear reason, set timer - no autopilot.",
        )
    }
}
