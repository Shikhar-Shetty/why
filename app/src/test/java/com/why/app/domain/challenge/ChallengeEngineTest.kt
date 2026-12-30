package com.why.app.domain.challenge

import com.why.app.domain.model.ChallengeResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChallengeEngineTest {

    private val engine = ChallengeEngine.default(random = Random(42))

    @Test
    fun allFiveLevels_generateValidChallengesAndVerifyCorrectAnswer() {
        for (level in 1..5) {
            val result = engine.generateForLevel(level)
            assertTrue("Expected success for level $level", result is ChallengeGenerationResult.Success)
            val instance = (result as ChallengeGenerationResult.Success).instance
            assertEquals(level, instance.level)

            val passResult = engine.verify(instance, instance.expectedAnswer)
            assertEquals(ChallengeResult.Passed, passResult)

            val failResult = engine.verify(instance, "__wrong__")
            assertTrue(failResult is ChallengeResult.Failed)
        }
    }

    @Test
    fun generateForLevel_excludesRecentIdsWhenAlternativesExist() {
        val first = (engine.generateForLevel(1) as ChallengeGenerationResult.Success).instance
        val second = (engine.generateForLevel(1, excludeIds = setOf(first.id)) as ChallengeGenerationResult.Success).instance
        assertNotEquals(first.id, second.id)
    }

    @Test
    fun missingProvider_returnsExplicitFailureNeverSilentlyBypasses() {
        val emptyEngine = ChallengeEngine(providers = emptyList())
        val result = emptyEngine.generateForLevel(level = 1)
        assertTrue(result is ChallengeGenerationResult.Failure)
    }

    @Test
    fun memorySequenceVerify_ignoresCaseAndSpaces() {
        val provider = MemorySequenceProvider(Random(7))
        val instance = provider.generate(level = 4, excludeIds = emptySet())
        val spacedLower = instance.expectedAnswer.lowercase().chunked(3).joinToString(" - ")
        assertEquals(ChallengeResult.Passed, provider.verify(instance, spacedLower))
    }

    @Test
    fun wordUnscramble_producesScrambledPromptDifferentFromWord() {
        val provider = WordUnscrambleProvider(Random(99))
        val instance = provider.generate(level = 2, excludeIds = emptySet())
        val normalizedPrompt = instance.prompt.replace(" ", "").lowercase()
        assertNotEquals(instance.expectedAnswer, normalizedPrompt)
    }

    @Test
    fun typedPhraseVerify_normalizesSmartQuotesDashesAndMiddleDots() {
        val provider = PunctuatedTypingProvider(Random(1))
        val instance = provider.generate(level = 1, excludeIds = emptySet()).copy(
            expectedAnswer = "Wait - don't \"scroll\" now!",
        )
        val phoneKeyboardInput = "Wait·—·don\u2019t·\u201Cscroll\u201D·now! "
        assertEquals(ChallengeResult.Passed, provider.verify(instance, phoneKeyboardInput))
    }
}
