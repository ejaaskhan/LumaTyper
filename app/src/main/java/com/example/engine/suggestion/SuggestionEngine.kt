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
 * Intelligent multilingual suggestion, Damerau-Levenshtein + QWERTY-proximity spellcheck,
 * word completion, Bangla Avro fuzzy matching, next-word prediction, and emoji trigger engine.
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
        "could" to listOf("you", "be", "we", "not")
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
        "where are" to listOf("you", "we", "they")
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
        "কেমন" to listOf("আছো", "আছেন", "লাগছে", "হয়েছে"),
        "ভালো" to listOf("আছি", "লাগে", "থেকো", "কাজ"),
        "শুভ" to listOf("সকাল", "রাত্রি", "জন্মদিন", "নববর্ষ"),
        "আমার" to listOf("সোনার", "নাম", "মনে", "কাছে"),
        "তোমার" to listOf("নাম", "খবর", "সাথে", "জন্য"),
        "বাংলা" to listOf("ভাষা", "লিখছি", "দেশ", "কবিতা"),
        "বাংলাদেশ" to listOf("আমার", "একটি", "সুন্দর"),
        "ধন্যবাদ" to listOf("আপনাকে", "তোমাকে", "ভাই", "বন্ধু"),
        "তুমি" to listOf("কেমন", "কোথায়", "কি", "আমার"),
        "আপনি" to listOf("কেমন", "কোথায়", "ভালো"),
        "আসসালামু" to listOf("আলাইকুম"),
        "অনেক" to listOf("ধন্যবাদ", "সুন্দর", "ভালো", "দিন"),
        "খুব" to listOf("সুন্দর", "ভালো", "খুশি", "দরকার")
    )

    private val banglaTrigrams: Map<String, List<String>> = mapOf(
        "তুমি কেমন" to listOf("আছো", "আছো?"),
        "আপনি কেমন" to listOf("আছেন", "আছেন?"),
        "আমি ভালো" to listOf("আছি", "বাসি"),
        "আমার সোনার" to listOf("বাংলা"),
        "অনেক অনেক" to listOf("ধন্যবাদ", "ভালোবাসা"),
        "শুভ জন্মদিন" to listOf("বন্ধু", "ভাই", "আপু")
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
     * honoring the user's selected [autocorrectLevel].
     */
    fun autoCorrectEnglishWord(
        word: String,
        autocorrectEnabled: Boolean,
        personalWords: List<String> = emptyList(),
        autocorrectLevel: AutocorrectLevel = if (autocorrectEnabled) AutocorrectLevel.MODERATE else AutocorrectLevel.OFF
    ): String {
        if (!autocorrectEnabled || autocorrectLevel == AutocorrectLevel.OFF || word.length < 2) return word
        val lower = word.lowercase()

        // Never override exact valid lexicon or learned personal words
        if (EnglishLexicon.wordRankMap.containsKey(lower)) return word
        if (personalWords.any { it.equals(word, ignoreCase = true) }) return word

        // 1. Direct high-confidence typo / contraction fix
        EnglishLexicon.directCorrections[lower]?.let { fixed ->
            if (fixed != lower) return matchCapitalization(word, fixed)
        }

        // 2. High-confidence Damerau-Levenshtein + QWERTY proximity match scaled by AutocorrectLevel
        if (lower.length >= 3) {
            val best = findTopEnglishCorrections(lower, limit = 1).firstOrNull()
            if (best != null && best.score <= autocorrectLevel.maxAutoFixScore) {
                return matchCapitalization(word, best.word)
            }
        }
        return word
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
        val isExactKnownWord = EnglishLexicon.wordRankMap.containsKey(lower) ||
            personalWords.any { it.equals(composing, ignoreCase = true) }

        // 1. Direct typo/contraction correction takes top slot if unknown word
        if (autocorrectEnabled || spellCheckEnabled) {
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

        // 2. Context-boosted completions: if previous words strongly predict a word starting with `lower`, promote it!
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
            findTopEnglishCorrections(lower, limit = 3)
        } else {
            emptyList()
        }

        val autoThreshold = if (autocorrectEnabled) autocorrectLevel.maxAutoFixScore else 1.25f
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

        // If exact dictionary match doesn't exist, check close fuzzy Avro Roman keys
        val exactInDict = AvroDictionary.exactWords.containsKey(lower)
        val fuzzyBangla = if (spellCheckEnabled && !exactInDict && lower.length >= 3) {
            findFuzzyBanglaAvroMatches(lower, limit = 2)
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

        // 2. Fuzzy phonetic spelling suggestions
        fuzzyBangla.forEach { bn ->
            results.putIfAbsent(bn, SuggestionCandidate(text = bn, isCorrection = true))
        }

        // 3. Alternative transliterations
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
        val maxAllowedScore = if (input.length <= 4) 1.35f else 2.25f
        val candidates = ArrayList<ScoredWord>(16)

        for ((rank, candidate) in EnglishLexicon.rankedWords.withIndex()) {
            val candLower = candidate.lowercase()
            if (candLower == input) continue
            if (abs(candLower.length - input.length) > maxLenDiff) continue
            // Fast first-letter / shared-char pruning for responsiveness on mid-range phones
            if (input.length >= 4 &&
                candLower[0] != input[0] &&
                candLower[0] != input[1] &&
                !isAdjacentOnQwerty(candLower[0], input[0])
            ) {
                continue
            }

            val dist = weightedDamerauLevenshtein(input, candLower)
            if (dist <= maxAllowedScore) {
                // Frequency tie-breaker: more common words get a gentle boost
                val freqPenalty = (rank.toFloat() / EnglishLexicon.rankedWords.size) * 0.28f
                candidates.add(ScoredWord(candidate, dist + freqPenalty))
            }
        }

        candidates.sortBy { it.score }
        return candidates.take(limit)
    }

    private fun findFuzzyBanglaAvroMatches(romanInput: String, limit: Int): List<String> {
        val scored = ArrayList<Pair<String, Float>>()
        for ((key, banglaList) in AvroDictionary.exactWords) {
            if (abs(key.length - romanInput.length) > 2) continue
            if (key[0] != romanInput[0] && !isAdjacentOnQwerty(key[0], romanInput[0])) continue
            val dist = weightedDamerauLevenshtein(romanInput, key)
            if (dist <= 1.45f) {
                banglaList.firstOrNull()?.let { bn -> scored.add(bn to dist) }
            }
        }
        return scored.sortedBy { it.second }.map { it.first }.distinct().take(limit)
    }

    /**
     * Optimal String Alignment (Damerau-Levenshtein) weighted by QWERTY key proximity:
     * - Adjacent transposition (e.g. "teh" <-> "the", "keybaord" <-> "keyboard"): cost 0.85
     * - Adjacent QWERTY substitution (e.g. "gppd" <-> "good", "thsnks" <-> "thanks"): cost 0.65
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
                val subCost = when {
                    a[i - 1] == b[j - 1] -> 0f
                    isAdjacentOnQwerty(a[i - 1], b[j - 1]) -> 0.65f
                    else -> 1.0f
                }
                var best = min(
                    min(dp[i - 1][j] + 1.0f, dp[i][j - 1] + 1.0f),
                    dp[i - 1][j - 1] + subCost
                )
                // Adjacent character transposition
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, dp[i - 2][j - 2] + 0.85f)
                }
                dp[i][j] = best
            }
        }
        return dp[m][n]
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
