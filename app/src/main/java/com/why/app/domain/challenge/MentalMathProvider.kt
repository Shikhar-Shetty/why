package com.why.app.domain.challenge

import com.why.app.domain.model.ChallengeInstance
import com.why.app.domain.model.ChallengeResult
import kotlin.random.Random

/**
 * Level 3: Mental math and number pattern puzzles generated dynamically for near-infinite variety.
 */
class MentalMathProvider(
    private val random: Random = Random.Default,
) : ChallengeProvider {

    override val id: String = PROVIDER_ID
    override val supportedLevels: Set<Int> = setOf(3)

    override fun generate(level: Int, excludeIds: Set<String>): ChallengeInstance {
        repeat(10) {
            val candidate = buildRandomPuzzle(level)
            if (candidate.id !in excludeIds) {
                return candidate
            }
        }
        return buildRandomPuzzle(level)
    }

    override fun verify(instance: ChallengeInstance, submission: String): ChallengeResult {
        val cleaned = submission.trim()
        return if (cleaned == instance.expectedAnswer) {
            ChallengeResult.Passed
        } else {
            ChallengeResult.Failed("Check the arithmetic and enter the exact number.")
        }
    }

    private fun buildRandomPuzzle(level: Int): ChallengeInstance {
        return when (random.nextInt(3)) {
            0 -> {
                // (a × b) - c
                val a = random.nextInt(11, 20)
                val b = random.nextInt(3, 8)
                val c = random.nextInt(6, 25)
                val answer = (a * b) - c
                ChallengeInstance(
                    id = "$PROVIDER_ID:mul_${a}_${b}_$c",
                    providerId = PROVIDER_ID,
                    level = level,
                    prompt = "($a × $b) − $c = ?",
                    hint = "Solve the multiplication first, then subtract.",
                    expectedAnswer = answer.toString(),
                    metadata = mapOf("mode" to "math"),
                )
            }
            1 -> {
                // Arithmetic + growing step sequence: find next number
                val start = random.nextInt(2, 15)
                val step1 = random.nextInt(2, 6)
                val diff = random.nextInt(1, 4)
                val n1 = start
                val n2 = n1 + step1
                val n3 = n2 + step1 + diff
                val n4 = n3 + step1 + diff * 2
                val answer = n4 + step1 + diff * 3
                ChallengeInstance(
                    id = "$PROVIDER_ID:seq_${start}_${step1}_$diff",
                    providerId = PROVIDER_ID,
                    level = level,
                    prompt = "$n1,  $n2,  $n3,  $n4,  ?",
                    hint = "Look at how the gap between numbers grows each step.",
                    expectedAnswer = answer.toString(),
                    metadata = mapOf("mode" to "math"),
                )
            }
            else -> {
                // a + (b × c) - d
                val a = random.nextInt(12, 40)
                val b = random.nextInt(4, 10)
                val c = random.nextInt(3, 9)
                val d = random.nextInt(5, 18)
                val answer = a + (b * c) - d
                ChallengeInstance(
                    id = "$PROVIDER_ID:mix_${a}_${b}_${c}_$d",
                    providerId = PROVIDER_ID,
                    level = level,
                    prompt = "$a + ($b × $c) − $d = ?",
                    hint = "Multiply inside parentheses first.",
                    expectedAnswer = answer.toString(),
                    metadata = mapOf("mode" to "math"),
                )
            }
        }
    }

    companion object {
        const val PROVIDER_ID = "mental_math"
    }
}
