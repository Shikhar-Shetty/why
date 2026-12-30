package com.why.app.domain.challenge

import com.why.app.domain.model.ChallengeInstance
import com.why.app.domain.model.ChallengeResult
import com.why.app.domain.model.EscalationState
import kotlin.random.Random

/**
 * Selects and validates challenges independently of app monitoring and session lifecycle.
 * If no provider can serve a level or a provider throws, returns [ChallengeGenerationResult.Failure]
 * so callers never silently bypass a required challenge.
 */
class ChallengeEngine(
    private val providers: List<ChallengeProvider>,
    private val random: Random = Random.Default,
) {
    private val providersById: Map<String, ChallengeProvider> = providers.associateBy { it.id }

    fun generateForLevel(
        level: Int,
        excludeIds: Set<String> = emptySet(),
    ): ChallengeGenerationResult {
        val clampedLevel = level.coerceIn(EscalationState.MIN_LEVEL, EscalationState.MAX_LEVEL)
        val matching = providers.filter { clampedLevel in it.supportedLevels }
        if (matching.isEmpty()) {
            return ChallengeGenerationResult.Failure("No challenge provider available for level $clampedLevel.")
        }

        return try {
            val selected = matching[random.nextInt(matching.size)]
            val instance = selected.generate(level = clampedLevel, excludeIds = excludeIds)
            ChallengeGenerationResult.Success(instance)
        } catch (ex: Exception) {
            ChallengeGenerationResult.Failure(
                message = ex.message ?: "Unable to create challenge. Please retry or exit.",
            )
        }
    }

    fun verify(instance: ChallengeInstance, submission: String): ChallengeResult {
        val provider = providersById[instance.providerId]
            ?: return ChallengeResult.Failed("Challenge provider unavailable. Please exit and retry.")
        return provider.verify(instance, submission)
    }

    companion object {
        fun default(random: Random = Random.Default): ChallengeEngine = ChallengeEngine(
            providers = listOf(
                PunctuatedTypingProvider(random),
                WordUnscrambleProvider(random),
                MentalMathProvider(random),
                MemorySequenceProvider(random),
                HardMixedProvider(random),
            ),
            random = random,
        )
    }
}
