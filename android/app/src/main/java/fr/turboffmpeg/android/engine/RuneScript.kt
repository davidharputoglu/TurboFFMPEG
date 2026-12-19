package fr.turboffmpeg.android.engine

/**
 * Écriture en runes turciques (U+10C00–U+10C48).
 * Portage Kotlin de RuneScript.java (lui-même portage de TAMGA src/runes.js).
 */
object RuneScript {

    val DEFAULT_WORDS = listOf("TÜRK", "ALLAH", "TÜRKİYE", "MOHAMED S.A.V.", "İSLAM")

    private const val VOWELS_BACK = "aıou"
    private const val VOWELS_FRONT = "eiöü"
    private const val RUNE_A = 0x10C00
    private const val RUNE_I = 0x10C03
    private const val RUNE_O = 0x10C06
    private const val RUNE_OE = 0x10C07

    private val PAIRS: Map<Char, IntArray>
    private val SINGLES: Map<Char, Int>
    private val CLUSTERS: Map<String, Int>
    private val CASE: Map<Char, Char>
    private val ACCENTS: Map<Char, Char>

    init {
        val pairs = HashMap<Char, IntArray>()
        for (c in charArrayOf('b', 'v', 'f', 'w')) pairs[c] = intArrayOf(0x10C09, 0x10C0B)
        pairs['g'] = intArrayOf(0x10C0D, 0x10C0F)
        pairs['ğ'] = intArrayOf(0x10C0D, 0x10C0F)
        pairs['d'] = intArrayOf(0x10C11, 0x10C13)
        pairs['y'] = intArrayOf(0x10C16, 0x10C18)
        pairs['l'] = intArrayOf(0x10C1E, 0x10C20)
        pairs['n'] = intArrayOf(0x10C23, 0x10C24)
        pairs['r'] = intArrayOf(0x10C3A, 0x10C3C)
        pairs['s'] = intArrayOf(0x10C3D, 0x10C3E)
        pairs['ş'] = intArrayOf(0x10C3F, 0x10C41)
        pairs['t'] = intArrayOf(0x10C43, 0x10C45)
        PAIRS = pairs

        SINGLES = mapOf(
            'm' to 0x10C22, 'p' to 0x10C2F, 'ç' to 0x10C32, 'c' to 0x10C32,
            'j' to 0x10C32, 'z' to 0x10C14
        )
        CLUSTERS = mapOf(
            "nt" to 0x10C26, "lt" to 0x10C21, "nç" to 0x10C28, "ng" to 0x10C2D, "ny" to 0x10C2A
        )
        CASE = mapOf(
            'İ' to 'i', 'I' to 'i', 'Ö' to 'ö', 'Ü' to 'ü', 'Ç' to 'ç', 'Ş' to 'ş', 'Ğ' to 'ğ',
            'Â' to 'a', 'â' to 'a', 'Î' to 'i', 'î' to 'i', 'Û' to 'u', 'û' to 'u'
        )
        val accents = HashMap<Char, Char>()
        val rows = arrayOf(
            "e" to "éèêëəäæ", "a" to "àáãå", "i" to "íìï", "o" to "óòôõ",
            "ö" to "œø", "u" to "úù", "y" to "ÿý", "n" to "ñ"
        )
        for ((target, chars) in rows) for (c in chars) accents[c] = target[0]
        ACCENTS = accents
    }

    fun hasRunes(text: String?): Boolean =
        text != null && text.codePoints().anyMatch { it in 0x10C00..0x10C4F }

    private fun isVowel(ch: Char): Boolean = VOWELS_BACK.indexOf(ch) >= 0 || VOWELS_FRONT.indexOf(ch) >= 0

    private fun isK(ch: Char): Boolean = ch == 'k' || ch == 'q' || ch == 'h' || ch == 'x'

    private fun isLetter(ch: Char): Boolean =
        isVowel(ch) || PAIRS.containsKey(ch) || SINGLES.containsKey(ch) || isK(ch)

    private fun normalize(text: String): String {
        val out = StringBuilder()
        for (ch in text) {
            var c = CASE[ch] ?: ch.lowercaseChar()
            c = ACCENTS[c] ?: c
            out.append(c)
        }
        return out.toString()
    }

    private fun vowelNear(w: CharArray, j: Int): Char {
        for (i in j + 1 until w.size) if (isVowel(w[i])) return w[i]
        for (i in j - 1 downTo 0) if (isVowel(w[i])) return w[i]
        return 'a'
    }

    private fun kForm(v: Char): Int = when (v) {
        'a' -> 0x10C34
        'ı' -> 0x10C36
        'o', 'u' -> 0x10C38
        'ö', 'ü' -> 0x10C1C
        else -> 0x10C1A
    }

    private fun wordRunes(w: CharArray): String {
        val out = StringBuilder()
        var j = 0
        while (j < w.size) {
            val ch = w[j]
            val pair = if (j + 1 < w.size) "$ch${w[j + 1]}" else ""
            val cluster = CLUSTERS[pair]
            if (cluster != null) {
                out.appendCodePoint(cluster)
                j += 2
                continue
            }
            if (isVowel(ch)) {
                when (ch) {
                    'a', 'e' -> out.appendCodePoint(RUNE_A)
                    'ı', 'i' -> out.appendCodePoint(RUNE_I)
                    'o', 'u' -> out.appendCodePoint(RUNE_O)
                    else -> out.appendCodePoint(RUNE_OE)
                }
            } else if (PAIRS.containsKey(ch)) {
                val front = VOWELS_FRONT.indexOf(vowelNear(w, j)) >= 0
                out.appendCodePoint(PAIRS[ch]!![if (front) 1 else 0])
            } else if (SINGLES.containsKey(ch)) {
                out.appendCodePoint(SINGLES[ch]!!)
            } else if (isK(ch)) {
                val v = vowelNear(w, j)
                out.appendCodePoint(kForm(v))
                if (ch == 'x') {
                    val front = VOWELS_FRONT.indexOf(v) >= 0
                    out.appendCodePoint(PAIRS['s']!![if (front) 1 else 0])
                }
            }
            j++
        }
        return out.toString()
    }

    /** Écrit un texte latin en runes, mots séparés par une espace. */
    fun transliterate(text: String?): String {
        if (text == null) return ""
        if (hasRunes(text)) return text
        val t = normalize(text).replace(".", "").replace("'", "").replace("’", "")
        val words = ArrayList<String>()
        val current = StringBuilder()
        for (ch in t) {
            if (isLetter(ch)) {
                current.append(ch)
            } else if (current.isNotEmpty()) {
                words += wordRunes(current.toString().toCharArray())
                current.setLength(0)
            }
        }
        if (current.isNotEmpty()) words += wordRunes(current.toString().toCharArray())
        return words.joinToString(" ")
    }
}
