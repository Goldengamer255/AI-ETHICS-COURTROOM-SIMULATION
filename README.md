# TrialAI — AI Ethics Courtroom Simulation 🏛️

An AI-powered interactive courtroom simulation game built in Java and JavaFX, where players interrogate three AI characters to determine whether an AI Art System is ethically guilty of replacing Michelangelo's sketches with modern artwork. Featuring 3 playable mini-games, 10+ scenes, persistent conversation history, and a live verdict system evaluated by an AI Judge.

---

## 🚀 Features

- **3 AI characters** powered by OpenAI GPT-4 with role-specific system prompts and persistent conversation memory
- **10+ JavaFX scenes** with seamless state synchronization across investigation, verdict, and game-over phases
- **Singleton, State Pattern, and MVC architecture** for clean separation of concerns
- **3 playable mini-games** — Snake, Memory Sequence, and Bug Decoder — each unlocking story-critical evidence
- **Live verdict system** evaluated by an AI Judge that assesses logical reasoning
- **60% faster scene switching** via background thread FXML preloading
- **Text-to-speech** integration via Google and OpenAI TTS APIs

---

## 🛠️ Tech Stack

- Java, JavaFX, Scene Builder
- OpenAI GPT-4 API (Chat Completions)
- Google Text-to-Speech API
- Maven
- Design Patterns: Singleton, State, MVC

---

## 📂 Project Structure

```
├── src/
│   ├── main/java/nz/ac/auckland/se206/
│   │   ├── App.java                          # Entry point, scene management
│   │   ├── GameStateContext.java             # Singleton game state manager
│   │   ├── GameTimer.java                    # Countdown timer logic
│   │   ├── controllers/
│   │   │   ├── RoomController.java           # Main courtroom controller
│   │   │   ├── AiArtSystemController.java    # AI Defendant chat
│   │   │   ├── MuseumCuratorController.java  # Human Witness chat
│   │   │   ├── AiArtExpertController.java    # AI Expert Witness chat
│   │   │   ├── VerdictController.java        # Judge verdict handler
│   │   │   ├── SnakeController.java          # Snake mini-game
│   │   │   ├── MemoryGameController.java     # Memory sequence mini-game
│   │   │   ├── RoomFirstController.java      # Flashback first room
│   │   │   └── RoomSecondController.java     # Flashback second room
│   │   ├── states/
│   │   │   ├── GameState.java                # State interface
│   │   │   ├── GameStarted.java              # Investigation phase
│   │   │   ├── Guessing.java                 # Verdict phase
│   │   │   └── GameOver.java                 # Game over phase
│   │   └── speech/
│   │       └── TextToSpeech.java             # TTS integration
│   └── main/resources/fxml/                  # All FXML scene files
├── apiproxy.config                           # API credentials (not committed)
├── codestyle.config                          # Codestyle credentials (not committed)
├── pom.xml
└── README.md
```

---

## ⚙️ Setup

### 1. API Proxy Configuration

Add a file named `apiproxy.config` in the **root of the project** (same level as `pom.xml`):

```
email: "tpan459@aucklanduni.ac.nz"
apiKey: "YOUR_KEY"
```

### 2. Codestyle Configuration (Optional)

Add a file named `codestyle.config` in the **root of the project**:

```
email: "tpan459@aucklanduni.ac.nz"
accessToken: "YOUR_KEY"
```

> Credentials are provided by **gradestyle@digitaledu.ac.nz**

### 3. Token Credit Costs

| API | Cost |
|---|---|
| Google TTS (Standard) | 1 credit per character |
| Google TTS (WaveNet / Neural2) | 4 credits per character |
| OpenAI Text-to-Text | 1 credit per character |
| OpenAI Chat Completions | 1 credit per token (input + output) |

---

## 🏃 How to Run

**Run the game:**
```bash
./mvnw clean javafx:run
```

**Debug the game:**
```bash
./mvnw clean javafx:run@debug
```
Then in VS Code go to **Run & Debug** and select **"Debug JavaFX"**.

**Run codestyle:**
```bash
./mvnw clean compile exec:java@style
```

---

## 🎮 How to Play

1. **Investigate** — Click on each of the 3 trial participants to trigger flashback scenes and unlock chat interactions
2. **Interrogate** — Chat with the AI Defendant, Museum Curator, and AI Art Expert to gather evidence
3. **Play Mini-Games** — Complete Snake, Memory Sequence, or Bug Decoder to uncover hidden system logs
4. **Submit Verdict** — Once all participants have been interviewed, present your verdict and rationale to the Judge
5. **Win Condition** — Correctly identify the AI as guilty with valid logical rationale to win

---

## 🤖 Trial Participants

| Character | Role | Personality |
|---|---|---|
| AI Art System | Defendant | Logical, data-driven, defends engagement metrics |
| Museum Curator | Human Witness | Emotional, protective of cultural heritage |
| AI Art Expert | Expert Witness | Balanced, analytical, bridges tech and humanities |
| Judge | Verdict Evaluator | Authoritative, evaluates rationale for logical consistency |

---

## 🎯 Mini-Games

| Game | Objective | Reward |
|---|---|---|
| Snake | Catch all 3 bugs on the grid | Unlocks AI system bug log |
| Memory Sequence | Repeat the button sequence up to round 5 | Reveals AI malfunction evidence |
| Bug Decoder | Find and decode hidden bugs | Unlocks critical AI reasoning flaw |

---

## 📊 Highlights

| Feature | Detail |
|---|---|
| JavaFX Scenes | 10+ |
| AI Characters | 3 (GPT-4 powered) |
| Mini-Games | 3 |
| Design Patterns | Singleton, State, MVC |
| Scene Transition Improvement | ~60% faster via background preloading |

---

## 🎓 What I Learned

- Integrating OpenAI GPT-4 API with role-specific prompting and persistent conversation history
- Applying Singleton, State, and MVC design patterns in a real JavaFX application
- Building custom JavaFX animation loops with Timeline and AnimationTimer
- Managing complex multi-scene state synchronization across 10+ controllers
- Implementing background thread preloading to optimize UI performance

---

## 📬 Contact

**Tanush Panuganti**
- GitHub: [Goldengamer255](https://github.com/Goldengamer255)
- LinkedIn: [tanush-panuganti](https://linkedin.com/in/tanush-panuganti)
- Email: tanush.panu@gmail.com
