package com.example

import android.view.inputmethod.EditorInfo
import com.example.core.model.AutocorrectLevel
import com.example.core.model.EnterActionType
import com.example.core.model.KeyboardLanguage
import com.example.core.model.KeyboardSettings
import com.example.core.model.KeyboardThemeType
import com.example.core.model.SmartPasteConfig
import com.example.core.model.SmartPasteProfile
import com.example.core.model.SmartPasteStatus
import com.example.engine.avro.AvroPhoneticEngine
import com.example.engine.smartpaste.GraphemeSegmenter
import com.example.engine.smartpaste.SmartPasteEngine
import com.example.engine.smartpaste.TextCommitTarget
import com.example.engine.suggestion.SuggestionEngine
import com.example.ime.EmojiCatalog
import com.example.ime.EmojiSkinTone
import com.example.ime.LumaTyperImeService
import com.example.ui.theme.KeyboardThemeManager
import com.example.update.VersionComparator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class LumaTyperEngineTest {

    private val avro = AvroPhoneticEngine()
    private val suggestions = SuggestionEngine(avro)

    @Test
    fun avroCorePromptBenchmarksTransliterateAccurately() {
        assertEquals("আমি", avro.transliterateWord("ami").primary)
        assertEquals("বাংলা", avro.transliterateWord("bangla").primary)
        assertEquals("কেমন আছো", avro.transliterateText("kemon acho"))
        assertEquals("ভালোবাসি", avro.transliterateWord("bhalobashi").primary)
        assertEquals("পৃথিবী", avro.transliterateWord("prithibi").primary)
    }

    @Test
    fun avroRuleEngineHandlesConjunctsKarsPholasAndPunctuation() {
        // Conjuncts (যুক্তাক্ষর) via rule engine directly
        assertEquals("বন্ধু", avro.parsePhoneticRules("bondhu"))
        assertEquals("শক্তি", avro.parsePhoneticRules("shokti"))
        assertEquals("বৃষ্টি", avro.parsePhoneticRules("brriShTi"))
        assertEquals("স্বাধীন", avro.parsePhoneticRules("swadhIn"))
        assertEquals("কর্ম", avro.parsePhoneticRules("kormo"))
        assertEquals("ক্ষমা", avro.parsePhoneticRules("kkhoma"))
        assertEquals("বিজ্ঞান", avro.parsePhoneticRules("bijNGan"))
        assertEquals("বাংলা", avro.parsePhoneticRules("bangla"))

        // Special signs, digits, dari
        assertEquals("চাঁদ", avro.parsePhoneticRules("cha^d"))
        assertEquals("দুঃখ", avro.parsePhoneticRules("du:kho"))
        assertEquals("সৎ", avro.parsePhoneticRules("sot`"))
        assertEquals("।", avro.parsePhoneticRules("."))
        assertEquals(".", avro.parsePhoneticRules(".."))
        assertEquals("১২৩৪৫৬৭৮৯০", avro.parsePhoneticRules("1234567890"))
    }

    @Test
    fun avroProvidesAlternativeTransliterations() {
        val acho = avro.transliterateWord("acho")
        assertEquals("আছো", acho.primary)
        assertTrue(acho.alternatives.isNotEmpty())

        val bhalobashi = avro.transliterateWord("bhalobashi")
        assertEquals("ভালোবাসি", bhalobashi.primary)
        assertTrue(bhalobashi.alternatives.contains("ভালবাসি"))
    }

    @Test
    fun graphemeSegmenterPreservesBanglaConjunctsKarsAndComplexEmojis() {
        val sample = "বাংলা বৃষ্টি 👨‍👩‍👧‍👦👍🏽🇧🇩\r\nOK"
        val clusters = GraphemeSegmenter.segment(sample)

        // Joined output equals normalized text
        assertEquals("বাংলা বৃষ্টি 👨‍👩‍👧‍👦👍🏽🇧🇩\nOK", clusters.joinToString(""))

        // Verify indivisible clusters
        assertTrue("Expected বা + ং or বাং intact", clusters.contains("বাং"))
        assertTrue("Expected লা intact", clusters.contains("লা"))
        assertTrue("Expected বৃ intact", clusters.contains("বৃ"))
        assertTrue("Expected ষ্টি conjunct + kar intact", clusters.contains("ষ্টি"))
        assertTrue("Expected ZWJ family emoji intact", clusters.contains("👨‍👩‍👧‍👦"))
        assertTrue("Expected skin-tone emoji intact", clusters.contains("👍🏽"))
        assertTrue("Expected flag emoji intact", clusters.contains("🇧🇩"))
        assertTrue("Expected normalized newline", clusters.contains("\n"))
    }

    @Test
    fun smartPasteInstantProfileCommitsAtomically() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val engine = SmartPasteEngine(
            scope = this,
            mainDispatcher = dispatcher,
            workerDispatcher = dispatcher,
            random = Random(42)
        )
        val commits = mutableListOf<String>()
        val text = "Hello\nআমি বাংলা ভালোবাসি 🇧🇩"

        engine.start(
            text = text,
            config = SmartPasteConfig(profile = SmartPasteProfile.INSTANT),
            target = TextCommitTarget { chunk ->
                commits.add(chunk)
                true
            }
        )
        advanceUntilIdle()

        assertEquals(1, commits.size)
        assertEquals(text, commits.first())
        assertEquals(SmartPasteStatus.COMPLETED, engine.state.value.status)
        assertEquals(text.length, engine.state.value.charsDone)
    }

    @Test
    fun smartPasteScheduleDiffersByProfileAndRespectsPunctuation() {
        val dummyScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)
        val engine = SmartPasteEngine(dummyScope, random = Random(7))
        val sample = "Hello, world.\nNew paragraph!"
        val clusters = GraphemeSegmenter.segment(sample)

        val fastMs = engine.computeDelaySchedule(
            clusters,
            SmartPasteConfig(profile = SmartPasteProfile.FAST_HUMAN)
        ).sum()
        val moderateMs = engine.computeDelaySchedule(
            clusters,
            SmartPasteConfig(profile = SmartPasteProfile.MODERATE_HUMAN)
        ).sum()
        val slowMs = engine.computeDelaySchedule(
            clusters,
            SmartPasteConfig(profile = SmartPasteProfile.SLOW_HUMAN)
        ).sum()

        assertTrue("Fast ($fastMs) should be faster than Moderate ($moderateMs)", fastMs < moderateMs)
        assertTrue("Moderate ($moderateMs) should be faster than Slow ($slowMs)", moderateMs < slowMs)
    }

    @Test
    fun smartPasteStopsSafelyWhenInputConnectionBecomesInvalid() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val engine = SmartPasteEngine(
            scope = this,
            mainDispatcher = dispatcher,
            workerDispatcher = dispatcher,
            random = Random(1)
        )
        var count = 0

        engine.start(
            text = "Testing connection loss safety",
            config = SmartPasteConfig(profile = SmartPasteProfile.FAST_HUMAN),
            target = TextCommitTarget {
                count++
                count <= 3 // Fail on 4th cluster simulating app/field switch
            }
        )
        advanceUntilIdle()

        assertEquals(SmartPasteStatus.ERROR, engine.state.value.status)
        assertFalse(engine.state.value.isActive)
        assertEquals(3, engine.state.value.clustersDone)
    }

    @Test
    fun suggestionEngineHandlesEnglishAutocorrectAndBanglaNextWords() {
        assertEquals("the", suggestions.autoCorrectEnglishWord("teh", true))
        assertEquals("I'm", suggestions.autoCorrectEnglishWord("im", true))
        assertEquals("Receive", suggestions.autoCorrectEnglishWord("Recieve", true))

        val bnNext = suggestions.suggest(
            language = KeyboardLanguage.BANGLA_AVRO,
            composingWord = "",
            previousWord = "কেমন",
            personalWords = emptyList(),
            autocorrectEnabled = true,
            nextWordEnabled = true
        )
        assertTrue(bnNext.any { it.text == "আছো" })

        val enEmoji = suggestions.suggest(
            language = KeyboardLanguage.ENGLISH,
            composingWord = "love",
            previousWord = "",
            personalWords = emptyList(),
            autocorrectEnabled = true,
            nextWordEnabled = true
        )
        assertTrue(enEmoji.any { it.text == "❤️" && it.isEmoji })
    }

    @Test
    fun suggestionEngineDetectsTranspositionsAndQwertyAdjacentTypos() {
        // Adjacent transpositions & missing letters
        assertEquals("keyboard", suggestions.autoCorrectEnglishWord("keybaord", true))
        assertEquals("tomorrow", suggestions.autoCorrectEnglishWord("tomorow", true))
        assertEquals("beautiful", suggestions.autoCorrectEnglishWord("beautful", true))
        assertEquals("thanks", suggestions.autoCorrectEnglishWord("thsnks", true))
        assertEquals("problem", suggestions.autoCorrectEnglishWord("problrm", true))
        assertEquals("good", suggestions.autoCorrectEnglishWord("gppd", true))

        // Suggestion bar ranks accurate spelling fix as primary
        val candidates = suggestions.suggest(
            language = KeyboardLanguage.ENGLISH,
            composingWord = "keybaord",
            previousWord = "",
            personalWords = emptyList(),
            autocorrectEnabled = true,
            nextWordEnabled = true
        )
        assertTrue(
            "Expected 'keyboard' in suggestions, got ${candidates.map { it.text }}",
            candidates.any { it.text.equals("keyboard", ignoreCase = true) }
        )

        // Fuzzy Bangla Avro suggestion for common phonetic spelling variants
        val bnCandidates = suggestions.suggest(
            language = KeyboardLanguage.BANGLA_AVRO,
            composingWord = "bhalobasi",
            previousWord = "",
            personalWords = emptyList(),
            autocorrectEnabled = true,
            nextWordEnabled = true
        )
        assertTrue(
            "Expected ভালোবাসি in Bangla suggestions, got ${bnCandidates.map { it.text }}",
            bnCandidates.any { it.text == "ভালোবাসি" || it.text == "ভালবাসি" }
        )
    }

    @Test
    fun enterActionOptionsResolveAccurately() {
        assertEquals(EnterActionType.RETURN, LumaTyperImeService.resolveEnterAction(null))
        assertEquals(
            EnterActionType.SEARCH,
            LumaTyperImeService.resolveEnterActionFromOptions(EditorInfo.IME_ACTION_SEARCH)
        )
        assertEquals(
            EnterActionType.SEND,
            LumaTyperImeService.resolveEnterActionFromOptions(EditorInfo.IME_ACTION_SEND)
        )
        assertEquals(
            EnterActionType.DONE,
            LumaTyperImeService.resolveEnterActionFromOptions(EditorInfo.IME_ACTION_DONE)
        )
        assertEquals(
            EnterActionType.NEXT,
            LumaTyperImeService.resolveEnterActionFromOptions(EditorInfo.IME_ACTION_NEXT)
        )
        assertEquals(
            EnterActionType.GO,
            LumaTyperImeService.resolveEnterActionFromOptions(EditorInfo.IME_ACTION_GO)
        )
        assertEquals(
            EnterActionType.RETURN,
            LumaTyperImeService.resolveEnterActionFromOptions(
                EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_ENTER_ACTION
            )
        )
    }

    @Test
    fun emojiCatalogHasRichCollectionAndSkinToneModifiers() {
        assertTrue(
            "Expected large emoji library (>= 800), got ${EmojiCatalog.totalCount}",
            EmojiCatalog.totalCount >= 800
        )
        assertTrue(EmojiCatalog.supportsSkinTone("👍"))
        assertEquals("👍🏽", EmojiCatalog.applySkinTone("👍", EmojiSkinTone.MEDIUM))
        assertEquals("👍", EmojiCatalog.applySkinTone("👍", EmojiSkinTone.DEFAULT))
        assertEquals(6, EmojiCatalog.skinToneVariants("👋").size)
    }

    @Test
    fun suggestionEngineSupportsTrigramsContextBoostShorthandsAndAutocorrectLevels() {
        // English trigram next-word prediction
        val enTrigram = suggestions.suggest(
            language = KeyboardLanguage.ENGLISH,
            composingWord = "",
            previousWord = "are",
            previousTwoWords = "how are",
            personalWords = emptyList(),
            autocorrectEnabled = true,
            nextWordEnabled = true
        )
        assertTrue(
            "Expected 'you' after 'how are', got ${enTrigram.map { it.text }}",
            enTrigram.any { it.text.equals("you", ignoreCase = true) }
        )

        // Bangla trigram next-word prediction
        val bnTrigram = suggestions.suggest(
            language = KeyboardLanguage.BANGLA_AVRO,
            composingWord = "",
            previousWord = "ভালো",
            previousTwoWords = "আমি ভালো",
            personalWords = emptyList(),
            autocorrectEnabled = true,
            nextWordEnabled = true
        )
        assertTrue(
            "Expected 'আছি' after 'আমি ভালো', got ${bnTrigram.map { it.text }}",
            bnTrigram.any { it.text == "আছি" }
        )

        // Context-boosted prefix completion
        val ctxPrefix = suggestions.suggest(
            language = KeyboardLanguage.ENGLISH,
            composingWord = "m",
            previousWord = "good",
            previousTwoWords = "",
            personalWords = emptyList(),
            autocorrectEnabled = true,
            nextWordEnabled = true
        )
        assertEquals("morning", ctxPrefix.firstOrNull()?.text)

        // Shorthand expansion in suggestions and AutocorrectLevel gating
        val shorthandSuggestions = suggestions.suggest(
            language = KeyboardLanguage.ENGLISH,
            composingWord = "tmrw",
            previousWord = "",
            previousTwoWords = "",
            personalWords = emptyList(),
            autocorrectEnabled = true,
            nextWordEnabled = true
        )
        assertTrue(
            "Expected 'tomorrow' suggestion for 'tmrw', got ${shorthandSuggestions.map { it.text }}",
            shorthandSuggestions.any { it.text.equals("tomorrow", ignoreCase = true) }
        )
        assertEquals(
            "the",
            suggestions.autoCorrectEnglishWord("teh", true, autocorrectLevel = AutocorrectLevel.MODERATE)
        )
        assertEquals(
            "teh",
            suggestions.autoCorrectEnglishWord("teh", true, autocorrectLevel = AutocorrectLevel.OFF)
        )
    }

    @Test
    fun amoledBlackThemeUsesTrueBlackBackgrounds() {
        val palette = KeyboardThemeManager.resolve(KeyboardSettings(themeType = KeyboardThemeType.AMOLED_BLACK))
        assertTrue(palette.isDark)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF000000), palette.toolbarSurface)
        assertEquals(null, palette.backgroundDrawableRes)
    }

    @Test
    fun ridmikOvroBanglaRulesMatchNaturalTyping() {
        // Post-vowel 'o' -> ও (খাও, যাও, দাও, দিও)
        assertEquals("খাও", avro.parsePhoneticRules("khao"))
        assertEquals("যাও", avro.parsePhoneticRules("zao"))
        assertEquals("যাও", avro.transliterateWord("jao").primary)
        assertEquals("দাও", avro.parsePhoneticRules("dao"))
        assertEquals("দিও", avro.parsePhoneticRules("dio"))

        // Everyday 'oi'/'ou' vs explicit Ridmik uppercase 'OI'/'OU'
        assertEquals("বই", avro.parsePhoneticRules("boi"))
        assertEquals("দই", avro.parsePhoneticRules("doi"))
        assertEquals("বউ", avro.parsePhoneticRules("bou"))
        assertEquals("বৈ", avro.parsePhoneticRules("bOI"))
        assertEquals("নৌকা", avro.parsePhoneticRules("nOUka"))
        assertEquals("তৈরি", avro.transliterateWord("toiri").primary)
        assertEquals("নৌকা", avro.transliterateWord("nouka").primary)
        assertTrue(avro.transliterateWord("boi").alternatives.contains("বৈ"))

        // Natural Ridmik 'w' & 'y' & 'r+y' rules
        assertEquals("হওয়া", avro.parsePhoneticRules("howa"))
        assertEquals("খাওয়া", avro.parsePhoneticRules("khawa"))
        assertEquals("দেওয়া", avro.parsePhoneticRules("dewa"))
        assertEquals("হয়ে", avro.parsePhoneticRules("hoye"))
        assertEquals("র‍্যাব", avro.parsePhoneticRules("ryab"))

        // Complete conjuncts (cch, cc, shch, gG)
        assertEquals("ইচ্ছা", avro.parsePhoneticRules("iccha"))
        assertEquals("হচ্ছে", avro.parsePhoneticRules("hocche"))
        assertEquals("বাচ্চা", avro.parsePhoneticRules("bacca"))
        assertEquals("নিশ্চয়", avro.parsePhoneticRules("nishchoy"))
        assertEquals("টাকা", avro.parsePhoneticRules("Taka"))

        // Full natural sentences
        assertEquals("আমি বাংলা ভালোবাসি।", avro.transliterateText("ami bangla bhalobashi."))
        assertEquals("তুমি কেমন আছো?", avro.transliterateText("tumi kemon acho?"))
        assertEquals("তারা এখন বাড়ি যাচ্ছে।", avro.transliterateText("tara ekhon bari jacche."))
    }

    @Test
    fun upgradedSpellingEngineHandlesPhoneticVowelDoubleLetterAndProtectsValidWords() {
        // Phonetic first-letter & dropped first-letter typos
        assertEquals("phone", suggestions.autoCorrectEnglishWord("fone", true))
        assertEquals("knife", suggestions.autoCorrectEnglishWord("nife", true))
        assertEquals("psychology", suggestions.autoCorrectEnglishWord("sychology", true))
        assertEquals("because", suggestions.autoCorrectEnglishWord("ecause", true))

        // Vowel confusion & double-letter errors
        assertEquals("definitely", suggestions.autoCorrectEnglishWord("definately", true))
        assertEquals("accommodate", suggestions.autoCorrectEnglishWord("accomodate", true))
        assertEquals("recommend", suggestions.autoCorrectEnglishWord("recomend", true))
        assertEquals("embarrass", suggestions.autoCorrectEnglishWord("embarass", true))
        assertEquals("calendar", suggestions.autoCorrectEnglishWord("calender", true))
        assertEquals("separate", suggestions.autoCorrectEnglishWord("seperate", true))

        // Must NOT falsely auto-correct valid inflections, acronyms, or mixed-case brands
        assertEquals("downloading", suggestions.autoCorrectEnglishWord("downloading", true))
        assertEquals("smoothly", suggestions.autoCorrectEnglishWord("smoothly", true))
        assertEquals("APK", suggestions.autoCorrectEnglishWord("APK", true))
        assertEquals("GitHub", suggestions.autoCorrectEnglishWord("GitHub", true))
        assertEquals("v2", suggestions.autoCorrectEnglishWord("v2", true))

        // Bangla fuzzy phonetic matching
        val bnFuzzy = suggestions.suggest(
            language = KeyboardLanguage.BANGLA_AVRO,
            composingWord = "porikha",
            previousWord = "",
            personalWords = emptyList(),
            autocorrectEnabled = true,
            nextWordEnabled = true
        )
        assertTrue(
            "Expected পরীক্ষা for porikha, got ${bnFuzzy.map { it.text }}",
            bnFuzzy.any { it.text == "পরীক্ষা" }
        )
    }

    @Test
    fun versionComparatorHandlesSemVerEdgeCasesAndGitHubReleaseJson() {
        // Basic, multi-segment, v-prefix, and numeric ordering
        assertTrue(VersionComparator.isUpdateAvailable("1.0", "1.0.1"))
        assertTrue(VersionComparator.isUpdateAvailable("1.0.1", "v1.1.0"))
        assertTrue(VersionComparator.isUpdateAvailable("1.2", "1.10"))
        assertFalse(VersionComparator.isUpdateAvailable("1.1.0", "v1.1.0"))
        assertFalse(VersionComparator.isUpdateAvailable("1.2.0", "1.2"))
        assertFalse(VersionComparator.isUpdateAvailable("2.0.0", "1.9.9"))

        // Pre-release ordering per SemVer 2.0
        assertTrue(VersionComparator.isUpdateAvailable("1.2.0-beta.1", "1.2.0"))
        assertTrue(VersionComparator.isUpdateAvailable("1.2.0-alpha.1", "1.2.0-beta.1"))
        assertFalse(VersionComparator.isUpdateAvailable("1.2.0", "1.2.0-rc.1"))

        // Official GitHub Release JSON parsing (prefers release APK over debug APK)
        val sampleJson = """
            {
              "tag_name": "v1.2.0",
              "name": "LumaTyper v1.2.0",
              "published_at": "2026-12-16T10:30:00Z",
              "prerelease": false,
              "html_url": "https://github.com/ejaaskhan/LumaTyper/releases/tag/v1.2.0",
              "body": "Improved Bangla Ovro typing and in-app updates.",
              "assets": [
                {
                  "name": "LumaTyper-v1.2.0-debug.apk",
                  "size": 12000000,
                  "browser_download_url": "https://github.com/ejaaskhan/LumaTyper/releases/download/v1.2.0/LumaTyper-v1.2.0-debug.apk"
                },
                {
                  "name": "LumaTyper-v1.2.0.apk",
                  "size": 10485760,
                  "browser_download_url": "https://github.com/ejaaskhan/LumaTyper/releases/download/v1.2.0/LumaTyper-v1.2.0.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = VersionComparator.parseLatestReleaseJson(sampleJson)
        assertNotNull(parsed)
        assertEquals("1.2.0", parsed!!.normalizedVersion)
        assertEquals("LumaTyper-v1.2.0.apk", parsed.apkAssetName)
        assertEquals(10485760L, parsed.apkSizeBytes)
        assertEquals("2026-12-16", VersionComparator.formatReleaseDate(parsed.publishedAt))
        assertEquals("10.0 MB", VersionComparator.formatByteSize(parsed.apkSizeBytes))

        // Rejects untrusted download URLs
        val untrustedJson = """
            {
              "tag_name": "v9.9.9",
              "assets": [
                {
                  "name": "LumaTyper-v9.9.9.apk",
                  "size": 5000000,
                  "browser_download_url": "https://evil.example.com/LumaTyper.apk"
                }
              ]
            }
        """.trimIndent()
        assertNull(VersionComparator.parseLatestReleaseJson(untrustedJson))
    }
}
