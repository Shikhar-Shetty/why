package com.why.app.domain.challenge

import com.why.app.domain.model.ChallengeInstance
import com.why.app.domain.model.ChallengeResult

/**
 * Contract for pluggable challenge types.
 * Challenge providers must remain stateless regarding session lifecycle and escalation.
 */
interface ChallengeProvider {
    val id: String
    val supportedLevels: Set<Int>

    /**
     * Produces a challenge for [level], avoiding IDs in [excludeIds] whenever possible.
     */
    fun generate(level: Int, excludeIds: Set<String>): ChallengeInstance

    /**
     * Validates [submission] against [instance].
     */
    fun verify(instance: ChallengeInstance, submission: String): ChallengeResult
}

sealed interface ChallengeGenerationResult {
    data class Success(val instance: ChallengeInstance) : ChallengeGenerationResult
    data class Failure(val message: String) : ChallengeGenerationResult
}
