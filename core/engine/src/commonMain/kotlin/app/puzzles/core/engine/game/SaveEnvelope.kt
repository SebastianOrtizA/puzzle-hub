package app.puzzles.core.engine.game

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/** On-disk wrapper of one game save: `{format, gameId, saveVersion, generatorVersion, payload}`. */
@Serializable
data class SaveEnvelope(val format: Int, val gameId: String, val saveVersion: Int, val generatorVersion: Int, val payload: JsonElement) {
    companion object {
        const val FORMAT = 1
    }
}

/** Payload of an envelope: initial state + action log + cursor (see [History]). */
@Serializable
data class SavedHistory<S, A>(val initial: S, val actions: List<A>, val cursor: Int)

sealed interface LoadResult<out S : Any, out A : Any> {
    /** [migratedFrom] is the save version found on disk when it was older than the engine's. */
    data class Loaded<S : Any, A : Any>(val history: History<S, A>, val migratedFrom: Int? = null) : LoadResult<S, A>

    /** Unreadable or incompatible. The caller moves the file to `saves/broken/` and starts fresh. */
    data class Broken(val reason: String) : LoadResult<Nothing, Nothing>
}

@Suppress("ImplicitDefaultLocale") // detekt mistakes the `format` property for String.format
object SaveCodec {
    private val json = Json { encodeDefaults = true }

    fun <S : Any, A : Any> encode(engine: GameEngine<S, A, *>, history: History<S, A>): String {
        val saved = SavedHistory(history.initial, history.actions, history.cursor)
        val payload = json.encodeToJsonElement(SavedHistory.serializer(engine.stateSerializer, engine.actionSerializer), saved)
        val envelope = SaveEnvelope(SaveEnvelope.FORMAT, engine.id.value, engine.saveVersion, engine.generatorVersion, payload)
        return json.encodeToString(SaveEnvelope.serializer(), envelope)
    }

    fun <S : Any, A : Any> decode(engine: GameEngine<S, A, *>, text: String): LoadResult<S, A> = try {
        val env = json.decodeFromString(SaveEnvelope.serializer(), text)
        when {
            env.format != SaveEnvelope.FORMAT -> LoadResult.Broken("unknown format ${env.format}")
            env.gameId != engine.id.value -> LoadResult.Broken("save is for game ${env.gameId}")
            env.saveVersion > engine.saveVersion -> LoadResult.Broken("save version ${env.saveVersion} is newer than ${engine.saveVersion}")
            env.saveVersion < 1 -> LoadResult.Broken("invalid save version ${env.saveVersion}")
            else -> {
                var payload = env.payload
                for (v in env.saveVersion until engine.saveVersion) payload = engine.migrate(v, payload)
                val saved = json.decodeFromJsonElement(SavedHistory.serializer(engine.stateSerializer, engine.actionSerializer), payload)
                val history = History.restore(engine, saved.initial, saved.actions, saved.cursor)
                LoadResult.Loaded(history, env.saveVersion.takeIf { it < engine.saveVersion })
            }
        }
    } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
        // Corrupt JSON, schema mismatch, bad cursor or a failing migration: all mean "broken".
        LoadResult.Broken(e.message ?: e::class.simpleName ?: "unreadable")
    }
}
