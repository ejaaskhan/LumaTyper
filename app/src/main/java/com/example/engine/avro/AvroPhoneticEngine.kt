package com.example.engine.avro

import com.example.core.model.AvroResult

/**
 * Clean-room Kotlin implementation of the OmicronLab / Ridmik Avro Phonetic specification.
 *
 * Designed so Ridmik Keyboard users get familiar, predictable Bangla typing immediately:
 * - Independent vowels (স্বরবর্ণ) & dependent vowel signs (কার) based on left context
 * - Accurate post-vowel 'o' -> ও (খাও, যাও, দাও, দিও) & post-consonant inherent 'o' (কথা, মন)
 * - Natural Ridmik 'oi'/'ou' handling: 'boi' -> বই, 'doi' -> দই, 'bou' -> বউ, while 'OI'/'OU' -> ঐ/ৈ, ঔ/ৌ
 * - Natural Ridmik 'w' & 'y' rules: 'howa' -> হওয়া, 'khawa' -> খাওয়া, 'hoye' -> হয়ে, 'ryab' -> র‍্যাব
 * - Complete conjuncts (যুক্তাক্ষর): cch -> চ্ছ, cc -> চ্চ, kkh/kSh -> ক্ষ, jNG/gG -> জ্ঞ, shch -> শ্চ, ngg -> ঙ্গ
 * - Pholas (ফলা): র-ফলা (্র), য-ফলা (Z/y -> ্য), ব-ফলা (w -> ্ব), রেফ (r/rr + consonant)
 * - Special signs: ঋ-কার (rri -> ৃ), অনুস্বার (ng -> ং), বিসর্গ (: -> ঃ), চন্দ্রবিন্দু (^ -> ঁ), খণ্ড ত (t` -> ৎ)
 * - Bangla numerals (0-9 -> ০-৯) and punctuation (. -> ।, .. -> ., ... -> ..., $ -> ৳)
 * - Ranked alternative transliterations combining rule-engine output with [AvroDictionary]
 */
class AvroPhoneticEngine {

    private enum class TokenType {
        NONE,
        CONSONANT,
        VOWEL,
        MODIFIER, // ং ঃ ঁ ৎ (does not take kar or auto-hasanta after it)
        PUNCTUATION,
        DIGIT
    }

    private data class Match(
        val consumed: Int,
        val output: String,
        val type: TokenType,
        val allowAutoHasantaBefore: Boolean = true,
        val suppressesNextHasanta: Boolean = false
    )

    /**
     * Transliterates a full Roman string (can contain multiple words, spaces, punctuation, newlines).
     */
    fun transliterateText(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder()
        val token = StringBuilder()
        var idx = 0
        while (idx < input.length) {
            val ch = input[idx]
            if (isWordChar(ch)) {
                token.append(ch)
                idx++
            } else {
                if (token.isNotEmpty()) {
                    sb.append(transliterateWord(token.toString()).primary)
                    token.setLength(0)
                }
                when {
                    input.startsWith("...", idx) -> {
                        sb.append("...")
                        idx += 3
                    }
                    input.startsWith("..", idx) -> {
                        sb.append(".")
                        idx += 2
                    }
                    else -> {
                        sb.append(transliteratePunctuationOrDigit(ch))
                        idx++
                    }
                }
            }
        }
        if (token.isNotEmpty()) {
            sb.append(transliterateWord(token.toString()).primary)
        }
        return sb.toString()
    }

    /**
     * Transliterates a single Roman Avro word and returns the top Bangla candidate
     * along with alternative transliteration options for the suggestion strip.
     */
    fun transliterateWord(roman: String): AvroResult {
        if (roman.isEmpty()) return AvroResult("", emptyList())

        val ruleOutput = parsePhoneticRules(roman)
        val lower = roman.lowercase()
        val dictEntries = AvroDictionary.exactWords[lower]
        val altCandidates = LinkedHashSet<String>()

        // Respect explicit Ridmik/Avro Shift overrides (e.g., T=ট, D=ড, N=ণ, O=ও/ো, I=ঈ/ী, U=ঊ/ূ,
        // S=শ, R=ড়, Z=্য, G=ঞ, C=ছ, J=ঝ, Y=য়) whenever present.
        val explicitAvroShiftChars = setOf('T', 'D', 'N', 'O', 'I', 'U', 'S', 'R', 'Z', 'G', 'C', 'J', 'Y')
        val hasExplicitAvroCase = roman.any { it in explicitAvroShiftChars }

        if (dictEntries != null && !hasExplicitAvroCase) {
            dictEntries.forEach { altCandidates.add(it) }
            if (ruleOutput.isNotEmpty()) altCandidates.add(ruleOutput)
        } else {
            if (ruleOutput.isNotEmpty()) altCandidates.add(ruleOutput)
            dictEntries?.forEach { altCandidates.add(it) }
        }

        // Generate helpful Ridmik phonetic alternatives (ৈ/ৌ, final ো, ী, ছ, শ, য়, ড়, etc.)
        generatePhoneticVariants(roman, ruleOutput).forEach { variant ->
            if (variant.isNotEmpty()) altCandidates.add(variant)
        }

        val ordered = altCandidates.toList()
        val primary = ordered.firstOrNull() ?: ruleOutput
        val alternatives = ordered.drop(1).take(5)
        return AvroResult(primary = primary, alternatives = alternatives)
    }

    /**
     * Core deterministic Ridmik / OmicronLab Avro Phonetic rule parser.
     */
    fun parsePhoneticRules(rawInput: String): String {
        if (rawInput.isEmpty()) return ""
        val input = normalizeCaseForAvro(rawInput)
        val out = StringBuilder()
        var i = 0
        var lastType = TokenType.NONE
        var lastOutputChar: Char? = null
        var suppressNextHasanta = false
        val n = input.length

        while (i < n) {
            // Check special multi-char punctuation & Avro break sequences first
            if (input.startsWith("...", i)) {
                out.append("...")
                i += 3
                lastType = TokenType.PUNCTUATION
                lastOutputChar = '.'
                suppressNextHasanta = true
                continue
            }
            if (input.startsWith("..", i)) {
                out.append(".")
                i += 2
                lastType = TokenType.PUNCTUATION
                lastOutputChar = '.'
                suppressNextHasanta = true
                continue
            }
            if (input.startsWith("`", i)) {
                // Backtick forces break / ends conjunct without emitting character
                i += 1
                lastType = TokenType.NONE
                lastOutputChar = null
                suppressNextHasanta = true
                continue
            }
            if (input.startsWith(",,", i)) {
                // Explicit hasanta (্) in Avro
                out.append('\u09CD')
                i += 2
                lastType = TokenType.NONE
                lastOutputChar = '\u09CD'
                suppressNextHasanta = true
                continue
            }

            val match = matchLongestRule(input, i, lastType, lastOutputChar)
            if (match != null) {
                if (lastType == TokenType.CONSONANT &&
                    match.type == TokenType.CONSONANT &&
                    match.allowAutoHasantaBefore &&
                    !suppressNextHasanta
                ) {
                    out.append('\u09CD') // Insert hasanta (্) for conjunct / phola / ref
                }
                out.append(match.output)
                i += match.consumed
                lastType = match.type
                if (match.output.isNotEmpty()) {
                    lastOutputChar = match.output.last()
                }
                suppressNextHasanta = match.suppressesNextHasanta
            } else {
                val ch = input[i]
                val mapped = transliteratePunctuationOrDigit(ch)
                out.append(mapped)
                i += 1
                lastType = if (ch.isDigit()) TokenType.DIGIT else TokenType.PUNCTUATION
                lastOutputChar = mapped.lastOrNull()
                suppressNextHasanta = true
            }
        }
        return out.toString()
    }

    private fun matchLongestRule(
        input: String,
        pos: Int,
        lastType: TokenType,
        lastOutputChar: Char?
    ): Match? {
        val remaining = input.length - pos
        val afterConsonant = lastType == TokenType.CONSONANT
        val afterVowel = lastType == TokenType.VOWEL
        val atWordStart = lastType == TokenType.NONE || lastType == TokenType.PUNCTUATION

        // 5-char rules
        if (remaining >= 5) {
            when (input.substring(pos, pos + 5)) {
                "ngkSh", "ngksh" -> return Match(5, "ঙ্ক্ষ", TokenType.CONSONANT)
                "NgkSh", "Ngksh" -> return Match(5, "ঙ্ক্ষ", TokenType.CONSONANT)
            }
        }

        // 4-char rules
        if (remaining >= 4) {
            when (input.substring(pos, pos + 4)) {
                "ngkh", "Ngkh" -> return Match(4, "ঙ্খ", TokenType.CONSONANT)
                "nggh", "Nggh" -> return Match(4, "ঙ্ঘ", TokenType.CONSONANT)
                "cchh", "chch" -> return Match(4, "চ্ছ", TokenType.CONSONANT)
                "chhh" -> return Match(4, "ছ", TokenType.CONSONANT)
                "shch" -> return Match(4, "শ্চ", TokenType.CONSONANT)
                "nchh" -> return Match(4, "ঞ্ছ", TokenType.CONSONANT)
            }
        }

        // 3-char rules
        if (remaining >= 3) {
            when (input.substring(pos, pos + 3)) {
                "rri" -> return if (afterConsonant) {
                    Match(3, "\u09C3", TokenType.VOWEL) // ৃ (ri-kar)
                } else {
                    Match(3, "ঋ", TokenType.VOWEL)
                }
                "kkh", "kSh", "ksh" -> return Match(3, "ক্ষ", TokenType.CONSONANT)
                "cch" -> return Match(3, "চ্ছ", TokenType.CONSONANT)
                "chh" -> return Match(3, "ছ", TokenType.CONSONANT)
                "ngg", "Ngg" -> return Match(3, "ঙ্গ", TokenType.CONSONANT)
                "ngk", "Ngk" -> return Match(3, "ঙ্ক", TokenType.CONSONANT)
                "ngx", "Ngx" -> return Match(3, "ঙ্ক্ষ", TokenType.CONSONANT)
                "jNG", "gGN" -> return Match(3, "জ্ঞ", TokenType.CONSONANT)
                "shh" -> return Match(3, "ষ", TokenType.CONSONANT)
                "nch" -> return Match(3, "ঞ্চ", TokenType.CONSONANT)
                "njh" -> return Match(3, "ঞ্ঝ", TokenType.CONSONANT)
                "ndh" -> return Match(3, "ন্ধ", TokenType.CONSONANT)
                "nth" -> return Match(3, "ন্থ", TokenType.CONSONANT)
            }
        }

        // 2-char rules
        if (remaining >= 2) {
            val sub2 = input.substring(pos, pos + 2)
            when (sub2) {
                // Case-sensitive Ridmik Diphthongs: OI -> ঐ/ৈ, OU -> ঔ/ৌ
                "OI" -> return vowelMatch(2, "ঐ", "\u09C8", afterConsonant)
                "OU" -> return vowelMatch(2, "ঔ", "\u09CC", afterConsonant)

                // Lowercase oi/ou: at word start or after vowel -> ঐ/ঔ; after consonant -> inherent 'o' + ই/উ
                // so everyday words like boi->বই, doi->দই, koi->কই, hoi->হই, bou->বউ work naturally!
                "oi" -> if (!afterConsonant) {
                    return Match(2, "ঐ", TokenType.VOWEL)
                }
                "ou" -> if (!afterConsonant) {
                    return Match(2, "ঔ", TokenType.VOWEL)
                }

                // Long / Doubled Vowels
                "aa" -> return vowelMatch(2, "আ", "\u09BE", afterConsonant)
                "ee", "ii" -> return vowelMatch(2, "ঈ", "\u09C0", afterConsonant)
                "oo" -> return vowelMatch(2, "উ", "\u09C1", afterConsonant)
                "uu" -> return vowelMatch(2, "ঊ", "\u09C2", afterConsonant)

                // Khanda Ta (ৎ)
                "t`", "t\"" -> return Match(
                    2,
                    "ৎ",
                    TokenType.MODIFIER,
                    allowAutoHasantaBefore = false,
                    suppressesNextHasanta = true
                )

                // Consonants (2-char)
                "cc" -> return Match(2, "চ্চ", TokenType.CONSONANT)
                "gG" -> return Match(2, "জ্ঞ", TokenType.CONSONANT)
                "kh" -> return Match(2, "খ", TokenType.CONSONANT)
                "gh" -> return Match(2, "ঘ", TokenType.CONSONANT)
                "Ng" -> return Match(2, "ঙ", TokenType.CONSONANT)
                "NG" -> return Match(2, "ঞ", TokenType.CONSONANT)
                "ng" -> {
                    // In Ridmik Avro: "ng" -> ং (anusvara) unless immediately followed by vowel (where ঙ is natural)
                    val nextChar = input.getOrNull(pos + 2)
                    return if (nextChar != null && isAvroVowel(nextChar)) {
                        Match(2, "ঙ", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                    } else {
                        Match(2, "ং", TokenType.MODIFIER, allowAutoHasantaBefore = false, suppressesNextHasanta = true)
                    }
                }
                "ch" -> return Match(2, "চ", TokenType.CONSONANT)
                "jh" -> return Match(2, "ঝ", TokenType.CONSONANT)
                "Th" -> return Match(2, "ঠ", TokenType.CONSONANT)
                "Dh" -> return Match(2, "ঢ", TokenType.CONSONANT)
                "th" -> return Match(2, "থ", TokenType.CONSONANT)
                "dh" -> return Match(2, "ধ", TokenType.CONSONANT)
                "ph" -> return Match(2, "ফ", TokenType.CONSONANT)
                "bh" -> return Match(2, "ভ", TokenType.CONSONANT)
                "sh" -> return Match(2, "শ", TokenType.CONSONANT)
                "Sh" -> return Match(2, "ষ", TokenType.CONSONANT)
                "Rh", "rh" -> return Match(2, "ঢ়", TokenType.CONSONANT)
                "rr" -> {
                    // Ref before consonant (via auto-hasanta), otherwise র
                    return Match(2, "র", TokenType.CONSONANT)
                }
            }
        }

        // 1-char rules
        val ch = input[pos]
        val nextChar = input.getOrNull(pos + 1)
        return when (ch) {
            // Vowels
            'a', 'A' -> vowelMatch(1, "আ", "\u09BE", afterConsonant)
            'i' -> vowelMatch(1, "ই", "\u09BF", afterConsonant)
            'I' -> vowelMatch(1, "ঈ", "\u09C0", afterConsonant)
            'u' -> vowelMatch(1, "উ", "\u09C1", afterConsonant)
            'U' -> vowelMatch(1, "ঊ", "\u09C2", afterConsonant)
            'e', 'E' -> vowelMatch(1, "এ", "\u09C7", afterConsonant)
            'O' -> vowelMatch(1, "ও", "\u09CB", afterConsonant)
            'o' -> {
                when {
                    afterConsonant -> {
                        // Inherent vowel অ in Avro -> emits nothing, ends consonant cluster
                        Match(1, "", TokenType.VOWEL)
                    }
                    afterVowel -> {
                        // Ridmik/Avro rule: 'o' directly after a vowel becomes ও (jao->যাও, khao->খাও, dio->দিও)
                        Match(1, "ও", TokenType.VOWEL)
                    }
                    else -> {
                        Match(1, "অ", TokenType.VOWEL)
                    }
                }
            }

            // Consonants
            'k', 'q' -> Match(1, "ক", TokenType.CONSONANT)
            'g' -> Match(1, "গ", TokenType.CONSONANT)
            'G' -> Match(1, "ঞ", TokenType.CONSONANT)
            'c' -> Match(1, "চ", TokenType.CONSONANT)
            'C' -> Match(1, "ছ", TokenType.CONSONANT)
            'j' -> Match(1, "জ", TokenType.CONSONANT)
            'J' -> Match(1, "ঝ", TokenType.CONSONANT)
            'T' -> Match(1, "ট", TokenType.CONSONANT)
            'D' -> Match(1, "ড", TokenType.CONSONANT)
            'N' -> Match(1, "ণ", TokenType.CONSONANT)
            't' -> Match(1, "ত", TokenType.CONSONANT)
            'd' -> Match(1, "দ", TokenType.CONSONANT)
            'n' -> Match(1, "ন", TokenType.CONSONANT)
            'p' -> Match(1, "প", TokenType.CONSONANT)
            'f' -> Match(1, "ফ", TokenType.CONSONANT)
            'b' -> Match(1, "ব", TokenType.CONSONANT)
            'v' -> Match(1, "ভ", TokenType.CONSONANT)
            'm' -> Match(1, "ম", TokenType.CONSONANT)
            'z' -> Match(1, "য", TokenType.CONSONANT)
            'Z' -> {
                // Jo-phola (্য) after consonant (with ZWJ after র for র‍্য), else য
                when {
                    afterConsonant && lastOutputChar == 'র' -> {
                        Match(1, "\u200D\u09CD\u09AF", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                    }
                    afterConsonant -> {
                        Match(1, "\u09CD\u09AF", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                    }
                    else -> Match(1, "য", TokenType.CONSONANT)
                }
            }
            'r' -> Match(1, "র", TokenType.CONSONANT)
            'R' -> Match(1, "ড়", TokenType.CONSONANT)
            'l' -> Match(1, "ল", TokenType.CONSONANT)
            'S' -> Match(1, "শ", TokenType.CONSONANT)
            's' -> Match(1, "স", TokenType.CONSONANT)
            'h' -> Match(1, "হ", TokenType.CONSONANT)
            'y' -> {
                // Ridmik Avro 'y':
                // - after র -> র‍্য (ZWJ + hasanta + য, e.g., ryab -> র‍্যাব)
                // - after any other consonant -> ্য (jo-phola, e.g., byabohar -> ব্যবহার)
                // - at word start before vowel -> ইয় (CONSONANT, e.g., yes -> ইয়েস)
                // - after vowel or standalone -> য় (CONSONANT, e.g., hoye -> হয়ে, diye -> দিয়ে, kothay -> কোথায়)
                when {
                    afterConsonant && lastOutputChar == 'র' -> {
                        Match(1, "\u200D\u09CD\u09AF", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                    }
                    afterConsonant -> {
                        Match(1, "\u09CD\u09AF", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                    }
                    atWordStart && nextChar != null && isAvroVowel(nextChar) -> {
                        Match(1, "ইয়", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                    }
                    else -> Match(1, "য়", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                }
            }
            'Y' -> Match(1, "য়", TokenType.CONSONANT, allowAutoHasantaBefore = false)
            'w' -> {
                // Ridmik Avro 'w':
                // - after consonant -> ্ব (bo-phola, e.g., swadhin -> স্বাধীন)
                // - before vowel (after vowel or word start) -> ওয় (CONSONANT, so howa->হওয়া, khawa->খাওয়া, dewa->দেওয়া!)
                // - otherwise -> ও (VOWEL)
                when {
                    afterConsonant -> {
                        Match(1, "\u09CD\u09AC", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                    }
                    nextChar != null && isAvroVowel(nextChar) -> {
                        Match(1, "ওয়", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                    }
                    else -> Match(1, "ও", TokenType.VOWEL)
                }
            }
            'x' -> {
                if (atWordStart) {
                    Match(1, "এক্স", TokenType.CONSONANT, allowAutoHasantaBefore = false)
                } else {
                    Match(1, "ক্স", TokenType.CONSONANT)
                }
            }

            // Modifiers & Signs
            '^' -> Match(1, "\u0981", TokenType.MODIFIER, allowAutoHasantaBefore = false, suppressesNextHasanta = true) // ঁ
            ':' -> Match(1, "\u0983", TokenType.MODIFIER, allowAutoHasantaBefore = false, suppressesNextHasanta = true) // ঃ

            // Punctuation & Bangla digits
            '.' -> Match(1, "।", TokenType.PUNCTUATION, allowAutoHasantaBefore = false, suppressesNextHasanta = true)
            '$' -> Match(1, "৳", TokenType.PUNCTUATION, allowAutoHasantaBefore = false, suppressesNextHasanta = true)
            in '0'..'9' -> Match(
                1,
                ('\u09E6' + (ch - '0')).toString(),
                TokenType.DIGIT,
                allowAutoHasantaBefore = false,
                suppressesNextHasanta = true
            )
            else -> null
        }
    }

    private fun vowelMatch(
        consumed: Int,
        independent: String,
        kar: String,
        afterConsonant: Boolean
    ): Match {
        return Match(
            consumed = consumed,
            output = if (afterConsonant) kar else independent,
            type = TokenType.VOWEL
        )
    }

    /**
     * Generates natural Ridmik/Bangla phonetic alternatives for the suggestion strip:
     * - trailing 'o' -> ো kar vs inherent অ
     * - 'oi'/'ou' -> ৈ/ৌ diphthong variants (e.g., boi -> বই / বৈ, bou -> বউ / বৌ)
     * - 'ch' -> ছ vs চ
     * - trailing 'i' -> ী vs ি
     * - initial 's' -> শ vs স
     * - 't'/'d' -> retroflex ট/ড variants
     */
    private fun generatePhoneticVariants(roman: String, baseRule: String): List<String> {
        val variants = LinkedHashSet<String>()
        if (roman.contains("oi")) {
            val withOiKar = parsePhoneticRules(roman.replaceFirst("oi", "OI"))
            if (withOiKar != baseRule) variants.add(withOiKar)
        }
        if (roman.contains("ou")) {
            val withOuKar = parsePhoneticRules(roman.replaceFirst("ou", "OU"))
            if (withOuKar != baseRule) variants.add(withOuKar)
        }
        if (roman.endsWith("o") && roman.length >= 2 && !roman.endsWith("oo") && !roman.endsWith("ao")) {
            val withFinalO = parsePhoneticRules(roman.dropLast(1) + "O")
            if (withFinalO != baseRule) variants.add(withFinalO)
        }
        if (roman.contains("ch") && !roman.contains("chh") && !roman.contains("cch")) {
            val withChh = parsePhoneticRules(roman.replaceFirst("ch", "chh"))
            if (withChh != baseRule) variants.add(withChh)
        }
        if (roman.endsWith("i") && roman.length >= 2) {
            val withLongI = parsePhoneticRules(roman.dropLast(1) + "I")
            if (withLongI != baseRule) variants.add(withLongI)
        }
        if (roman.startsWith("s") && !roman.startsWith("sh")) {
            val withSh = parsePhoneticRules("sh" + roman.drop(1))
            if (withSh != baseRule) variants.add(withSh)
        }
        if (roman.startsWith("t") && !roman.startsWith("th") && roman.length >= 2) {
            val withRetroT = parsePhoneticRules("T" + roman.drop(1))
            if (withRetroT != baseRule) variants.add(withRetroT)
        }
        return variants.toList()
    }

    /**
     * Only keep uppercase for letters that carry distinct phonetic meaning in Ridmik Avro.
     * Other uppercase letters (like capital A, B, K, M, P, etc.) normalize to lowercase.
     */
    private fun normalizeCaseForAvro(input: String): String {
        val caseSensitive = setOf('T', 'D', 'N', 'O', 'I', 'U', 'S', 'R', 'Z', 'G', 'C', 'J', 'Y')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch.isUpperCase() && ch !in caseSensitive) {
                sb.append(ch.lowercaseChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun isAvroVowel(ch: Char): Boolean =
        ch in setOf('a', 'A', 'e', 'E', 'i', 'I', 'o', 'O', 'u', 'U')

    private fun isWordChar(ch: Char): Boolean =
        ch.isLetter() || ch == '^' || ch == ':' || ch == '`'

    private fun transliteratePunctuationOrDigit(ch: Char): String = when (ch) {
        '.' -> "।"
        '$' -> "৳"
        in '0'..'9' -> ('\u09E6' + (ch - '0')).toString()
        else -> ch.toString()
    }
}
