package com.example.engine.suggestion

import com.example.core.model.AutocorrectLevel
import com.example.core.model.KeyboardLanguage
import com.example.core.model.SuggestionCandidate
import com.example.engine.avro.AvroDictionary
import com.example.engine.avro.AvroPhoneticEngine
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

/**
 * Intelligent multilingual suggestion, phonetic + QWERTY-proximity Damerau-Levenshtein spellcheck,
 * stem-aware inflection handling, Bangla Avro phonetic fuzzy matching, contextual next-word prediction,
 * and emoji trigger engine.
 */
class SuggestionEngine(
    private val avroEngine: AvroPhoneticEngine = AvroPhoneticEngine()
) {
    // Physical QWERTY coordinates for proximity-weighted typo detection
    private val qwertyCoords: Map<Char, Pair<Float, Float>> = buildMap {
        val rows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
        val offsets = listOf(0f, 0.35f, 0.85f)
        rows.forEachIndexed { r, row ->
            row.forEachIndexed { c, ch ->
                put(ch, Pair(c + offsets[r], r.toFloat()))
            }
        }
    }

    private val vowels = setOf('a', 'e', 'i', 'o', 'u')

    private val phoneticStartEquivalents: Map<Char, Set<Char>> = mapOf(
        'f' to setOf('p'),
        'p' to setOf('f'),
        'c' to setOf('k', 's'),
        'k' to setOf('c', 'q'),
        'q' to setOf('k', 'c'),
        's' to setOf('c', 'z', 'p'),
        'z' to setOf('s', 'x'),
        'j' to setOf('g'),
        'g' to setOf('j'),
        'n' to setOf('k', 'g'),
        'r' to setOf('w')
    )

    private val englishBigrams: Map<String, List<String>> = mapOf(
        "i" to listOf("am", "have", "will", "think", "love"),
        "i'm" to listOf("doing", "here", "ready", "sorry", "happy"),
        "how" to listOf("are", "do", "much", "is", "about"),
        "are" to listOf("you", "we", "they", "going"),
        "thank" to listOf("you", "goodness"),
        "thanks" to listOf("a lot", "so much", "again"),
        "good" to listOf("morning", "night", "afternoon", "idea", "luck"),
        "see" to listOf("you", "that", "what", "how"),
        "you" to listOf("are", "can", "have", "know", "soon"),
        "on" to listOf("my way", "the", "time", "Monday"),
        "let" to listOf("me know", "us", "me"),
        "looking" to listOf("forward", "for", "at"),
        "please" to listOf("let me know", "check", "send", "help"),
        "have" to listOf("a great", "you", "to", "been"),
        "happy" to listOf("birthday", "to help", "new year"),
        "best" to listOf("regards", "wishes", "friend"),
        "nice" to listOf("to meet", "work", "day"),
        "can" to listOf("you", "we", "I", "be"),
        "will" to listOf("be", "do", "send", "check"),
        "do" to listOf("you", "not", "it", "this"),
        "what" to listOf("is", "are", "do", "about"),
        "where" to listOf("are", "is", "do", "you"),
        "this" to listOf("is", "was", "will", "one"),
        "that" to listOf("is", "was", "would", "sounds"),
        "would" to listOf("you", "be", "like", "love"),
        "could" to listOf("you", "be", "we", "not"),
        "check" to listOf("for", "the", "out", "if"),
        "make" to listOf("sure", "it", "a", "the")
    )

    private val englishTrigrams: Map<String, List<String>> = mapOf(
        "how are" to listOf("you", "things", "they", "you doing"),
        "thank you" to listOf("so much", "very much", "for", "again"),
        "good morning" to listOf("everyone", "friend", "my", "to"),
        "i am" to listOf("doing", "here", "going", "ready", "fine"),
        "on my" to listOf("way", "own", "phone", "mind"),
        "let me" to listOf("know", "check", "see", "help"),
        "looking forward" to listOf("to", "to hearing", "to seeing"),
        "have a" to listOf("great", "good", "nice", "wonderful"),
        "nice to" to listOf("meet you", "see you", "hear"),
        "see you" to listOf("soon", "later", "tomorrow", "there"),
        "what are" to listOf("you", "we", "they", "the"),
        "where are" to listOf("you", "we", "they"),
        "check for" to listOf("updates", "errors", "details"),
        "make sure" to listOf("to", "that", "you")
    )

    private val englishShorthands: Map<String, String> = mapOf(
        "pls" to "please",
        "plz" to "please",
        "msg" to "message",
        "tmrw" to "tomorrow",
        "bday" to "birthday",
        "prob" to "problem",
        "congrats" to "congratulations",
        "abt" to "about",
        "bcz" to "because",
        "bc" to "because",
        "thx" to "thanks",
        "ty" to "thank you",
        "omw" to "on my way",
        "idk" to "I don't know",
        "rn" to "right now",
        "wfh" to "work from home",
        "asap" to "ASAP",
        "fyi" to "FYI",
        "tbh" to "to be honest"
    )

    private val banglaBigrams: Map<String, List<String>> = mapOf(
        "আমি" to listOf("ভালো", "বাংলা", "তোমাকে", "এখন", "আছি"),
        "কেমন" to listOf("আছো", "আছেন", "লাগছে", "হয়েছে"),
        "ভালো" to listOf("আছি", "লাগে", "থেকো", "কাজ", "বাসি"),
        "শুভ" to listOf("সকাল", "রাত্রি", "জন্মদিন", "নববর্ষ"),
        "আমার" to listOf("সোনার", "নাম", "মনে", "কাছে", "দেশ"),
        "তোমার" to listOf("নাম", "খবর", "সাথে", "জন্য"),
        "বাংলা" to listOf("ভাষা", "লিখছি", "দেশ", "কবিতা", "ভালোবাসি"),
        "বাংলাদেশ" to listOf("আমার", "একটি", "সুন্দর"),
        "ধন্যবাদ" to listOf("আপনাকে", "তোমাকে", "ভাই", "বন্ধু"),
        "তুমি" to listOf("কেমন", "কোথায়", "কি", "আমার"),
        "আপনি" to listOf("কেমন", "কোথায়", "ভালো"),
        "আসসালামু" to listOf("আলাইকুম"),
        "অনেক" to listOf("ধন্যবাদ", "সুন্দর", "ভালো", "দিন"),
        "খুব" to listOf("সুন্দর", "ভালো", "খুশি", "দরকার"),
        "এখন" to listOf("কি", "কোথায়", "সময়", "কাজ"),
        "কি" to listOf("করছো", "খবর", "হয়েছে", "কথা")
    )

    private val banglaTrigrams: Map<String, List<String>> = mapOf(
        "তুমি কেমন" to listOf("আছো", "আছো?"),
        "আপনি কেমন" to listOf("আছেন", "আছেন?"),
        "আমি ভালো" to listOf("আছি", "বাসি"),
        "আমার সোনার" to listOf("বাংলা"),
        "অনেক অনেক" to listOf("ধন্যবাদ", "ভালোবাসা"),
        "শুভ জন্মদিন" to listOf("বন্ধু", "ভাই", "আপু"),
        "তুমি কি" to listOf("করছো", "খাচ্ছো", "যাচ্ছো")
    )

    private val emojiTriggers: Map<String, String> = mapOf(
        "love" to "❤️",
        "ভালোবাসি" to "❤️",
        "ভালোবাসা" to "❤️",
        "happy" to "😊",
        "খুশি" to "😊",
        "thanks" to "🙏",
        "thank" to "🙏",
        "ধন্যবাদ" to "🙏",
        "fire" to "🔥",
        "congratulations" to "🎉",
        "birthday" to "🎂",
        "জন্মদিন" to "🎂",
        "morning" to "🌅",
        "সকাল" to "🌅",
        "night" to "🌙",
        "রাত" to "🌙",
        "coffee" to "☕",
        "চা" to "☕",
        "rain" to "🌧️",
        "বৃষ্টি" to "🌧️",
        "flower" to "🌸",
        "ফুল" to "🌸",
        "bangladesh" to "🇧🇩",
        "বাংলাদেশ" to "🇧🇩",
        "smile" to "😄",
        "sad" to "😢",
        "sorry" to "😔",
        "ok" to "👌",
        "great" to "👏",
        "party" to "🥳",
        "music" to "🎵",
        "star" to "⭐",
        "heart" to "❤️"
    )

    private val defaultEnglishStarters = listOf("I", "Hello", "Thanks", "Good morning")
    private val defaultBanglaStarters = listOf("আমি", "কেমন", "ধন্যবাদ", "শুভ সকাল")

    fun suggest(
        language: KeyboardLanguage,
        composingWord: String,
        previousWord: String,
        personalWords: List<String>,
        autocorrectEnabled: Boolean,
        nextWordEnabled: Boolean,
        previousTwoWords: String = "",
        autocorrectLevel: AutocorrectLevel = if (autocorrectEnabled) AutocorrectLevel.MODERATE else AutocorrectLevel.OFF,
        spellCheckEnabled: Boolean = true,
        emojiSuggestionsEnabled: Boolean = true
    ): List<SuggestionCandidate> {
        return when (language) {
            KeyboardLanguage.ENGLISH -> suggestEnglish(
                composing = composingWord,
                previousWord = previousWord,
                previousTwoWords = previousTwoWords,
                personalWords = personalWords,
                autocorrectEnabled = autocorrectEnabled && autocorrectLevel != AutocorrectLevel.OFF,
                autocorrectLevel = autocorrectLevel,
                spellCheckEnabled = spellCheckEnabled,
                emojiSuggestionsEnabled = emojiSuggestionsEnabled,
                nextWordEnabled = nextWordEnabled
            )
            KeyboardLanguage.BANGLA_AVRO -> suggestBanglaAvro(
                romanComposing = composingWord,
                previousWord = previousWord,
                previousTwoWords = previousTwoWords,
                personalWords = personalWords,
                spellCheckEnabled = spellCheckEnabled,
                emojiSuggestionsEnabled = emojiSuggestionsEnabled,
                nextWordEnabled = nextWordEnabled
            )
        }
    }

    /**
     * Automatically corrects English spelling mistakes when Space/Punctuation is tapped,
     * honoring [autocorrectLevel] while avoiding aggressive false-positive overrides on
     * valid inflections, acronyms, numbers, and mixed-case names/brands.
     */
    fun autoCorrectEnglishWord(
        word: String,
        autocorrectEnabled: Boolean,
        personalWords: List<String> = emptyList(),
        autocorrectLevel: AutocorrectLevel = if (autocorrectEnabled) AutocorrectLevel.MODERATE else AutocorrectLevel.OFF
    ): String {
        if (!autocorrectEnabled || autocorrectLevel == AutocorrectLevel.OFF || word.length < 2) return word
        // Do not aggressively rewrite words with digits, ALL-CAPS acronyms (APK, API), or camelCase (GitHub, YouTube)
        if (word.any { it.isDigit() }) return word
        if (word.length >= 2 && word.all { !it.isLetter() || it.isUpperCase() }) return word
        val hasInternalCapital = word.drop(1).any { it.isUpperCase() }
        if (hasInternalCapital) return word

        val lower = word.lowercase()

        // Never override exact valid lexicon words, valid inflections, or learned personal words
        if (isKnownEnglishWordOrInflection(lower)) return word
        if (personalWords.any { it.equals(word, ignoreCase = true) }) return word

        // 1. Direct high-confidence typo / contraction fix (works even for 2-char contractions like im -> I'm)
        EnglishLexicon.directCorrections[lower]?.let { fixed ->
            if (!fixed.equals(lower, ignoreCase = true)) return matchCapitalization(word, fixed)
        }

        // 2. High-confidence Damerau-Levenshtein + phonetic + QWERTY proximity match
        if (lower.length >= 3) {
            val best = findTopEnglishCorrections(lower, limit = 1).firstOrNull()
            if (best != null && best.score <= autocorrectLevel.maxAutoFixScore) {
                return matchCapitalization(word, best.word)
            }
        }
        return word
    }

    private fun isKnownEnglishWordOrInflection(lower: String): Boolean {
        if (EnglishLexicon.wordRankMap.containsKey(lower)) return true
        if (lower.length < 4) return false

        // Recognize standard regular English inflections of lexicon stems to avoid false corrections
        val stemCandidates = buildList {
            if (lower.endsWith("s") && !lower.endsWith("ss")) add(lower.dropLast(1))
            if (lower.endsWith("es")) add(lower.dropLast(2))
            if (lower.endsWith("ies")) add(lower.dropLast(3) + "y")
            if (lower.endsWith("ed")) {
                add(lower.dropLast(2))
                add(lower.dropLast(1))
            }
            if (lower.endsWith("ied")) add(lower.dropLast(3) + "y")
            if (lower.endsWith("ing") && lower.length > 5) {
                val base = lower.dropLast(3)
                add(base)
                add(base + "e")
                if (base.length >= 2 && base.last() == base[base.length - 2]) {
                    add(base.dropLast(1))
                }
            }
            if (lower.endsWith("ly") && lower.length > 4) {
                add(lower.dropLast(2))
                if (lower.endsWith("ily")) add(lower.dropLast(3) + "y")
            }
            if (lower.endsWith("er") && lower.length > 4) {
                add(lower.dropLast(2))
                add(lower.dropLast(1))
            }
            if (lower.endsWith("est") && lower.length > 5) {
                add(lower.dropLast(3))
                add(lower.dropLast(2))
            }
        }
        return stemCandidates.any { EnglishLexicon.wordRankMap.containsKey(it) }
    }

    private fun suggestEnglish(
        composing: String,
        previousWord: String,
        previousTwoWords: String,
        personalWords: List<String>,
        autocorrectEnabled: Boolean,
        autocorrectLevel: AutocorrectLevel,
        spellCheckEnabled: Boolean,
        emojiSuggestionsEnabled: Boolean,
        nextWordEnabled: Boolean
    ): List<SuggestionCandidate> {
        val prevTwoKey = previousTwoWords.trim().lowercase()
        val prevKey = previousWord.trim().lowercase()

        if (composing.isBlank()) {
            if (!nextWordEnabled) return emptyList()
            val predictions = englishTrigrams[prevTwoKey]
                ?: englishBigrams[prevKey]
                ?: defaultEnglishStarters
            return predictions.take(4).mapIndexed { index, text ->
                SuggestionCandidate(text = text, isPrimary = index == 0)
            }
        }

        val results = LinkedHashMap<String, SuggestionCandidate>()
        val lower = composing.lowercase()
        val isExactKnownWord = isKnownEnglishWordOrInflection(lower) ||
            personalWords.any { it.equals(composing, ignoreCase = true) }

        // 1. Direct typo/contraction correction takes top slot if unknown word
        if ((autocorrectEnabled || spellCheckEnabled) && !isExactKnownWord) {
            EnglishLexicon.directCorrections[lower]?.let { fixed ->
                if (!fixed.equals(composing, ignoreCase = true)) {
                    val cased = matchCapitalization(composing, fixed)
                    results[cased.lowercase()] = SuggestionCandidate(
                        text = cased,
                        isPrimary = autocorrectEnabled,
                        isCorrection = true
                    )
                }
            }
        }

        // 1b. Smart shorthand expansion (offered cleanly as a suggestion without forcing override)
        englishShorthands[lower]?.let { expanded ->
            val cased = matchCapitalization(composing, expanded)
            results.putIfAbsent(cased.lowercase(), SuggestionCandidate(text = cased, isPrimary = false))
        }

        // 2. Context-boosted completions: if previous words strongly predict a word starting with `lower`, promote it
        val contextPool = (englishTrigrams[prevTwoKey].orEmpty() + englishBigrams[prevKey].orEmpty())
        contextPool
            .filter { it.startsWith(lower, ignoreCase = true) && !it.equals(composing, ignoreCase = true) }
            .take(2)
            .forEach { predicted ->
                val cased = matchCapitalization(composing, predicted)
                results.putIfAbsent(cased.lowercase(), SuggestionCandidate(text = cased, isPrimary = results.isEmpty()))
            }

        // 3. If typed word is NOT a known dictionary word and >= 3 chars, find spell-check matches
        val fuzzyMatches = if ((autocorrectEnabled || spellCheckEnabled) && !isExactKnownWord && lower.length >= 3) {
            findTopEnglishCorrections(lower, limit = 4)
        } else {
            emptyList()
        }

        val autoThreshold = if (autocorrectEnabled) autocorrectLevel.maxAutoFixScore else 1.45f
        if (results.isEmpty() && fuzzyMatches.isNotEmpty() && fuzzyMatches.first().score <= autoThreshold) {
            val topFix = matchCapitalization(composing, fuzzyMatches.first().word)
            results[topFix.lowercase()] = SuggestionCandidate(
                text = topFix,
                isPrimary = autocorrectEnabled,
                isCorrection = true
            )
        }

        // 4. Exact typed word (always accessible so user can keep custom names/slang)
        results.putIfAbsent(
            lower,
            SuggestionCandidate(text = composing, isPrimary = results.isEmpty())
        )

        // 5. Personal dictionary prefix completions
        personalWords
            .filter { it.startsWith(lower, ignoreCase = true) && !it.equals(composing, ignoreCase = true) }
            .take(2)
            .forEach { word ->
                val cased = matchCapitalization(composing, word)
                results.putIfAbsent(cased.lowercase(), SuggestionCandidate(text = cased))
            }

        // 6. Frequency-ranked lexicon prefix completions
        EnglishLexicon.rankedWords
            .asSequence()
            .filter { it.startsWith(lower, ignoreCase = true) && !it.equals(composing, ignoreCase = true) }
            .take(3)
            .forEach { word ->
                val cased = matchCapitalization(composing, word)
                results.putIfAbsent(cased.lowercase(), SuggestionCandidate(text = cased))
            }

        // 7. Remaining fuzzy spelling suggestions
        fuzzyMatches.forEach { match ->
            val cased = matchCapitalization(composing, match.word)
            results.putIfAbsent(
                cased.lowercase(),
                SuggestionCandidate(text = cased, isCorrection = true)
            )
        }

        // 8. Contextual emoji trigger
        if (emojiSuggestionsEnabled) {
            val triggerWord = results.values.firstOrNull()?.text?.lowercase() ?: lower
            emojiTriggers[triggerWord]?.let { emoji ->
                results.putIfAbsent(emoji, SuggestionCandidate(text = emoji, isEmoji = true))
            }
        }

        return results.values.take(5)
    }

    private fun suggestBanglaAvro(
        romanComposing: String,
        previousWord: String,
        previousTwoWords: String,
        personalWords: List<String>,
        spellCheckEnabled: Boolean,
        emojiSuggestionsEnabled: Boolean,
        nextWordEnabled: Boolean
    ): List<SuggestionCandidate> {
        if (romanComposing.isBlank()) {
            if (!nextWordEnabled) return emptyList()
            val prevTwoKey = previousTwoWords.trim()
            val prevKey = previousWord.trim()
            val predictions = banglaTrigrams[prevTwoKey]
                ?: banglaBigrams[prevKey]
                ?: defaultBanglaStarters
            return predictions.take(4).mapIndexed { index, text ->
                SuggestionCandidate(text = text, isPrimary = index == 0)
            }
        }

        val avro = avroEngine.transliterateWord(romanComposing)
        val results = LinkedHashMap<String, SuggestionCandidate>()
        val lower = romanComposing.lowercase()

        // If exact dictionary match doesn't exist, check phonetic + fuzzy Avro Roman keys
        val exactInDict = AvroDictionary.exactWords.containsKey(lower)
        val fuzzyBangla = if (spellCheckEnabled && !exactInDict && lower.length >= 3) {
            findFuzzyBanglaAvroMatches(lower, limit = 3)
        } else {
            emptyList()
        }

        // 1. Primary Avro transliteration
        if (avro.primary.isNotEmpty()) {
            results[avro.primary] = SuggestionCandidate(
                text = avro.primary,
                isPrimary = true,
                subtitle = romanComposing
            )
        }

        // 2. Fuzzy phonetic spelling suggestions (surface high-confidence Bangla spellings right beside primary)
        fuzzyBangla.forEach { bn ->
            results.putIfAbsent(bn, SuggestionCandidate(text = bn, isCorrection = true))
        }

        // 3. Alternative transliterations (ৈ/ৌ, ো, ী, ছ, শ, ট variants)
        avro.alternatives.forEach { alt ->
            results.putIfAbsent(alt, SuggestionCandidate(text = alt))
        }

        // 4. Dictionary prefix completions in Bangla
        AvroDictionary.prefixCompletions(romanComposing, limit = 3).forEach { completion ->
            results.putIfAbsent(completion, SuggestionCandidate(text = completion))
        }

        // 5. Personal dictionary Bangla matches
        personalWords
            .filter { it.startsWith(avro.primary) && it != avro.primary }
            .take(2)
            .forEach { word ->
                results.putIfAbsent(word, SuggestionCandidate(text = word))
            }

        // 6. Contextual emoji chip
        if (emojiSuggestionsEnabled) {
            emojiTriggers[avro.primary]?.let { emoji ->
                results.putIfAbsent(emoji, SuggestionCandidate(text = emoji, isEmoji = true))
            }
        }

        return results.values.take(5)
    }

    private data class ScoredWord(val word: String, val score: Float)

    private fun findTopEnglishCorrections(input: String, limit: Int): List<ScoredWord> {
        val maxLenDiff = if (input.length <= 4) 1 else 2
        val maxAllowedScore = when {
            input.length <= 3 -> 1.15f
            input.length <= 5 -> 1.65f
            else -> 2.35f
        }
        val candidates = ArrayList<ScoredWord>(24)
        val inputFirst = input[0]
        val phoneticPeers = phoneticStartEquivalents[inputFirst].orEmpty()

        for ((rank, candidate) in EnglishLexicon.rankedWords.withIndex()) {
            val candLower = candidate.lowercase()
            if (candLower == input) continue
            if (abs(candLower.length - input.length) > maxLenDiff) continue

            // Smart first-letter pruning that STILL admits:
            // - exact first-letter match
            // - transposition of first 2 letters (e.g., hte -> the)
            // - dropped first letter (e.g., ecause -> because, nife -> knife, rite -> write, sychology -> psychology)
            // - adjacent QWERTY mistap on first key
            // - phonetic first-letter equivalents (fone -> phone, foto -> photo, c/k/s, j/g, z/s)
            if (input.length >= 4) {
                val candFirst = candLower[0]
                val matchesStart = candFirst == inputFirst ||
                    candFirst == input[1] ||
                    (candLower.length > 1 && candLower[1] == inputFirst) ||
                    isAdjacentOnQwerty(candFirst, inputFirst) ||
                    candFirst in phoneticPeers
                if (!matchesStart) continue
            }

            val dist = weightedDamerauLevenshtein(input, candLower)
            if (dist <= maxAllowedScore) {
                // Frequency tie-breaker: more common words get a gentle boost
                val freqPenalty = (rank.toFloat() / EnglishLexicon.rankedWords.size) * 0.25f
                candidates.add(ScoredWord(candidate, dist + freqPenalty))
            }
        }

        candidates.sortBy { it.score }
        return candidates.take(limit)
    }

    private fun findFuzzyBanglaAvroMatches(romanInput: String, limit: Int): List<String> {
        val normInput = normalizeBanglaRoman(romanInput)
        val scored = ArrayList<Pair<String, Float>>()

        for ((key, banglaList) in AvroDictionary.exactWords) {
            if (abs(key.length - romanInput.length) > 3) continue
            val normKey = normalizeBanglaRoman(key)
            if (normKey == normInput) {
                banglaList.firstOrNull()?.let { bn -> scored.add(bn to 0.1f) }
                continue
            }
            if (normKey.isNotEmpty() && normInput.isNotEmpty() &&
                normKey[0] != normInput[0] &&
                !isAdjacentOnQwerty(normKey[0], normInput[0])
            ) {
                continue
            }
            val rawDist = weightedDamerauLevenshtein(romanInput, key)
            val normDist = weightedDamerauLevenshtein(normInput, normKey)
            val dist = min(rawDist, normDist + 0.15f)
            if (dist <= 1.50f) {
                banglaList.firstOrNull()?.let { bn -> scored.add(bn to dist) }
            }
        }
        return scored.sortedBy { it.second }.map { it.first }.distinct().take(limit)
    }

    /**
     * Normalizes phonetic Bangla Roman spellings so alternative user habits
     * (v/bh, f/ph, ee/i, oo/u, sh/s, chh/ch, z/j, double letters) match cleanly.
     */
    private fun normalizeBanglaRoman(s: String): String {
        val replaced = s.lowercase()
            .replace("bh", "v")
            .replace("ph", "f")
            .replace("chh", "c")
            .replace("ch", "c")
            .replace("shh", "s")
            .replace("sh", "s")
            .replace("kkh", "kh")
            .replace("ee", "i")
            .replace("ii", "i")
            .replace("oo", "u")
            .replace("uu", "u")
            .replace("aa", "a")
            .replace('z', 'j')
            .replace('y', 'i')
        val collapsed = StringBuilder(replaced.length)
        for (ch in replaced) {
            if (collapsed.isEmpty() || collapsed.last() != ch) {
                collapsed.append(ch)
            }
        }
        return collapsed.toString()
    }

    /**
     * Optimal String Alignment (Damerau-Levenshtein) weighted by QWERTY proximity,
     * English vowel confusion, phonetic similarity, and accidental single/double-letter errors:
     * - Double-letter insertion/deletion (tommorow <-> tomorrow, recomend <-> recommend): cost 0.42
     * - Vowel-to-vowel confusion (definately <-> definitely, calender <-> calendar): cost 0.55
     * - Phonetic consonant pair (c/k, c/s, f/p, j/g, s/z): cost 0.60
     * - Adjacent QWERTY substitution (gppd <-> good, thsnks <-> thanks): cost 0.62
     * - Adjacent transposition (teh <-> the, keybaord <-> keyboard): cost 0.78
     * - Standard insertion / deletion / distant substitution: cost 1.0
     */
    internal fun weightedDamerauLevenshtein(a: String, b: String): Float {
        val m = a.length
        val n = b.length
        val dp = Array(m + 1) { FloatArray(n + 1) }

        for (i in 0..m) dp[i][0] = i.toFloat()
        for (j in 0..n) dp[0][j] = j.toFloat()

        for (i in 1..m) {
            for (j in 1..n) {
                val ca = a[i - 1]
                val cb = b[j - 1]
                val subCost = when {
                    ca == cb -> 0f
                    ca in vowels && cb in vowels -> 0.55f
                    isPhoneticConsonantPair(ca, cb) -> 0.60f
                    isAdjacentOnQwerty(ca, cb) -> 0.62f
                    else -> 1.0f
                }
                // Lower cost when deleting/inserting a repeated adjacent character (e.g. double-letter typos)
                val delCost = if (i > 1 && a[i - 1] == a[i - 2]) 0.42f else 1.0f
                val insCost = if (j > 1 && b[j - 1] == b[j - 2]) 0.42f else 1.0f

                var best = min(
                    min(dp[i - 1][j] + delCost, dp[i][j - 1] + insCost),
                    dp[i - 1][j - 1] + subCost
                )
                // Adjacent character transposition
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, dp[i - 2][j - 2] + 0.78f)
                }
                dp[i][j] = best
            }
        }
        return dp[m][n]
    }

    private fun isPhoneticConsonantPair(c1: Char, c2: Char): Boolean {
        val a = minOf(c1, c2)
        val b = maxOf(c1, c2)
        return (a == 'c' && (b == 'k' || b == 's')) ||
            (a == 'f' && b == 'p') ||
            (a == 'g' && b == 'j') ||
            (a == 'k' && b == 'q') ||
            (a == 's' && b == 'z') ||
            (a == 'v' && b == 'w')
    }

    private fun isAdjacentOnQwerty(c1: Char, c2: Char): Boolean {
        val p1 = qwertyCoords[c1] ?: return false
        val p2 = qwertyCoords[c2] ?: return false
        return hypot((p1.first - p2.first).toDouble(), (p1.second - p2.second).toDouble()) <= 1.45
    }

    private fun matchCapitalization(source: String, target: String): String {
        if (source.isEmpty() || target.isEmpty()) return target
        return when {
            source.length > 1 && source.all { !it.isLetter() || it.isUpperCase() } -> target.uppercase()
            source[0].isUpperCase() -> target.replaceFirstChar { it.uppercaseChar() }
            else -> target
        }
    }
}
