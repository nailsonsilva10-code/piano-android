package com.piano.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProgressRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("piano_progress_prefs", Context.MODE_PRIVATE)

    private val _progressMap = MutableStateFlow(loadAllProgress())
    val progressMap: StateFlow<Map<String, LessonProgress>> = _progressMap.asStateFlow()

    private val _visualMode = MutableStateFlow(loadVisualMode())
    val visualMode: StateFlow<VisualMode> = _visualMode.asStateFlow()

    private val _notationStyle = MutableStateFlow(loadNotationStyle())
    val notationStyle: StateFlow<NotationStyle> = _notationStyle.asStateFlow()

    private val _practiceMode = MutableStateFlow(loadPracticeMode())
    val practiceMode: StateFlow<PracticeMode> = _practiceMode.asStateFlow()

    private val _inputMode = MutableStateFlow(loadInputMode())
    val inputMode: StateFlow<InputMode> = _inputMode.asStateFlow()

    private val _voice = MutableStateFlow(loadVoice())
    val voice: StateFlow<InstrumentVoice> = _voice.asStateFlow()

    private val _streakDays = MutableStateFlow(prefs.getInt(KEY_STREAK_DAYS, 0))
    val streakDays: StateFlow<Int> = _streakDays.asStateFlow()

    private val _metronomeEnabled = MutableStateFlow(prefs.getBoolean(KEY_METRONOME, false))
    val metronomeEnabled: StateFlow<Boolean> = _metronomeEnabled.asStateFlow()

    fun saveLessonSummary(summary: LessonSummary) {
        val current = _progressMap.value[summary.lessonId] ?: LessonProgress(summary.lessonId)
        val updated = current.copy(
            bestStars = maxOf(current.bestStars, summary.stars),
            bestAccuracy = maxOf(current.bestAccuracy, summary.accuracy),
            bestScore = maxOf(current.bestScore, summary.score),
            completedCount = current.completedCount + 1
        )

        prefs.edit()
            .putInt("lesson_${summary.lessonId}_stars", updated.bestStars)
            .putInt("lesson_${summary.lessonId}_accuracy", updated.bestAccuracy)
            .putInt("lesson_${summary.lessonId}_score", updated.bestScore)
            .putInt("lesson_${summary.lessonId}_count", updated.completedCount)
            .apply()

        updateStreak()

        _progressMap.value = _progressMap.value.toMutableMap().apply {
            put(summary.lessonId, updated)
        }
    }

    fun setVisualMode(mode: VisualMode) {
        _visualMode.value = mode
        prefs.edit().putString(KEY_VISUAL_MODE, mode.name).apply()
    }

    fun setNotationStyle(style: NotationStyle) {
        _notationStyle.value = style
        prefs.edit().putString(KEY_NOTATION_STYLE, style.name).apply()
    }

    fun setPracticeMode(mode: PracticeMode) {
        _practiceMode.value = mode
        prefs.edit().putString(KEY_PRACTICE_MODE, mode.name).apply()
    }

    fun setInputMode(mode: InputMode) {
        _inputMode.value = mode
        prefs.edit().putString(KEY_INPUT_MODE, mode.name).apply()
    }

    fun setVoice(voice: InstrumentVoice) {
        _voice.value = voice
        prefs.edit().putString(KEY_VOICE, voice.name).apply()
    }

    fun setMetronomeEnabled(enabled: Boolean) {
        _metronomeEnabled.value = enabled
        prefs.edit().putBoolean(KEY_METRONOME, enabled).apply()
    }

    private fun updateStreak() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val lastDay = prefs.getString(KEY_LAST_PRACTICE_DATE, null)
        if (lastDay == today) return

        val yesterdayCal = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(yesterdayCal.time)
        val newStreak = if (lastDay == yesterday) _streakDays.value + 1 else 1

        _streakDays.value = newStreak
        prefs.edit()
            .putString(KEY_LAST_PRACTICE_DATE, today)
            .putInt(KEY_STREAK_DAYS, newStreak)
            .apply()
    }

    private fun loadAllProgress(): Map<String, LessonProgress> {
        return LessonCatalog.allLessons.associate { lesson ->
            val stars = prefs.getInt("lesson_${lesson.id}_stars", 0)
            val accuracy = prefs.getInt("lesson_${lesson.id}_accuracy", 0)
            val score = prefs.getInt("lesson_${lesson.id}_score", 0)
            val count = prefs.getInt("lesson_${lesson.id}_count", 0)
            lesson.id to LessonProgress(lesson.id, stars, accuracy, score, count)
        }
    }

    private fun loadVisualMode(): VisualMode =
        prefs.getString(KEY_VISUAL_MODE, VisualMode.SHEET_MUSIC.name)
            ?.let { runCatching { VisualMode.valueOf(it) }.getOrNull() }
            ?: VisualMode.SHEET_MUSIC

    private fun loadNotationStyle(): NotationStyle =
        prefs.getString(KEY_NOTATION_STYLE, NotationStyle.SOLFEGE.name)
            ?.let { runCatching { NotationStyle.valueOf(it) }.getOrNull() }
            ?: NotationStyle.SOLFEGE

    private fun loadPracticeMode(): PracticeMode =
        prefs.getString(KEY_PRACTICE_MODE, PracticeMode.WAIT_FOR_NOTE.name)
            ?.let { runCatching { PracticeMode.valueOf(it) }.getOrNull() }
            ?: PracticeMode.WAIT_FOR_NOTE

    private fun loadInputMode(): InputMode =
        prefs.getString(KEY_INPUT_MODE, InputMode.TOUCH.name)
            ?.let { runCatching { InputMode.valueOf(it) }.getOrNull() }
            ?: InputMode.TOUCH

    private fun loadVoice(): InstrumentVoice =
        prefs.getString(KEY_VOICE, InstrumentVoice.ACOUSTIC_PIANO.name)
            ?.let { runCatching { InstrumentVoice.valueOf(it) }.getOrNull() }
            ?: InstrumentVoice.ACOUSTIC_PIANO

    companion object {
        private const val KEY_VISUAL_MODE = "visual_mode"
        private const val KEY_NOTATION_STYLE = "notation_style"
        private const val KEY_PRACTICE_MODE = "practice_mode"
        private const val KEY_INPUT_MODE = "input_mode"
        private const val KEY_VOICE = "voice"
        private const val KEY_STREAK_DAYS = "streak_days"
        private const val KEY_LAST_PRACTICE_DATE = "last_practice_date"
        private const val KEY_METRONOME = "metronome"
    }
}
