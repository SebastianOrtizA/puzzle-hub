package app.puzzles.games.codebreaker

import app.puzzles.games.codebreaker.generators.v1.Level
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Difficulty(val level: Int) {
    @SerialName("easy")
    EASY(Level.EASY),

    @SerialName("medium")
    MEDIUM(Level.MEDIUM),

    @SerialName("hard")
    HARD(Level.HARD),
    ;

    /** Pegs in the code. */
    val pegs: Int get() = Level.PEGS[level]

    /** Colours to pick from, ids 0 until [colours]. */
    val colours: Int get() = Level.COLOURS[level]

    /** Whether a colour may appear more than once in the code (and in a guess). */
    val repeats: Boolean get() = Level.REPEATS[level]

    val maxGuesses: Int get() = Level.GUESSES[level]
}

/** How a guess scores: [exact] pegs are the right colour in the right place, [misplaced] the right colour in the wrong place. */
@Serializable
data class Feedback(@SerialName("exact") val exact: Int, @SerialName("misplaced") val misplaced: Int)

/** [secret] is the hidden code, [guesses] the codes tried so far, oldest first. */
@Serializable
data class CodeBreakerState(
    @SerialName("difficulty") val difficulty: Difficulty,
    @SerialName("secret") val secret: List<Int>,
    @SerialName("guesses") val guesses: List<List<Int>> = emptyList(),
) {
    val isCracked: Boolean get() = guesses.lastOrNull() == secret

    /** All guesses are used and the last one was not the code. */
    val isLost: Boolean get() = !isCracked && guesses.size >= difficulty.maxGuesses

    val feedback: List<Feedback> get() = guesses.map { CodeBreakerEngine.feedback(secret, it, difficulty.colours) }
}

@Serializable
data class CodeBreakerConfig(val difficulty: Difficulty = Difficulty.EASY)

@Serializable
sealed interface CodeBreakerAction {
    /** Tries [pegs], one colour id per peg. */
    @Serializable
    @SerialName("guess")
    data class Guess(@SerialName("pegs") val pegs: List<Int>) : CodeBreakerAction
}
