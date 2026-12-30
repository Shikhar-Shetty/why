package com.why.app.domain.challenge

import com.why.app.domain.model.ChallengeInstance
import com.why.app.domain.model.ChallengeResult
import kotlin.random.Random

/**
 * Level 4: Memory sequence recall.
 * The UI briefly flashes [ChallengeInstance.prompt] (e.g. "K7-3M-9"), hides it,
 * and asks the user to reproduce the sequence in exact order.
 */
class MemorySequenceProvider(
    private val random: Random = Random.Default,
) : ChallengeProvider {

    override val id: String = PROVIDER_ID
    override val supportedLevels: Set<Int> = setOf(4)

    override fun generate(level: Int, excludeIds: Set<String>): ChallengeInstance {
        repeat(10) {
            val seq = buildSequence()
            val id = "$PROVIDER_ID:$seq"
            if (id !in excludeIds) {
                return createInstance(id, level, seq)
            }
        }
        val seq = buildSequence()
        return createInstance("$PROVIDER_ID:$seq", level, seq)
    }

    override fun verify(instance: ChallengeInstance, submission: String): ChallengeResult {
        val normalizedSubmission = submission.trim().uppercase().replace(" ", "").replace("-", "")
        val normalizedExpected = instance.expectedAnswer.uppercase().replace(" ", "").replace("-", "")
        return if (normalizedSubmission == normalizedExpected) {
            ChallengeResult.Passed
        } else {
            ChallengeResult.Failed("Sequence did not match. Tap Replay to view it again.")
        }
    }

    private fun buildSequence(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            repeat(SEQUENCE_LENGTH) {
                append(alphabet[random.nextInt(alphabet.length)])
            }
        }
    }

    private fun createInstance(id: String, level: Int, sequence: String): ChallengeInstance {
        val display = sequence.chunked(3).joinToString("  ")
        return ChallengeInstance(
            id = id,
            providerId = PROVIDER_ID,
            level = level,
            prompt = display,
            hint = "Memorize the 6 characters. They will hide automatically.",
            expectedAnswer = sequence,
            metadata = mapOf(
                "mode" to "memory",
                "flash_millis" to "4000",
            ),
        )
    }

    companion object {
        const val PROVIDER_ID = "memory_sequence"
        const val SEQUENCE_LENGTH = 6
    }
}
