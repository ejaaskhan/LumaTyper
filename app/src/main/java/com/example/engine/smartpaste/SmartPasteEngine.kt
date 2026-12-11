package com.example.engine.smartpaste

import com.example.core.model.SmartPasteConfig
import com.example.core.model.SmartPasteProfile
import com.example.core.model.SmartPasteState
import com.example.core.model.SmartPasteStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Abstraction over Android InputConnection commitment so SmartPasteEngine can run
 * identically inside LumaTyperImeService, Dashboard preview sandbox, and JVM unit tests.
 */
fun interface TextCommitTarget {
    /**
     * Commits [text] at the current cursor position.
     * Returns true if the target accepted the commit, false if the connection became invalid.
     */
    fun commitText(text: String): Boolean
}

/**
 * Human-paced Smart Paste engine with 4 preset speed profiles + Custom controller.
 *
 * Features:
 * - Unicode-safe grapheme segmentation via [GraphemeSegmenter]
 * - Variable natural intervals with triangular jitter
 * - Word-boundary pauses, comma pauses, sentence-end pauses (including Bangla dari '।'),
 *   and multiline / paragraph breaks
 * - Instant cancellation on Stop, focus loss, field switch, or invalid InputConnection
 * - Pause, Resume, Stop, and Restart with live progress & ETA
 */
class SmartPasteEngine(
    private val scope: CoroutineScope,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val random: Random = Random.Default
) {
    private val _state = MutableStateFlow(SmartPasteState())
    val state: StateFlow<SmartPasteState> = _state.asStateFlow()

    private var activeJob: Job? = null
    private var pausedFlag = MutableStateFlow(false)

    private var lastText: String = ""
    private var lastConfig: SmartPasteConfig = SmartPasteConfig()
    private var lastTarget: TextCommitTarget? = null
    private var lastTargetAppName: String = ""

    fun start(
        text: String,
        config: SmartPasteConfig,
        target: TextCommitTarget,
        targetAppName: String = ""
    ) {
        stopInternal(resetToIdle = false)

        val cleaned = text.replace("\r\n", "\n").replace("\r", "\n")
        if (cleaned.isEmpty()) {
            _state.value = SmartPasteState(
                status = SmartPasteStatus.ERROR,
                errorMessage = "Nothing to paste. Copy some text first."
            )
            return
        }

        lastText = cleaned
        lastConfig = config
        lastTarget = target
        lastTargetAppName = targetAppName
        pausedFlag.value = false

        val profile = config.effectiveProfile
        val clusters = GraphemeSegmenter.segment(cleaned)
        val totalChars = cleaned.length

        // Instant profile: single atomic commit
        if (profile == SmartPasteProfile.INSTANT) {
            activeJob = scope.launch(workerDispatcher) {
                val ok = withContext(mainDispatcher) { target.commitText(cleaned) }
                _state.value = if (ok) {
                    SmartPasteState(
                        status = SmartPasteStatus.COMPLETED,
                        fullText = cleaned,
                        clustersDone = clusters.size,
                        totalClusters = clusters.size,
                        charsDone = totalChars,
                        totalChars = totalChars,
                        estimatedRemainingMs = 0L,
                        activeProfile = profile,
                        targetAppName = targetAppName,
                        physicalKeyboardMode = false
                    )
                } else {
                    SmartPasteState(
                        status = SmartPasteStatus.ERROR,
                        fullText = cleaned,
                        totalClusters = clusters.size,
                        totalChars = totalChars,
                        activeProfile = profile,
                        targetAppName = targetAppName,
                        physicalKeyboardMode = false,
                        errorMessage = "Input field is no longer active."
                    )
                }
            }
            return
        }

        // Precompute natural delay schedule so ETA is smooth and accurate
        val scheduleMs = computeDelaySchedule(clusters, config)
        var remainingMs = scheduleMs.sum()

        _state.value = SmartPasteState(
            status = SmartPasteStatus.RUNNING,
            fullText = cleaned,
            clustersDone = 0,
            totalClusters = clusters.size,
            charsDone = 0,
            totalChars = totalChars,
            estimatedRemainingMs = remainingMs,
            activeProfile = profile,
            targetAppName = targetAppName,
            physicalKeyboardMode = config.simulatePhysicalKeyboard
        )

        activeJob = scope.launch(workerDispatcher) {
            var charsCommitted = 0
            try {
                for (index in clusters.indices) {
                    if (!isActive) return@launch

                    // Honor Pause state cleanly without busy spinning
                    while (pausedFlag.value && isActive) {
                        delay(60L)
                    }
                    if (!isActive) return@launch

                    val cluster = clusters[index]
                    val committed = withContext(mainDispatcher) {
                        target.commitText(cluster)
                    }
                    if (!committed) {
                        _state.value = _state.value.copy(
                            status = SmartPasteStatus.ERROR,
                            errorMessage = "Stopped safely because the text field changed or closed."
                        )
                        return@launch
                    }

                    charsCommitted += cluster.length
                    val stepDelay = scheduleMs[index]
                    remainingMs = max(0L, remainingMs - stepDelay)

                    _state.value = _state.value.copy(
                        status = if (pausedFlag.value) SmartPasteStatus.PAUSED else SmartPasteStatus.RUNNING,
                        clustersDone = index + 1,
                        charsDone = charsCommitted,
                        estimatedRemainingMs = remainingMs
                    )

                    if (index < clusters.lastIndex && stepDelay > 0L) {
                        // Sleep in short slices so Pause/Stop responds immediately
                        var slept = 0L
                        while (slept < stepDelay && isActive) {
                            while (pausedFlag.value && isActive) {
                                delay(60L)
                            }
                            if (!isActive) return@launch
                            val slice = minOf(45L, stepDelay - slept)
                            delay(slice)
                            slept += slice
                        }
                    }
                }

                _state.value = _state.value.copy(
                    status = SmartPasteStatus.COMPLETED,
                    clustersDone = clusters.size,
                    charsDone = totalChars,
                    estimatedRemainingMs = 0L
                )
            } catch (_: CancellationException) {
                // Clean cancellation handled by stop()
            }
        }
    }

    fun pause() {
        if (_state.value.status == SmartPasteStatus.RUNNING) {
            pausedFlag.value = true
            _state.value = _state.value.copy(status = SmartPasteStatus.PAUSED)
        }
    }

    fun resume() {
        if (_state.value.status == SmartPasteStatus.PAUSED) {
            pausedFlag.value = false
            _state.value = _state.value.copy(status = SmartPasteStatus.RUNNING)
        }
    }

    fun stop() {
        stopInternal(resetToIdle = false)
    }

    fun reset() {
        stopInternal(resetToIdle = true)
    }

    fun restart(targetOverride: TextCommitTarget? = null) {
        val target = targetOverride ?: lastTarget ?: return
        if (lastText.isNotEmpty()) {
            start(lastText, lastConfig, target, lastTargetAppName)
        }
    }

    private fun stopInternal(resetToIdle: Boolean) {
        pausedFlag.value = false
        activeJob?.cancel()
        activeJob = null
        val current = _state.value
        _state.value = if (resetToIdle) {
            SmartPasteState()
        } else if (current.isActive) {
            current.copy(status = SmartPasteStatus.STOPPED, estimatedRemainingMs = 0L)
        } else {
            current
        }
    }

    /**
     * Computes a human-cadence delay (ms) after each grapheme cluster based on
     * WPM, variation jitter, word boundaries, punctuation, and paragraph breaks.
     */
    fun computeDelaySchedule(clusters: List<String>, config: SmartPasteConfig): LongArray {
        if (clusters.isEmpty() || config.effectiveProfile == SmartPasteProfile.INSTANT) {
            return LongArray(clusters.size) { 0L }
        }
        val wpm = config.effectiveWpm.coerceAtLeast(10)
        // Standard typing metric: 1 word = 5 characters -> ms per char = 60_000 / (wpm * 5)
        val baseMs = 60_000.0 / (wpm * 5.0)
        val variation = config.effectiveVariation.toDouble()
        val punctMult = config.effectivePunctuationMultiplier.toDouble()
        val paragraphDelay = config.effectiveParagraphDelayMs

        val schedule = LongArray(clusters.size)
        var consecutiveCharsInWord = 0

        for (i in clusters.indices) {
            val token = clusters[i]
            val nextToken = clusters.getOrNull(i + 1)

            // Triangular random jitter centered at 0 in [-variation, +variation]
            val jitter = ((random.nextDouble() + random.nextDouble()) - 1.0) * variation
            var delayMs = baseMs * (1.0 + jitter)

            when {
                token == "\n" -> {
                    consecutiveCharsInWord = 0
                    // Double newline (blank line between paragraphs) gets full paragraph delay
                    delayMs = if (nextToken == "\n") {
                        (paragraphDelay * 0.55) + (baseMs * 0.8)
                    } else {
                        paragraphDelay.toDouble() * (0.85 + random.nextDouble() * 0.3)
                    }
                }
                token == " " || token == "\t" -> {
                    // Word-boundary breath pause
                    val longWordBonus = if (consecutiveCharsInWord >= 7) 1.35 else 1.15
                    delayMs = baseMs * longWordBonus * (1.0 + jitter * 0.8)
                    consecutiveCharsInWord = 0
                }
                token in setOf(".", "!", "?", "।", "…") -> {
                    // Sentence ending pause
                    delayMs = baseMs * punctMult * (1.15 + random.nextDouble() * 0.35)
                    consecutiveCharsInWord = 0
                }
                token in setOf(",", ";", ":", "—", "–", "-") -> {
                    // Mid-sentence clause pause
                    delayMs = baseMs * (1.0 + (punctMult - 1.0) * 0.6) * (0.9 + random.nextDouble() * 0.25)
                    consecutiveCharsInWord = 0
                }
                else -> {
                    consecutiveCharsInWord++
                    // Subtle natural micro-rhythm: slightly faster inside familiar word bursts,
                    // occasional tiny hesitation at char 1 of a new word
                    if (consecutiveCharsInWord == 1 && i > 0) {
                        delayMs *= 1.12
                    } else if (consecutiveCharsInWord in 3..5) {
                        delayMs *= 0.90
                    }
                }
            }

            schedule[i] = max(18L, delayMs.roundToLong())
        }
        return schedule
    }

    /**
     * Estimates total duration in milliseconds for preview UI before starting.
     */
    fun estimateDurationMs(text: String, config: SmartPasteConfig): Long {
        if (text.isEmpty() || config.effectiveProfile == SmartPasteProfile.INSTANT) return 0L
        val clusters = GraphemeSegmenter.segment(text)
        return computeDelaySchedule(clusters, config).sum()
    }
}
