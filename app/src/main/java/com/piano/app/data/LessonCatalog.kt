package com.piano.app.data

object LessonCatalog {

    private const val C3 = 48
    private const val D3 = 50
    private const val E3 = 52
    private const val F3 = 53
    private const val G3 = 55
    private const val A3 = 57
    private const val B3 = 59

    private const val C4 = 60
    private const val D4 = 62
    private const val E4 = 64
    private const val F4 = 65
    private const val G4 = 67
    private const val A4 = 69
    private const val B4 = 71
    private const val C5 = 72
    private const val D5 = 74

    private fun melody(
        items: List<Triple<Int, Float, Int>>,
        hand: Hand = Hand.RIGHT
    ): List<LessonNote> {
        var beat = 0f
        return items.mapIndexed { idx, (midi, dur, finger) ->
            val note = LessonNote(
                id = idx,
                midi = midi,
                startBeat = beat,
                durationBeats = dur,
                hand = hand,
                finger = finger
            )
            beat += dur
            note
        }
    }

    val modules: List<LessonModule> = listOf(
        LessonModule(
            id = "mod_basics",
            number = 1,
            title = "Primeiros Passos",
            description = "Conheça o Dó central, a posição da mão direita e sua primeira música.",
            lessons = listOf(
                Lesson(
                    id = "middle_c_intro",
                    moduleId = "mod_basics",
                    order = 1,
                    title = "Descobrindo o Dó Central",
                    subtitle = "Dó, Ré e Mi com a mão direita",
                    tip = "Posicione o polegar (1) no Dó central (C4), logo à esquerda das duas teclas pretas.",
                    bpm = 68,
                    clef = Clef.TREBLE,
                    difficultyLabel = "Iniciante",
                    notes = melody(
                        listOf(
                            Triple(C4, 1f, 1), Triple(C4, 1f, 1), Triple(D4, 1f, 2), Triple(D4, 1f, 2),
                            Triple(E4, 1f, 3), Triple(E4, 1f, 3), Triple(D4, 2f, 2),
                            Triple(C4, 1f, 1), Triple(D4, 1f, 2), Triple(E4, 1f, 3), Triple(C4, 1f, 1)
                        )
                    )
                ),
                Lesson(
                    id = "five_finger_c",
                    moduleId = "mod_basics",
                    order = 2,
                    title = "Cinco Dedos em Dó",
                    subtitle = "Subida e descida de Dó a Sol",
                    tip = "Mantenha os dedos levemente curvados — um dedo para cada tecla branca de Dó a Sol.",
                    bpm = 76,
                    clef = Clef.TREBLE,
                    difficultyLabel = "Iniciante",
                    notes = melody(
                        listOf(
                            Triple(C4, 1f, 1), Triple(D4, 1f, 2), Triple(E4, 1f, 3), Triple(F4, 1f, 4),
                            Triple(G4, 2f, 5), Triple(F4, 1f, 4), Triple(E4, 1f, 3),
                            Triple(D4, 1f, 2), Triple(C4, 2f, 1),
                            Triple(C4, 1f, 1), Triple(E4, 1f, 3), Triple(G4, 1f, 5), Triple(E4, 1f, 3),
                            Triple(C4, 2f, 1)
                        )
                    )
                ),
                Lesson(
                    id = "twinkle_star",
                    moduleId = "mod_basics",
                    order = 3,
                    title = "Brilha, Brilha Estrelinha",
                    subtitle = "Sua primeira melodia completa",
                    tip = "Quando pular de Sol (G4) para Lá (A4), use o dedo 5 sem tensionar o punho.",
                    bpm = 82,
                    clef = Clef.TREBLE,
                    difficultyLabel = "Fácil",
                    notes = melody(
                        listOf(
                            // Brilha, brilha estrelinha
                            Triple(C4, 1f, 1), Triple(C4, 1f, 1), Triple(G4, 1f, 4), Triple(G4, 1f, 4),
                            Triple(A4, 1f, 5), Triple(A4, 1f, 5), Triple(G4, 2f, 4),
                            // Quero ver você brilhar
                            Triple(F4, 1f, 3), Triple(F4, 1f, 3), Triple(E4, 1f, 2), Triple(E4, 1f, 2),
                            Triple(D4, 1f, 1), Triple(D4, 1f, 1), Triple(C4, 2f, 1),
                            // Lá no alto eu vou te achar
                            Triple(G4, 1f, 4), Triple(G4, 1f, 4), Triple(F4, 1f, 3), Triple(F4, 1f, 3),
                            Triple(E4, 1f, 2), Triple(E4, 1f, 2), Triple(D4, 2f, 1),
                            // Como um diamante a cintilar
                            Triple(C4, 1f, 1), Triple(C4, 1f, 1), Triple(G4, 1f, 4), Triple(G4, 1f, 4),
                            Triple(A4, 1f, 5), Triple(A4, 1f, 5), Triple(G4, 2f, 4),
                            Triple(F4, 1f, 3), Triple(F4, 1f, 3), Triple(E4, 1f, 2), Triple(E4, 1f, 2),
                            Triple(D4, 1f, 1), Triple(D4, 1f, 1), Triple(C4, 2f, 1)
                        )
                    )
                )
            )
        ),
        LessonModule(
            id = "mod_classics",
            number = 2,
            title = "Melodias Clássicas",
            description = "Toque temas famosos em domínio público e desenvolva fluência e ritmo.",
            lessons = listOf(
                Lesson(
                    id = "ode_to_joy_rh",
                    moduleId = "mod_classics",
                    order = 1,
                    title = "Ode à Alegria",
                    subtitle = "Ludwig van Beethoven • Mão direita",
                    tip = "Esta versão inteira usa apenas a posição fixa de 5 dedos (Dó a Sol).",
                    bpm = 96,
                    clef = Clef.TREBLE,
                    difficultyLabel = "Fácil",
                    notes = melody(
                        listOf(
                            Triple(E4, 1f, 3), Triple(E4, 1f, 3), Triple(F4, 1f, 4), Triple(G4, 1f, 5),
                            Triple(G4, 1f, 5), Triple(F4, 1f, 4), Triple(E4, 1f, 3), Triple(D4, 1f, 2),
                            Triple(C4, 1f, 1), Triple(C4, 1f, 1), Triple(D4, 1f, 2), Triple(E4, 1f, 3),
                            Triple(E4, 1.5f, 3), Triple(D4, 0.5f, 2), Triple(D4, 2f, 2),
                            Triple(E4, 1f, 3), Triple(E4, 1f, 3), Triple(F4, 1f, 4), Triple(G4, 1f, 5),
                            Triple(G4, 1f, 5), Triple(F4, 1f, 4), Triple(E4, 1f, 3), Triple(D4, 1f, 2),
                            Triple(C4, 1f, 1), Triple(C4, 1f, 1), Triple(D4, 1f, 2), Triple(E4, 1f, 3),
                            Triple(D4, 1.5f, 2), Triple(C4, 0.5f, 1), Triple(C4, 2f, 1)
                        )
                    )
                ),
                Lesson(
                    id = "frere_jacques",
                    moduleId = "mod_classics",
                    order = 2,
                    title = "Irmão Tiago (Frère Jacques)",
                    subtitle = "Melodia tradicional com colcheias",
                    tip = "Nos compassos rápidos, mantenha o pulso estável contando 1-e-2-e-3-e-4-e.",
                    bpm = 92,
                    clef = Clef.TREBLE,
                    difficultyLabel = "Fácil",
                    notes = melody(
                        listOf(
                            Triple(C4, 1f, 1), Triple(D4, 1f, 2), Triple(E4, 1f, 3), Triple(C4, 1f, 1),
                            Triple(C4, 1f, 1), Triple(D4, 1f, 2), Triple(E4, 1f, 3), Triple(C4, 1f, 1),
                            Triple(E4, 1f, 3), Triple(F4, 1f, 4), Triple(G4, 2f, 5),
                            Triple(E4, 1f, 3), Triple(F4, 1f, 4), Triple(G4, 2f, 5),
                            Triple(G4, 0.5f, 4), Triple(A4, 0.5f, 5), Triple(G4, 0.5f, 4), Triple(F4, 0.5f, 3),
                            Triple(E4, 1f, 2), Triple(C4, 1f, 1),
                            Triple(G4, 0.5f, 4), Triple(A4, 0.5f, 5), Triple(G4, 0.5f, 4), Triple(F4, 0.5f, 3),
                            Triple(E4, 1f, 2), Triple(C4, 1f, 1),
                            Triple(C4, 1f, 2), Triple(G3, 1f, 1), Triple(C4, 2f, 2),
                            Triple(C4, 1f, 2), Triple(G3, 1f, 1), Triple(C4, 2f, 2)
                        )
                    )
                ),
                Lesson(
                    id = "ciranda_cirandinha",
                    moduleId = "mod_classics",
                    order = 3,
                    title = "Ciranda, Cirandinha",
                    subtitle = "Clássico do folclore brasileiro",
                    tip = "Deixe o som bem ligado (legato) entre uma nota e outra.",
                    bpm = 96,
                    beatsPerMeasure = 2,
                    clef = Clef.TREBLE,
                    difficultyLabel = "Intermediário",
                    notes = melody(
                        listOf(
                            Triple(G4, 1f, 3), Triple(G4, 0.5f, 3), Triple(F4, 0.5f, 2),
                            Triple(E4, 1f, 1), Triple(G4, 1f, 3),
                            Triple(C5, 1f, 5), Triple(C5, 0.5f, 5), Triple(B4, 0.5f, 4),
                            Triple(A4, 1f, 3), Triple(G4, 1f, 2),
                            Triple(F4, 0.5f, 2), Triple(E4, 0.5f, 1), Triple(D4, 0.5f, 2), Triple(E4, 0.5f, 3),
                            Triple(F4, 1f, 4), Triple(D4, 1f, 2),
                            Triple(E4, 0.5f, 3), Triple(F4, 0.5f, 4), Triple(G4, 0.5f, 5), Triple(E4, 0.5f, 3),
                            Triple(C4, 2f, 1)
                        )
                    )
                )
            )
        ),
        LessonModule(
            id = "mod_chords",
            number = 3,
            title = "Mão Esquerda e Acordes",
            description = "Leia a clave de Fá e aprenda os acordes usados em milhares de músicas.",
            lessons = listOf(
                Lesson(
                    id = "left_hand_bass",
                    moduleId = "mod_chords",
                    order = 1,
                    title = "Baixos na Clave de Fá",
                    subtitle = "Mão esquerda de Dó3 a Sol3",
                    tip = "Na mão esquerda, o dedo mindinho (5) fica no Dó3 e o polegar (1) no Sol3.",
                    bpm = 74,
                    clef = Clef.BASS,
                    difficultyLabel = "Iniciante",
                    notes = melody(
                        listOf(
                            Triple(C3, 1f, 5), Triple(D3, 1f, 4), Triple(E3, 1f, 3), Triple(F3, 1f, 2),
                            Triple(G3, 2f, 1), Triple(F3, 1f, 2), Triple(E3, 1f, 3),
                            Triple(D3, 1f, 4), Triple(C3, 2f, 5),
                            Triple(C3, 1f, 5), Triple(E3, 1f, 3), Triple(G3, 1f, 1), Triple(C3, 2f, 5)
                        ),
                        hand = Hand.LEFT
                    )
                ),
                Lesson(
                    id = "c_major_chord",
                    moduleId = "mod_chords",
                    order = 2,
                    title = "Acorde de Dó Maior (C)",
                    subtitle = "Tríade C • E • G ao mesmo tempo",
                    tip = "Use os dedos 1, 3 e 5 juntos! No microfone, você pode tocar as notas uma por uma.",
                    bpm = 70,
                    clef = Clef.TREBLE,
                    difficultyLabel = "Intermediário",
                    notes = listOf(
                        // Warm-up arpeggio
                        LessonNote(0, C4, 0f, 1f, Hand.RIGHT, 1),
                        LessonNote(1, E4, 1f, 1f, Hand.RIGHT, 3),
                        LessonNote(2, G4, 2f, 1f, Hand.RIGHT, 5),
                        // First block chord
                        LessonNote(3, C4, 4f, 2f, Hand.RIGHT, 1, "C"),
                        LessonNote(4, E4, 4f, 2f, Hand.RIGHT, 3, "C"),
                        LessonNote(5, G4, 4f, 2f, Hand.RIGHT, 5, "C"),
                        // Second block chord
                        LessonNote(6, C4, 6f, 2f, Hand.RIGHT, 1, "C"),
                        LessonNote(7, E4, 6f, 2f, Hand.RIGHT, 3, "C"),
                        LessonNote(8, G4, 6f, 2f, Hand.RIGHT, 5, "C"),
                        // Third block chord
                        LessonNote(9, C4, 8f, 2f, Hand.RIGHT, 1, "C"),
                        LessonNote(10, E4, 8f, 2f, Hand.RIGHT, 3, "C"),
                        LessonNote(11, G4, 8f, 2f, Hand.RIGHT, 5, "C"),
                        // Final sustained chord
                        LessonNote(12, C4, 10f, 4f, Hand.RIGHT, 1, "C"),
                        LessonNote(13, E4, 10f, 4f, Hand.RIGHT, 3, "C"),
                        LessonNote(14, G4, 10f, 4f, Hand.RIGHT, 5, "C")
                    )
                ),
                Lesson(
                    id = "pop_progression",
                    moduleId = "mod_chords",
                    order = 3,
                    title = "Progressão Pop (C - G - Am - F)",
                    subtitle = "A sequência de acordes mais famosa",
                    tip = "Observe como a forma da mão 1-3-5 se repete enquanto você desliza entre os acordes.",
                    bpm = 68,
                    clef = Clef.TREBLE,
                    difficultyLabel = "Intermediário",
                    notes = buildChordProgression(
                        listOf(
                            ChordDef(listOf(C4, E4, G4), "C"),
                            ChordDef(listOf(G3, B3, D4), "G"),
                            ChordDef(listOf(A3, C4, E4), "Am"),
                            ChordDef(listOf(F3, A3, C4), "F"),
                            ChordDef(listOf(C4, E4, G4), "C"),
                            ChordDef(listOf(G3, B3, D4), "G"),
                            ChordDef(listOf(C4, E4, G4), "C")
                        )
                    )
                )
            )
        ),
        LessonModule(
            id = "mod_two_hands",
            number = 4,
            title = "Desafio das Duas Mãos",
            description = "Combine melodia e acompanhamento ao mesmo tempo como um pianista.",
            lessons = listOf(
                Lesson(
                    id = "ode_to_joy_two_hands",
                    moduleId = "mod_two_hands",
                    order = 1,
                    title = "Ode à Alegria (2 Mãos)",
                    subtitle = "Beethoven • Melodia + baixo",
                    tip = "Mão direita em azul (melodia) e mão esquerda em lilás (baixo). Comece no modo Esperar!",
                    bpm = 76,
                    clef = Clef.GRAND,
                    difficultyLabel = "Avançado",
                    notes = buildOdeToJoyTwoHands()
                )
            )
        )
    )

    val allLessons: List<Lesson> = modules.flatMap { it.lessons }

    fun findLesson(id: String): Lesson? = allLessons.find { it.id == id }

    fun nextLessonAfter(id: String): Lesson? {
        val index = allLessons.indexOfFirst { it.id == id }
        return if (index in 0 until allLessons.lastIndex) allLessons[index + 1] else null
    }

    private data class ChordDef(val midis: List<Int>, val label: String)

    private fun buildChordProgression(chords: List<ChordDef>): List<LessonNote> {
        val result = mutableListOf<LessonNote>()
        var id = 0
        var beat = 0f
        chords.forEach { chord ->
            val fingers = listOf(1, 3, 5)
            chord.midis.forEachIndexed { idx, midi ->
                result.add(
                    LessonNote(
                        id = id++,
                        midi = midi,
                        startBeat = beat,
                        durationBeats = 2f,
                        hand = Hand.RIGHT,
                        finger = fingers.getOrElse(idx) { 1 },
                        label = chord.label
                    )
                )
            }
            beat += 2f
        }
        return result
    }

    private fun buildOdeToJoyTwoHands(): List<LessonNote> {
        val rh = melody(
            listOf(
                Triple(E4, 1f, 3), Triple(E4, 1f, 3), Triple(F4, 1f, 4), Triple(G4, 1f, 5),
                Triple(G4, 1f, 5), Triple(F4, 1f, 4), Triple(E4, 1f, 3), Triple(D4, 1f, 2),
                Triple(C4, 1f, 1), Triple(C4, 1f, 1), Triple(D4, 1f, 2), Triple(E4, 1f, 3),
                Triple(E4, 1.5f, 3), Triple(D4, 0.5f, 2), Triple(D4, 2f, 2),
                Triple(E4, 1f, 3), Triple(E4, 1f, 3), Triple(F4, 1f, 4), Triple(G4, 1f, 5),
                Triple(G4, 1f, 5), Triple(F4, 1f, 4), Triple(E4, 1f, 3), Triple(D4, 1f, 2),
                Triple(C4, 1f, 1), Triple(C4, 1f, 1), Triple(D4, 1f, 2), Triple(E4, 1f, 3),
                Triple(D4, 1.5f, 2), Triple(C4, 0.5f, 1), Triple(C4, 2f, 1)
            ),
            hand = Hand.RIGHT
        )

        val lh = listOf(
            LessonNote(100, C3, 0f, 4f, Hand.LEFT, 5, "C"),
            LessonNote(101, G3, 4f, 4f, Hand.LEFT, 1, "G"),
            LessonNote(102, C3, 8f, 4f, Hand.LEFT, 5, "C"),
            LessonNote(103, G3, 12f, 4f, Hand.LEFT, 1, "G"),
            LessonNote(104, C3, 16f, 4f, Hand.LEFT, 5, "C"),
            LessonNote(105, G3, 20f, 4f, Hand.LEFT, 1, "G"),
            LessonNote(106, C3, 24f, 2f, Hand.LEFT, 5, "C"),
            LessonNote(107, G3, 26f, 2f, Hand.LEFT, 1, "G"),
            LessonNote(108, C3, 28f, 4f, Hand.LEFT, 5, "C")
        )

        return (rh + lh).sortedWith(compareBy({ it.startBeat }, { it.midi }))
    }
}
