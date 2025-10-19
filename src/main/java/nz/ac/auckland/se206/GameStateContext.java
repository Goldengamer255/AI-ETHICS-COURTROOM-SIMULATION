package nz.ac.auckland.se206;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import nz.ac.auckland.se206.controllers.RoomController;
import nz.ac.auckland.se206.speech.TextToSpeech;
import nz.ac.auckland.se206.states.GameOver;
import nz.ac.auckland.se206.states.GameStarted;
import nz.ac.auckland.se206.states.GameState;
import nz.ac.auckland.se206.states.Guessing;

/**
 * Context class for managing the state of the TrialAI game. Handles transitions between different
 * game states and maintains game data such as the participants and timer.
 */
public class GameStateContext {

  // Static fields first
  private static GameStateContext instance;
  private Stage currentStage;

  // chat history
  private Map<String, List<String>> conversationHistory;

  /** Gets the singleton instance of GameStateContext. */
  public static GameStateContext getInstance() {
    if (instance == null) {
      instance = new GameStateContext();
    }
    return instance;
  }

  @FXML private Pane room;

  // Instance fields after getInstance
  private final Map<String, String> rectanglesToParticipant;
  private final Map<String, Boolean> participantFlashbackShown;
  private final Map<String, Boolean> memoryInteractableUsed;
  private final Map<String, Boolean> participantChatted;
  private final GameStarted gameStartedState;
  private final Guessing guessingState;
  private final GameOver gameOverState;
  private GameTimer timer = null;
  private GameState gameState;
  private boolean gameEnded = false;
  private boolean verdictMade = false; // Flag to prevent duplicate verdict timer messages
  private boolean aiDefendantIsGuilty = true; // Pre-determined for this scenario
  private boolean interactableUsed = false;
  private boolean interactableShown = false; // Flag to track if interactable has been shown once
  private Stage stage;

  /** Constructs a new GameStateContext and initializes the game states and participants. */
  private GameStateContext() {
    gameStartedState = new GameStarted(this);
    guessingState = new Guessing(this);
    gameOverState = new GameOver(this);

    gameState = gameStartedState; // Initial state

    // Shared conversation history for all participants
    conversationHistory = new HashMap<>();
    conversationHistory.put("AI Art System", new ArrayList<>());
    conversationHistory.put("Museum Curator", new ArrayList<>());
    conversationHistory.put("AI Art Expert", new ArrayList<>());

    // Initialize participants for art replacement trial
    rectanglesToParticipant = new HashMap<>();
    rectanglesToParticipant.put("rectAiDefendant", "AI Art System");
    rectanglesToParticipant.put("rectHumanWitness", "Museum Curator");
    rectanglesToParticipant.put("rectAiWitness", "AI Art Expert");
    rectanglesToParticipant.put("rectJudge", "Judge");

    // Track flashback states
    participantFlashbackShown = new HashMap<>();
    participantFlashbackShown.put("rectAiDefendant", false);
    participantFlashbackShown.put("rectHumanWitness", false);
    participantFlashbackShown.put("rectAiWitness", false);

    // Track interactable element usage
    memoryInteractableUsed = new HashMap<>();
    memoryInteractableUsed.put("rectAiDefendant", false);
    memoryInteractableUsed.put("rectHumanWitness", false);
    memoryInteractableUsed.put("rectAiWitness", false);

    // Track chat states
    participantChatted = new HashMap<>();
    participantChatted.put("AI Art System", false);
    participantChatted.put("Museum Curator", false);
    participantChatted.put("AI Art Expert", false);

    // timer stuff
    // timer = GameTimer.getInstance();
  }

  /** Gets the game timer instance. */
  public GameTimer getTimer() {
    if (timer == null) {
      timer = GameTimer.getInstance();
    }
    return timer;
  }

  /** Ends the game when timer runs out. */
  public void endGame() {
    getTimer().startVerdictTimer(60);
    // checks if player has chatted with all participants
    if (participantChatted.get("AI Art System")
        && participantChatted.get("Museum Curator")
        && participantChatted.get("AI Art Expert")) {
      TextToSpeech.speak("You have 60 seconds to make your verdict!");
    } else {
      getTimer().stopTimer();
      TextToSpeech.speak("You have not spoken with all participants. Game over.");
      setState(gameOverState);
    }
  }

  /** Ends the verdict timer when time runs out. */
  public void endVerdict(boolean verdictMade) {
    if (verdictMade) {
      TextToSpeech.speak("The trial has concluded with your verdict.");
    } else {
      TextToSpeech.speak("Time is up! You did not make a verdict in time.");
    }
    getTimer().stopTimer();
  }

  /** Sets the current state of the game. */
  public void setState(GameState state) {
    this.gameState = state;
  }

  /** Gets the initial game started state. */
  public GameState getGameStartedState() {
    return gameStartedState;
  }

  /** Gets the guessing state. */
  public GameState getGuessingState() {
    return guessingState;
  }

  /** Gets the game over state. */
  public GameState getGameOverState() {
    return gameOverState;
  }

  public Map<String, List<String>> getConversationHistory() {
    return conversationHistory;
  }

  /** Gets the flashback states for all participants. */
  public Map<String, Boolean> getFlashbackStates() {
    return participantFlashbackShown;
  }

  public void setStage(Stage stage) {
    this.stage = stage;
  }

  public Stage getStage() {
    return stage;
  }

  /** Gets the remaining time in seconds. */
  public int getTimeRemaining() {
    return getInstance().getTimer().getTimeRemaining();
  }

  /** Checks if the game has ended. */
  public boolean isGameEnded() {
    return gameEnded;
  }

  /** Checks if the game is in game over state. */
  public boolean isGameOver() {
    return gameState == gameOverState;
  }

  /** Gets the participant name associated with a rectangle ID. */
  public String getParticipant(String rectangleId) {
    return rectanglesToParticipant.get(rectangleId);
  }

  /** Checks if a participant's flashback has been shown. */
  public boolean hasFlashbackBeenShown(String rectangleId) {
    return participantFlashbackShown.get(rectangleId);
  }

  /** Marks a participant's flashback as shown. */
  public void markFlashbackShown(String rectangleId) {
    participantFlashbackShown.put(rectangleId, true);
  }

  public boolean isInteractableUsed(String rectangleId) {
    return memoryInteractableUsed.get(rectangleId);
  }

  public void markInteractableUsed(String rectangleId) {
    memoryInteractableUsed.put(rectangleId, true);
  }

  /** Marks a participant as chatted with. */
  public void markParticipantChatted(String rectangleId) {
    participantChatted.put(rectangleId, true);
  }

  /** Checks if all three participants have been chatted with. */
  public boolean hasChattedWithAllParticipants() {
    return (participantChatted.get("AI Art System")
        && participantChatted.get("Museum Curator")
        && participantChatted.get("AI Art Expert"));
  }

  /** Checks if all three participants' interactable has been used. */
  public boolean hasInteractedWithAllParticipants() {
    return (memoryInteractableUsed.get("rectAiDefendant")
        && memoryInteractableUsed.get("rectHumanWitness")
        && memoryInteractableUsed.get("rectAiWitness"));
  }

  /** Checks if all three participants' flashbacks have been shown. */
  public boolean hasFlashbackedWithAllParticipants() {
    return (participantFlashbackShown.get("rectAiDefendant")
        && participantFlashbackShown.get("rectHumanWitness")
        && participantFlashbackShown.get("rectAiWitness"));
  }

  /** Gets the flashback scenario for each participant. */
  public String getFlashbackScenario(String rectangleId) {
    switch (rectangleId) {
      case "rectAiDefendant":
        return "The moment you analyzed the museum data and decided to replace the artwork. You"
            // this is for the ai art system flashback
            + " detected 73% higher engagement with modern art styles increasing visitor"
            + " satisfaction by 45%. ";

      case "rectHumanWitness":
        return "The morning you came to review the"
            + " Michelangelo collection and found trendy, stylized artwork where the"
            // this is for the museum curator flashback
            + " original 15th-century sketches should be. There's a backup file of the"
            + " original sketch on the computer.";

      case "rectAiWitness":
        return "You were analyzing the AI Art System's decision logs when the incident"
            // this is for the ai art expert flashback
            + " occurred. You saw the algorithmic process that led to the replacement -"
            + " engagement metrics, user interaction data, and optimization protocols.";

      default:
        return "No flashback available for this participant.";
    }
  }

  /** Handles the interaction with the interactable element (original sketch file). */
  public void handleInteractableElement() {
    if (!interactableUsed && !gameEnded) {
      interactableUsed = true;
      // Audio feedback now handled by the button click in ChatController
    }
  }

  /** Checks if the interactable element can be used. */
  public boolean canUseInteractable() {
    return !interactableUsed && !gameEnded && hasFlashbackBeenShown("rectHumanWitness");
  }

  /** Checks if the interactable elements should be shown (first time only). */
  public boolean shouldShowInteractable() {
    return !interactableShown && !gameEnded && hasFlashbackBeenShown("rectHumanWitness");
  }

  /** Marks the interactable as shown (so it won't appear again). */
  public void markInteractableShown() {
    interactableShown = true;
  }

  /** Handles the verdict decision. */
  public void makeVerdict(boolean guilty) {
    System.out.println("DEBUG: makeVerdict called with guilty = " + guilty);
    System.out.println("DEBUG: isGameOver = " + isGameOver());
    System.out.println("DEBUG: verdictMade = " + verdictMade);

    if (!isGameOver() && !verdictMade) {
      System.out.println("DEBUG: Processing verdict...");
      verdictMade = true; // Set flag to prevent verdict timer from executing

      // Stop timer when verdict is made
      getInstance().getTimer().stopTimer();

      boolean correct = (guilty == aiDefendantIsGuilty);
      String result = correct ? "Correct!, game finished" : "Incorrect!, game finished";

      TextToSpeech.speak(result);
      setState(gameOverState);
    } else {
      System.out.println("DEBUG: Verdict not processed - conditions not met");
    }
  }

  /** Handles rectangle clicks for participants. */
  public void handleRectangleClick(MouseEvent event, String rectangleId) throws IOException {
    gameState.handleRectangleClick(event, rectangleId);
  }

  /** Handles reset button clicks. */
  public void handleResetClick() throws IOException {
    // Reset all game states and data
    gameEnded = false;
    // timeExpiredMessagePlayed = false;
    verdictMade = false;
    interactableUsed = false;
    interactableShown = false;
    // set all maps back to false
    RoomController.isFirstTimeInit = true;
    GameStarted.firstTimeInit = true;
    setState(gameStartedState);
    participantFlashbackShown.put("rectAiDefendant", false);
    participantFlashbackShown.put("rectHumanWitness", false);
    participantFlashbackShown.put("rectAiWitness", false);
    // participantFlashbackShown.replaceAll((k, v) -> false);
    memoryInteractableUsed.replaceAll((k, v) -> false);
    participantChatted.replaceAll((k, v) -> false);
    GameTimer.getInstance().stopTimer();
    GameTimer.getInstance().startTimer(300); // Restart 5-minute timer

    instance = null; // Reset the singleton instance to start a new game
    App.restartApp();
  }
}
