package com.piano.app

import com.piano.app.data.Hand
import com.piano.app.data.InputMode
import com.piano.app.data.Lesson
import com.piano.app.data.LessonNote
import com.piano.app.data.LessonSummary
import com.piano.app.data.NoteStatus
import com.piano.app.data.PracticeMode
import com.piano.app.engine.PracticeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeEngineTest {

    private fun simpleLesson() = Lesson(
        id = "test_lesson",
        moduleId = "test",
        order = 1,
        title = "Teste",
        subtitle = "Dó e Ré",
        tip = "",
        bpm = 60,
        difficultyLabel = "Iniciante",
        notes = listOf(
            LessonNote(0, 60, 0f, 1f, Hand.RIGHT, 1),
            LessonNote(1, 62, 1f, 1f, Hand.RIGHT, 2)
        )
    )

    @Test
    fun `wait mode advances on correct notes and produces 3-star summary`() {
        var receivedSummary: LessonSummary? = null
        val engine = PracticeEngine(simpleLesson()) { receivedSummary = it }

        assertEquals(setOf(60), engine.state.value.targetMidis)
        assertFalse(engine.onNotePlayed(65, InputMode.TOUCH, PracticeMode.WAIT_FOR_NOTE))
        assertEquals(1, engine.state.value.wrongCount)

        assertTrue(engine.onNotePlayed(60, InputMode.TOUCH, PracticeMode.WAIT_FOR_NOTE))
        assertEquals(NoteStatus.HIT, engine.state.value.noteStatuses[0])
        assertEquals(setOf(62), engine.state.value.targetMidis)

        assertTrue(engine.onNotePlayed(62, InputMode.TOUCH, PracticeMode.WAIT_FOR_NOTE))
        assertTrue(engine.state.value.isFinished)
        assertNotNull(receivedSummary)
        assertEquals(2, receivedSummary?.correctCount)
        assertEquals(1, receivedSummary?.wrongCount)
    }

    @Test
    fun `chord step requires all notes before advancing`() {
        val chordLesson = Lesson(
            id = "chord_test",
            moduleId = "test",
            order = 1,
            title = "Acorde C",
            subtitle = "C-E-G",
            tip = "",
            bpm = 60,
            difficultyLabel = "Intermediário",
            notes = listOf(
                LessonNote(0, 60, 0f, 2f, Hand.RIGHT, 1, "C"),
                LessonNote(1, 64, 0f, 2f, Hand.RIGHT, 3, "C"),
                LessonNote(2, 67, 0f, 2f, Hand.RIGHT, 5, "C")
            )
        )
        val engine = PracticeEngine(chordLesson)

        assertTrue(engine.onNotePlayed(60))
        assertFalse(engine.state.value.isFinished)
        assertTrue(engine.onNotePlayed(64))
        assertFalse(engine.state.value.isFinished)
        assertTrue(engine.onNotePlayed(67))
        assertTrue(engine.state.value.isFinished)
        assertEquals(3, engine.state.value.summary?.stars)
    }

    @Test
    fun `microphone input accepts octave-equivalent harmonic detection`() {
        val engine = PracticeEngine(simpleLesson())
        assertTrue(engine.onNotePlayed(72, InputMode.MICROPHONE, PracticeMode.WAIT_FOR_NOTE))
        assertEquals(setOf(62), engine.state.value.targetMidis)
    }
}
