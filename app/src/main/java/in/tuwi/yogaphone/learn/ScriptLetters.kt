package `in`.tuwi.yogaphone.learn

/** Writing systems offered by the learn-letters feature. */
enum class LearnScript(val label: String) {
    HIRAGANA("Japanese hiragana"),
    DEVANAGARI("Devanagari"),
    GREEK("Greek")
}

/** A single letter: [glyph] is what is shown, [sound] is what it sounds like. */
data class Letter(val glyph: String, val sound: String)

/** Static letter tables, one per [LearnScript]. */
object ScriptLetters {

    private val hiragana = listOf(
        Letter("あ", "a"),
        Letter("い", "i"),
        Letter("う", "u"),
        Letter("え", "e"),
        Letter("お", "o"),
        Letter("か", "ka"),
        Letter("き", "ki"),
        Letter("く", "ku"),
        Letter("け", "ke"),
        Letter("こ", "ko"),
        Letter("さ", "sa"),
        Letter("し", "shi"),
        Letter("す", "su"),
        Letter("せ", "se"),
        Letter("そ", "so"),
        Letter("た", "ta"),
        Letter("ち", "chi"),
        Letter("つ", "tsu"),
        Letter("て", "te"),
        Letter("と", "to"),
        Letter("な", "na"),
        Letter("に", "ni"),
        Letter("ぬ", "nu"),
        Letter("ね", "ne"),
        Letter("の", "no"),
        Letter("は", "ha"),
        Letter("ひ", "hi"),
        Letter("ふ", "fu"),
        Letter("へ", "he"),
        Letter("ほ", "ho"),
        Letter("ま", "ma"),
        Letter("み", "mi"),
        Letter("む", "mu"),
        Letter("め", "me"),
        Letter("も", "mo"),
        Letter("や", "ya"),
        Letter("ゆ", "yu"),
        Letter("よ", "yo"),
        Letter("ら", "ra"),
        Letter("り", "ri"),
        Letter("る", "ru"),
        Letter("れ", "re"),
        Letter("ろ", "ro"),
        Letter("わ", "wa"),
        Letter("を", "wo"),
        Letter("ん", "n")
    )

    private val devanagari = listOf(
        Letter("अ", "a"),
        Letter("आ", "aa"),
        Letter("इ", "i"),
        Letter("ई", "ee"),
        Letter("उ", "u"),
        Letter("ऊ", "oo"),
        Letter("ऋ", "ri"),
        Letter("ए", "e"),
        Letter("ऐ", "ai"),
        Letter("ओ", "o"),
        Letter("औ", "au"),
        Letter("क", "ka"),
        Letter("ख", "kha"),
        Letter("ग", "ga"),
        Letter("घ", "gha"),
        Letter("ङ", "nga"),
        Letter("च", "cha"),
        Letter("छ", "chha"),
        Letter("ज", "ja"),
        Letter("झ", "jha"),
        Letter("ञ", "nya"),
        Letter("ट", "Ta"),
        Letter("ठ", "Tha"),
        Letter("ड", "Da"),
        Letter("ढ", "Dha"),
        Letter("ण", "Na"),
        Letter("त", "ta"),
        Letter("थ", "tha"),
        Letter("द", "da"),
        Letter("ध", "dha"),
        Letter("न", "na"),
        Letter("प", "pa"),
        Letter("फ", "pha"),
        Letter("ब", "ba"),
        Letter("भ", "bha"),
        Letter("म", "ma"),
        Letter("य", "ya"),
        Letter("र", "ra"),
        Letter("ल", "la"),
        Letter("व", "va"),
        Letter("श", "sha"),
        Letter("ष", "Sha"),
        Letter("स", "sa"),
        Letter("ह", "ha")
    )

    private val greek = listOf(
        Letter("α", "alpha"),
        Letter("β", "beta"),
        Letter("γ", "gamma"),
        Letter("δ", "delta"),
        Letter("ε", "epsilon"),
        Letter("ζ", "zeta"),
        Letter("η", "eta"),
        Letter("θ", "theta"),
        Letter("ι", "iota"),
        Letter("κ", "kappa"),
        Letter("λ", "lambda"),
        Letter("μ", "mu"),
        Letter("ν", "nu"),
        Letter("ξ", "xi"),
        Letter("ο", "omicron"),
        Letter("π", "pi"),
        Letter("ρ", "rho"),
        Letter("σ", "sigma"),
        Letter("τ", "tau"),
        Letter("υ", "upsilon"),
        Letter("φ", "phi"),
        Letter("χ", "chi"),
        Letter("ψ", "psi"),
        Letter("ω", "omega")
    )

    /** The full ordered table for [script]. */
    fun letters(script: LearnScript): List<Letter> = when (script) {
        LearnScript.HIRAGANA -> hiragana
        LearnScript.DEVANAGARI -> devanagari
        LearnScript.GREEK -> greek
    }
}
