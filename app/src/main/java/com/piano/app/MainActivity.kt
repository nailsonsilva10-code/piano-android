package com.piano.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.piano.app.audio.MicPitchDetector
import com.piano.app.audio.MidiInputManager
import com.piano.app.audio.PianoSynthesizer
import com.piano.app.data.InputMode
import com.piano.app.data.Lesson
import com.piano.app.data.ProgressRepository
import com.piano.app.ui.screens.FreePlayScreen
import com.piano.app.ui.screens.HomeScreen
import com.piano.app.ui.screens.PracticeScreen
import com.piano.app.ui.theme.PianoColors
import com.piano.app.ui.theme.PianoTheme

private sealed interface PianoRoute {
    data object Home : PianoRoute
    data object FreePlay : PianoRoute
    data class Practice(val lesson: Lesson) : PianoRoute
}

class MainActivity : ComponentActivity() {

    private lateinit var synthesizer: PianoSynthesizer
    private lateinit var micDetector: MicPitchDetector
    private lateinit var midiManager: MidiInputManager
    private lateinit var repository: ProgressRepository

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            repository.setInputMode(InputMode.MICROPHONE)
            micDetector.start()
        } else {
            repository.setInputMode(InputMode.TOUCH)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        synthesizer = PianoSynthesizer()
        micDetector = MicPitchDetector()
        midiManager = MidiInputManager(this)
        repository = ProgressRepository(this)

        synthesizer.start()
        midiManager.start()

        setContent {
            PianoTheme {
                val progressMap by repository.progressMap.collectAsState()
                val visualMode by repository.visualMode.collectAsState()
                val practiceMode by repository.practiceMode.collectAsState()
                val inputMode by repository.inputMode.collectAsState()
                val notationStyle by repository.notationStyle.collectAsState()
                val voice by repository.voice.collectAsState()
                val streakDays by repository.streakDays.collectAsState()
                val metronomeEnabled by repository.metronomeEnabled.collectAsState()
                val midiDeviceName by midiManager.connectedDeviceName.collectAsState()
                val micError by micDetector.errorMessage.collectAsState()

                var route by remember { mutableStateOf<PianoRoute>(PianoRoute.Home) }

                LaunchedEffect(voice) {
                    synthesizer.currentVoice = voice
                }

                LaunchedEffect(inputMode) {
                    if (inputMode == InputMode.MICROPHONE) {
                        ensureMicStarted()
                    } else {
                        micDetector.stop()
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    color = PianoColors.Background
                ) {
                    when (val currentRoute = route) {
                        PianoRoute.Home -> HomeScreen(
                            progressMap = progressMap,
                            streakDays = streakDays,
                            inputMode = inputMode,
                            visualMode = visualMode,
                            midiDeviceName = midiDeviceName,
                            micError = micError,
                            onSelectInputMode = { mode ->
                                if (mode == InputMode.MICROPHONE) {
                                    ensureMicStarted()
                                } else {
                                    repository.setInputMode(mode)
                                }
                            },
                            onSelectVisualMode = { repository.setVisualMode(it) },
                            onOpenLesson = { lesson -> route = PianoRoute.Practice(lesson) },
                            onOpenFreePlay = { route = PianoRoute.FreePlay }
                        )

                        PianoRoute.FreePlay -> FreePlayScreen(
                            voice = voice,
                            notationStyle = notationStyle,
                            inputMode = inputMode,
                            synthesizer = synthesizer,
                            micDetector = micDetector,
                            midiManager = midiManager,
                            onVoiceChange = { repository.setVoice(it) },
                            onNotationStyleChange = { repository.setNotationStyle(it) },
                            onInputModeChange = { mode ->
                                if (mode == InputMode.MICROPHONE) {
                                    ensureMicStarted()
                                } else {
                                    repository.setInputMode(mode)
                                }
                            },
                            onBack = { route = PianoRoute.Home }
                        )

                        is PianoRoute.Practice -> PracticeScreen(
                            lesson = currentRoute.lesson,
                            visualMode = visualMode,
                            practiceMode = practiceMode,
                            inputMode = inputMode,
                            notationStyle = notationStyle,
                            metronomeEnabled = metronomeEnabled,
                            synthesizer = synthesizer,
                            micDetector = micDetector,
                            midiManager = midiManager,
                            onVisualModeChange = { repository.setVisualMode(it) },
                            onPracticeModeChange = { repository.setPracticeMode(it) },
                            onInputModeChange = { mode ->
                                if (mode == InputMode.MICROPHONE) {
                                    ensureMicStarted()
                                } else {
                                    repository.setInputMode(mode)
                                }
                            },
                            onNotationStyleChange = { repository.setNotationStyle(it) },
                            onMetronomeToggle = { repository.setMetronomeEnabled(it) },
                            onLessonFinished = { summary -> repository.saveLessonSummary(summary) },
                            onOpenLesson = { next -> route = PianoRoute.Practice(next) },
                            onBack = { route = PianoRoute.Home }
                        )
                    }
                }
            }
        }
    }

    private fun ensureMicStarted() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            repository.setInputMode(InputMode.MICROPHONE)
            micDetector.start()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    override fun onPause() {
        super.onPause()
        micDetector.stop()
        synthesizer.releaseAll()
    }

    override fun onResume() {
        super.onResume()
        if (repository.inputMode.value == InputMode.MICROPHONE) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) micDetector.start()
        }
    }

    override fun onDestroy() {
        micDetector.stop()
        midiManager.stop()
        synthesizer.stop()
        super.onDestroy()
    }
}
