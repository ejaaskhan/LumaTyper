package com.example.ime

import com.example.core.model.KeyboardLanguage

enum class KeyShortcutAction {
    NONE,
    CUT,
    COPY,
    PASTE,
    INSTANT_PASTE
}

data class KeySpec(
    val primary: String,
    val hint: String? = null,
    val shiftedHint: String? = null,
    val longPressOptions: List<String> = emptyList(),
    val shortcutAction: KeyShortcutAction = KeyShortcutAction.NONE,
    val shortcutHint: String? = null,
    val weight: Float = 1f
)

object KeyboardLayouts {

    val englishNumbersRow: List<KeySpec> = listOf(
        KeySpec("1", longPressOptions = listOf("¹", "½", "⅓")),
        KeySpec("2", longPressOptions = listOf("²", "⅔")),
        KeySpec("3", longPressOptions = listOf("³", "¾")),
        KeySpec("4", longPressOptions = listOf("⁴")),
        KeySpec("5"),
        KeySpec("6"),
        KeySpec("7"),
        KeySpec("8"),
        KeySpec("9"),
        KeySpec("0", longPressOptions = listOf("°", "∅"))
    )

    val banglaNumbersRow: List<KeySpec> = listOf(
        KeySpec("১", hint = "1", longPressOptions = listOf("1")),
        KeySpec("২", hint = "2", longPressOptions = listOf("2")),
        KeySpec("৩", hint = "3", longPressOptions = listOf("3")),
        KeySpec("৪", hint = "4", longPressOptions = listOf("4")),
        KeySpec("৫", hint = "5", longPressOptions = listOf("5")),
        KeySpec("৬", hint = "6", longPressOptions = listOf("6")),
        KeySpec("৭", hint = "7", longPressOptions = listOf("7")),
        KeySpec("৮", hint = "8", longPressOptions = listOf("8")),
        KeySpec("৯", hint = "9", longPressOptions = listOf("9")),
        KeySpec("০", hint = "0", longPressOptions = listOf("0"))
    )

    fun letterRows(language: KeyboardLanguage): List<List<KeySpec>> {
        return when (language) {
            KeyboardLanguage.ENGLISH -> englishLetterRows
            KeyboardLanguage.BANGLA_AVRO -> banglaAvroLetterRows
        }
    }

    private val englishLetterRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("q", hint = "1", longPressOptions = listOf("1")),
            KeySpec("w", hint = "2", longPressOptions = listOf("2")),
            KeySpec("e", hint = "3", longPressOptions = listOf("3", "é", "è", "ê", "ë")),
            KeySpec("r", hint = "4", longPressOptions = listOf("4")),
            KeySpec("t", hint = "5", longPressOptions = listOf("5")),
            KeySpec("y", hint = "6", longPressOptions = listOf("6", "ÿ")),
            KeySpec("u", hint = "7", longPressOptions = listOf("7", "ú", "ù", "û", "ü")),
            KeySpec("i", hint = "8", longPressOptions = listOf("8", "í", "ì", "î", "ï")),
            KeySpec("o", hint = "9", longPressOptions = listOf("9", "ó", "ò", "ô", "ö", "ø")),
            KeySpec("p", hint = "0", longPressOptions = listOf("0"))
        ),
        listOf(
            KeySpec("a", hint = "@", longPressOptions = listOf("@", "á", "à", "â", "ä", "æ")),
            KeySpec("s", hint = "#", longPressOptions = listOf("#", "ß", "$")),
            KeySpec("d", hint = "$", longPressOptions = listOf("$")),
            KeySpec("f", hint = "%", longPressOptions = listOf("%")),
            KeySpec("g", hint = "&", longPressOptions = listOf("&")),
            KeySpec("h", hint = "-", longPressOptions = listOf("-", "—")),
            KeySpec("j", hint = "+", longPressOptions = listOf("+")),
            KeySpec("k", hint = "(", longPressOptions = listOf("(")),
            KeySpec("l", hint = ")", longPressOptions = listOf(")"))
        ),
        listOf(
            KeySpec("z", hint = "*", longPressOptions = listOf("*")),
            KeySpec("x", hint = "\"", longPressOptions = listOf("\""), shortcutAction = KeyShortcutAction.CUT, shortcutHint = "✂"),
            KeySpec("c", hint = "'", longPressOptions = listOf("'", "ç", "©"), shortcutAction = KeyShortcutAction.COPY, shortcutHint = "⧉"),
            KeySpec("v", hint = ":", longPressOptions = listOf(":"), shortcutAction = KeyShortcutAction.PASTE, shortcutHint = "📋"),
            KeySpec("b", hint = ";", longPressOptions = listOf(";"), shortcutAction = KeyShortcutAction.INSTANT_PASTE, shortcutHint = "⚡"),
            KeySpec("n", hint = "!", longPressOptions = listOf("!", "ñ")),
            KeySpec("m", hint = "?", longPressOptions = listOf("?"))
        )
    )

    // Ridmik-style Ovro Phonetic layout with accurate lowercase & Shift Bangla hints
    private val banglaAvroLetterRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("q", hint = "ক", shiftedHint = "ক", longPressOptions = listOf("১", "ক")),
            KeySpec("w", hint = "্ব", shiftedHint = "ও", longPressOptions = listOf("২", "্ব", "ও")),
            KeySpec("e", hint = "ে", shiftedHint = "এ", longPressOptions = listOf("৩", "এ", "ে")),
            KeySpec("r", hint = "র", shiftedHint = "ড়", longPressOptions = listOf("R", "rri", "ড়", "ঢ়", "ঋ")),
            KeySpec("t", hint = "ত", shiftedHint = "ট", longPressOptions = listOf("T", "Th", "t`", "ট", "ঠ", "ৎ")),
            KeySpec("y", hint = "য়", shiftedHint = "য়", longPressOptions = listOf("Y", "্য", "য়")),
            KeySpec("u", hint = "ু", shiftedHint = "ূ", longPressOptions = listOf("U", "উ", "ঊ", "ূ")),
            KeySpec("i", hint = "ি", shiftedHint = "ী", longPressOptions = listOf("I", "ই", "ঈ", "ী")),
            KeySpec("o", hint = "অ", shiftedHint = "ো", longPressOptions = listOf("O", "OI", "OU", "ও", "ো", "ঐ", "ঔ")),
            KeySpec("p", hint = "প", shiftedHint = "ফ", longPressOptions = listOf("ph", "প", "ফ"))
        ),
        listOf(
            KeySpec("a", hint = "া", shiftedHint = "আ", longPressOptions = listOf("আ", "া", "@")),
            KeySpec("s", hint = "স", shiftedHint = "শ", longPressOptions = listOf("sh", "Sh", "S", "শ", "ষ")),
            KeySpec("d", hint = "দ", shiftedHint = "ড", longPressOptions = listOf("D", "Dh", "ড", "ঢ", "ধ")),
            KeySpec("f", hint = "ফ", shiftedHint = "ফ", longPressOptions = listOf("ফ")),
            KeySpec("g", hint = "গ", shiftedHint = "ঞ", longPressOptions = listOf("gh", "ng", "gG", "ঙ", "ং", "জ্ঞ")),
            KeySpec("h", hint = "হ", shiftedHint = "ঃ", longPressOptions = listOf(":", "ঃ", "হ")),
            KeySpec("j", hint = "জ", shiftedHint = "ঝ", longPressOptions = listOf("jh", "jNG", "ঝ", "জ্ঞ")),
            KeySpec("k", hint = "ক", shiftedHint = "খ", longPressOptions = listOf("kh", "kkh", "খ", "ক্ষ")),
            KeySpec("l", hint = "ল", shiftedHint = "ল", longPressOptions = listOf("ল"))
        ),
        listOf(
            KeySpec("z", hint = "য", shiftedHint = "্য", longPressOptions = listOf("Z", "্য", "য")),
            KeySpec("x", hint = "ক্স", shiftedHint = "ক্ষ", longPressOptions = listOf("ক্ষ"), shortcutAction = KeyShortcutAction.CUT, shortcutHint = "✂"),
            KeySpec("c", hint = "চ", shiftedHint = "ছ", longPressOptions = listOf("ch", "chh", "cch", "চ", "ছ"), shortcutAction = KeyShortcutAction.COPY, shortcutHint = "⧉"),
            KeySpec("v", hint = "ভ", shiftedHint = "ভ", longPressOptions = listOf("ভ"), shortcutAction = KeyShortcutAction.PASTE, shortcutHint = "📋"),
            KeySpec("b", hint = "ব", shiftedHint = "ভ", longPressOptions = listOf("bh", "ভ", "ব"), shortcutAction = KeyShortcutAction.INSTANT_PASTE, shortcutHint = "⚡"),
            KeySpec("n", hint = "ন", shiftedHint = "ণ", longPressOptions = listOf("N", "ng", "Ng", "NG", "ণ", "ং")),
            KeySpec("m", hint = "ম", shiftedHint = "ঁ", longPressOptions = listOf("^", "ঁ", "ম"))
        )
    )

    fun symbolsPage1(language: KeyboardLanguage): List<List<KeySpec>> {
        val row1 = if (language == KeyboardLanguage.BANGLA_AVRO) {
            listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০").map { KeySpec(it) }
        } else {
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { KeySpec(it) }
        }
        val row2 = listOf(
            KeySpec("@"),
            KeySpec("#"),
            KeySpec(if (language == KeyboardLanguage.BANGLA_AVRO) "৳" else "$", longPressOptions = listOf("$", "৳", "€", "£", "¥")),
            KeySpec("_"),
            KeySpec("&"),
            KeySpec("-"),
            KeySpec("+"),
            KeySpec("("),
            KeySpec(")"),
            KeySpec("/")
        )
        val row3 = listOf(
            KeySpec("*"),
            KeySpec("\""),
            KeySpec("'"),
            KeySpec(":"),
            KeySpec(";"),
            KeySpec("!"),
            KeySpec("?"),
            KeySpec(if (language == KeyboardLanguage.BANGLA_AVRO) "।" else ".", longPressOptions = listOf("।", ".", "…"))
        )
        return listOf(row1, row2, row3)
    }

    val symbolsPage2: List<List<KeySpec>> = listOf(
        listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆").map { KeySpec(it) },
        listOf("£", "€", "¥", "৳", "^", "°", "=", "{", "}", "\\").map { KeySpec(it) },
        listOf("%", "©", "®", "™", "✓", "[", "]", "<", ">").map { KeySpec(it) }
    )

    val commaLongPressOptions = listOf(",", ";", ":", "'", "\"", "!", "?", "-")
    val punctuationLongPressEnglish = listOf(".", ",", "?", "!", "…", "'", "\"", ":", ";", "-")
    val punctuationLongPressBangla = listOf("।", ".", ",", "?", "!", "…", "৳", "ঁ", "ঃ", "—")
}
