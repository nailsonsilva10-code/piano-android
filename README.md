# Piano

Aplicativo Android nativo (**Kotlin + Jetpack Compose**) para aprender a tocar piano e teclado, inspirado no **Simply Piano**.

## Principais Recursos

- **Dois modos de visualização intercambiáveis em tempo real**:
  - **Partitura tradicional** (clave de Sol, clave de Fá e pauta dupla para duas mãos, linhas suplementares, hastes, colcheias, sustenidos e barra de leitura animada).
  - **Notas caindo** (estilo jogo / *Synthesia*, alinhadas com precisão sobre cada tecla branca e preta do piano abaixo).
- **Três formas de tocar**:
  - **Teclado virtual multitoque na tela** (permite tocar acordes com vários dedos).
  - **Microfone** (detecção de afinação em tempo real via algoritmo **YIN** para piano acústico ou teclado).
  - **Teclado MIDI** (suporte nativo a USB e Bluetooth MIDI via `android.media.midi`).
- **Modos de prática**:
  - **Esperar**: pausa na nota/acorde até você acertar (ideal para iniciantes).
  - **Ritmo**: acompanha o andamento real com janela de tolerância e metrônomo opcional.
  - Controle de velocidade (`50%`, `75%`, `100%`, `125%`) e botão **Ouvir exemplo**.
- **Trilha progressiva de aulas** (4 módulos, 10 lições com estrelas e ofensiva salvas localmente):
  1. *Primeiros Passos*: Descobrindo o Dó Central, Cinco Dedos em Dó, Brilha Brilha Estrelinha.
  2. *Melodias Clássicas*: Ode à Alegria (Beethoven), Irmão Tiago (Frère Jacques), Ciranda Cirandinha.
  3. *Mão Esquerda e Acordes*: Baixos na Clave de Fá, Acorde de Dó Maior (C), Progressão Pop (C - G - Am - F).
  4. *Desafio das Duas Mãos*: Ode à Alegria (2 Mãos).
- **Piano Livre**:
  - Sintetizador polifônico próprio em tempo real (`AudioTrack`) com 3 timbres: **Piano Clássico**, **Piano Elétrico** e **Órgão Suave**.
  - Detector de acordes e afinador via microfone ao vivo.
  - Troca de notação (`Dó Ré Mi`, `C D E` ou oculto) e seletor de oitava.

## Como abrir e compilar

### No Android Studio
1. Clone este repositório.
2. Abra a pasta `Piano` no **Android Studio** (Ladybug ou superior recomendado).
3. Aguarde a sincronização do Gradle (SDK 35, Java 17).
4. Execute no emulador ou em um dispositivo Android físico (`minSdk 24`).

### Pelo terminal
```bash
./gradlew testDebugUnitTest assembleDebug
```
O APK de depuração será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

### Build automático no GitHub Actions
Este repositório inclui o workflow [android-build.yml](.github/workflows/android-build.yml), que roda os testes unitários e disponibiliza o `app-debug.apk` como artefato na aba **Actions** a cada push na branch `main`.

## Estrutura do Projeto

```text
app/src/main/java/com/piano/app/
├── MainActivity.kt              # Navegação, permissões e ciclo de vida
├── audio/
│   ├── PianoSynthesizer.kt      # Sintetizador polifônico AudioTrack (3 timbres + metrônomo)
│   ├── MicPitchDetector.kt      # Detecção de afinação monofônica via algoritmo YIN
│   └── MidiInputManager.kt      # Entrada USB/Bluetooth MIDI nativa
├── data/
│   ├── MusicModels.kt           # Modelos de notas, lições, progresso e estado
│   ├── NoteUtils.kt             # Cálculos musicais, acordes e geometria do teclado
│   ├── LessonCatalog.kt         # 10 lições progressivas em domínio público
│   └── ProgressRepository.kt    # Persistência local (estrelas, ofensiva e preferências)
├── engine/
│   └── PracticeEngine.kt        # Avaliação dos modos Esperar/Ritmo, combo e pontuação
└── ui/
    ├── theme/Theme.kt           # Tema escuro de estúdio (Material 3)
    ├── components/
    │   ├── PianoKeyboard.kt     # Teclado multitoque em Canvas
    │   ├── SheetMusicView.kt    # Partitura rolante em Canvas
    │   ├── FallingNotesView.kt  # Notas caindo estilo Synthesia em Canvas
    │   └── InputStatusBar.kt    # Feedback ao vivo, mic/MIDI status
    └── screens/
        ├── HomeScreen.kt        # Trilha de aulas e configurações rápidas
        ├── PracticeScreen.kt    # Tela de prática com alternância Partitura / Notas Caindo
        ├── FreePlayScreen.kt    # Piano livre com timbres, acordes e afinador
        └── LessonSummaryDialog.kt
```
