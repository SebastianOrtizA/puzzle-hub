package app.puzzles.games.codebreaker

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.GameId
import app.puzzles.core.engine.game.Hint
import app.puzzles.core.engine.game.Reduction
import app.puzzles.games.codebreaker.generators.v1.CodeGeneratorV1
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

/** Crack a hidden code of coloured pegs; every guess is scored. Solved when a guess is the code, lost when the guesses run out. */
object CodeBreakerEngine : GameEngine<CodeBreakerState, CodeBreakerAction, CodeBreakerConfig> {
    const val HINT = "codebreaker_hint_try"

    override val id = GameId("codebreaker")
    override val generatorVersion = 1
    override val saveVersion = 1
    override val stateSerializer: KSerializer<CodeBreakerState> = CodeBreakerState.serializer()
    override val actionSerializer: KSerializer<CodeBreakerAction> = CodeBreakerAction.serializer()

    override fun newGame(config: CodeBreakerConfig, seed: Long, isActive: () -> Boolean): CodeBreakerState =
        CodeBreakerState(config.difficulty, CodeGeneratorV1.generate(config.difficulty.level, seed).toList())

    /** Scores [guess] against [secret]; both hold colour ids below [colours]. */
    fun feedback(secret: List<Int>, guess: List<Int>, colours: Int): Feedback {
        var exact = 0
        val inSecret = IntArray(colours)
        val inGuess = IntArray(colours)
        for (i in secret.indices) {
            if (secret[i] == guess[i]) {
                exact++
            } else {
                inSecret[secret[i]]++
                inGuess[guess[i]]++
            }
        }
        return Feedback(exact, (0 until colours).sumOf { minOf(inSecret[it], inGuess[it]) })
    }

    override fun reduce(state: CodeBreakerState, action: CodeBreakerAction): Reduction<CodeBreakerState> {
        val pegs = (action as CodeBreakerAction.Guess).pegs
        val d = state.difficulty
        val error = when {
            state.isCracked || state.isLost -> "codebreaker_error_game_over"
            pegs.size != d.pegs || pegs.any { it !in 0 until d.colours } -> "codebreaker_error_bad_code"
            !d.repeats && pegs.toSet().size != pegs.size -> "codebreaker_error_repeat"
            else -> null
        }
        if (error != null) return Reduction(state, listOf(GameEvent.Rejected(error)))
        val next = state.copy(guesses = state.guesses + listOf(pegs))
        val events = buildList {
            add(GameEvent.Moved)
            if (next.isCracked) {
                add(GameEvent.Won)
            } else if (next.isLost) {
                add(GameEvent.Lost)
            }
        }
        return Reduction(next, events)
    }

    override fun isSolved(state: CodeBreakerState): Boolean = state.isCracked

    /** Every code the rules allow, in order. */
    private fun codes(d: Difficulty): Sequence<List<Int>> = sequence {
        val code = IntArray(d.pegs)
        while (true) {
            if (d.repeats || code.toSet().size == code.size) yield(code.toList())
            var i = d.pegs - 1
            while (i >= 0 && code[i] == d.colours - 1) code[i--] = 0
            if (i < 0) break
            code[i]++
        }
    }

    /** The first code that fits everything learned so far: a guess that could still be the answer. */
    override fun hint(state: CodeBreakerState): Hint<CodeBreakerAction>? {
        val d = state.difficulty
        val known = state.guesses.zip(state.feedback)
        val code = codes(d).firstOrNull { c -> known.all { (g, f) -> feedback(c, g, d.colours) == f } }
        return if (state.isCracked || state.isLost || code == null) null else Hint(CodeBreakerAction.Guess(code), HINT, emptyList())
    }

    /** The grid is the guesses, one row each, one column per peg. */
    override fun describe(state: CodeBreakerState, focus: CellRef?): A11yModel {
        val d = state.difficulty
        val summary = when {
            state.isCracked -> A11yText("codebreaker_a11y_cracked", listOf(state.guesses.size))
            state.isLost -> A11yText("codebreaker_a11y_lost", listOf(d.maxGuesses))
            else -> A11yText("codebreaker_a11y_summary", listOf(d.pegs, d.colours, state.guesses.size, d.maxGuesses))
        }
        val text = focus?.takeIf { it.row in state.guesses.indices && it.col in 0 until d.pegs }?.let {
            A11yText("codebreaker_a11y_peg", listOf(it.row + 1, it.col + 1, state.guesses[it.row][it.col] + 1))
        }
        return A11yModel(summary, text)
    }

    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations from $from")
}
