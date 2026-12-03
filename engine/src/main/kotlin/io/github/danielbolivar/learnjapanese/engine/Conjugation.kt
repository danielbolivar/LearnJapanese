package io.github.danielbolivar.learnjapanese.engine

/** What a piece of a conjugated word adds to its dictionary form. The app names each one in plain words. */
enum class Inflection {
    /** 〜て / 〜で: links to what follows. */
    TeForm,
    Past,
    /** 〜ます / 〜です. */
    Polite,
    Negative,
    /** 〜たい. */
    Want,
    /** 〜ている / 〜てる: going on now, or a lasting state. */
    Ongoing,
    /** 〜てください. */
    Request,
    /** 〜てみる. */
    Try,
    /** 〜てくれる / 〜てもらう / 〜てあげる. */
    Favor,
    /** 〜てしまう / 〜ちゃう. */
    Completion,
    /** 〜ておく / 〜とく. */
    InAdvance,
    /** 〜てある. */
    LeftDone,
    /** 〜てくる. */
    TowardHere,
    /** 〜ていく / 〜てく. */
    OnwardFromHere,
    /** 〜ば / 〜たら. */
    Conditional,
    /** 〜ながら. */
    While,
    /** 〜たり. */
    Listing,
    /** 〜れる / 〜られる. */
    PassiveOrPotential,
    /** 〜せる / 〜させる. */
    Causative,
    /** らしい. */
    Hearsay,
    /** べき. */
    Should,
    /** 〜てらっしゃる / 〜はる. */
    Respectful,
}

/**
 * A conjugated word as it appears in a sentence (見ました), the dictionary form it comes from (見る), and what
 * each added piece means, in order and without repeats.
 */
data class ConjugatedForm(
    val surface: String,
    val reading: String,
    val dictionaryForm: String,
    val inflections: List<Inflection>,
    /** What the whole form means, per app language code ("vi, miré"); empty when the bundle doesn't say. */
    val meanings: Map<String, String> = emptyMap(),
    /** What the dictionary form means ("to see"), whichever piece was tapped. */
    val dictionaryMeanings: Map<String, String> = emptyMap(),
    /** The dictionary form's reading (みる). */
    val dictionaryReading: String = "",
)

/**
 * Groups a verb or adjective with the pieces that conjugate it. The bundle splits 見ました into 見 + まし + た;
 * this puts them back together so a tapped piece can show the whole word.
 */
internal class Conjugations(content: ContentSource, private val dictionary: Dictionary) {
    private val classes by lazy { content.words().associate { it.id.value to it.partOfSpeech.ifEmpty { it.wordClass } } }
    private val meanings by lazy { content.formMeanings().associate { (it.surface to it.wordId.value) to it.meanings } }

    /** The conjugated word that the token at [index] belongs to, or null when it is a plain word. */
    fun formAt(tokens: List<Token>, index: Int): ConjugatedForm? {
        val span = spans(tokens).firstOrNull { index in it } ?: return null
        val pieces = tokens.subList(span.first, span.last + 1)
        val headIndex = pieces.indexOfFirst { isHead(it) }
        val head = pieces[headIndex]
        val headEntry = dictionary.entryFor(head)
        val headForm = headEntry?.headword ?: head.surface
        val before = pieces.take(headIndex)
        val dictionaryForm = before.joinToString("") { it.surface } + headForm
        val surface = pieces.joinToString("") { it.surface }
        if (pieces.size == 1 && surface == dictionaryForm) return null
        return ConjugatedForm(
            surface = surface,
            reading = pieces.joinToString("") { it.reading },
            dictionaryForm = dictionaryForm,
            inflections = inflections(pieces.drop(headIndex + 1)),
            meanings = meanings[surface to id(head)].orEmpty(),
            dictionaryMeanings = headEntry?.glosses.orEmpty(),
            dictionaryReading = before.joinToString("") { it.reading } + (headEntry?.reading ?: head.reading),
        )
    }

    /**
     * Every conjugated word of a sentence: the token indexes it covers and what its endings add, so a sentence's
     * grammar can be explained before it is heard ([GrammarNotes]).
     */
    fun formsIn(tokens: List<Token>): List<Pair<IntRange, List<Inflection>>> =
        spans(tokens).map { span ->
            val pieces = tokens.subList(span.first, span.last + 1)
            span to inflections(pieces.drop(pieces.indexOfFirst { isHead(it) } + 1))
        }

    /** The conjugated word whose verb or adjective is the token at [index]; null when it is not one, or plain. */
    fun formOfHead(tokens: List<Token>, index: Int): ConjugatedForm? =
        if (index in tokens.indices && isHead(tokens[index])) formAt(tokens, index) else null

    /** Index ranges of the conjugated words in a sentence. */
    private fun spans(tokens: List<Token>): List<IntRange> {
        val out = mutableListOf<IntRange>()
        var i = 0
        while (i < tokens.size) {
            if (!isHead(tokens[i])) {
                i++
                continue
            }
            // 勉強 + し + ます: a noun that takes する belongs to it.
            val start = if (id(tokens[i]) == "為る" && i > 0 && cls(tokens[i - 1]).contains("サ変")) i - 1 else i
            var end = i
            while (end + 1 < tokens.size && attaches(tokens[end], tokens[end + 1])) end++
            out += start..end
            i = end + 1
        }
        return out
    }

    private fun id(token: Token) = token.wordId?.value

    private fun cls(token: Token) = id(token)?.let(classes::get).orEmpty()

    private fun isHead(token: Token) = cls(token).startsWith("動詞") || cls(token).startsWith("形容詞")

    private fun attaches(previous: Token, token: Token): Boolean {
        val id = id(token) ?: return false
        return when {
            id in COPULAS -> id == "です"
            cls(token).startsWith("助動詞") -> true
            id in ENDINGS -> true
            id(previous) == "て" && id in AFTER_TE -> true
            id == "無い" -> true
            else -> false
        }
    }

    private fun inflections(pieces: List<Token>): List<Inflection> {
        val out = mutableListOf<Inflection>()
        pieces.forEachIndexed { i, piece ->
            val next = pieces.getOrNull(i + 1)?.let(::id)
            val found = when (id(piece)) {
                // A て that a helper verb follows is named by the helper (〜てください is a request).
                "て" -> if (next in AFTER_TE) null else Inflection.TeForm
                "た" -> if (piece.surface.startsWith("たら") || piece.surface.startsWith("だら")) Inflection.Conditional else Inflection.Past
                "ます", "です" -> Inflection.Polite
                "ない", "無い", "ず", "へん" -> Inflection.Negative
                "たい" -> Inflection.Want
                "てる", "居る" -> Inflection.Ongoing
                "下さる" -> Inflection.Request
                "見る" -> Inflection.Try
                "呉れる", "貰う", "上げる" -> Inflection.Favor
                "仕舞う", "ちゃう" -> Inflection.Completion
                "置く", "とく" -> Inflection.InAdvance
                "有る" -> Inflection.LeftDone
                "来る" -> Inflection.TowardHere
                "行く", "てく" -> Inflection.OnwardFromHere
                "ば" -> Inflection.Conditional
                "ながら" -> Inflection.While
                "たり" -> Inflection.Listing
                "れる", "られる" -> Inflection.PassiveOrPotential
                "せる", "させる" -> Inflection.Causative
                "らしい" -> Inflection.Hearsay
                "べし" -> Inflection.Should
                "てらっしゃる", "はる" -> Inflection.Respectful
                else -> null
            }
            if (found != null && found !in out) out += found
        }
        return out
    }

    private companion object {
        val COPULAS = setOf("です", "だ", "じゃ")
        val ENDINGS = setOf("て", "ば", "ながら", "たり")
        val AFTER_TE = setOf("居る", "有る", "仕舞う", "置く", "見る", "行く", "来る", "下さる", "呉れる", "貰う", "上げる")
    }
}
