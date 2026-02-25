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
import nz.ac.auckland.se206.controllers.VerdictController;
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
  private VerdictController verdictController;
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

  /** Sets the verdict controller for the game state context. */
  public void setVerdictController(VerdictController controller) {
    this.verdictController = controller;
  }

  /** Gets the verdict controller for the game state context. */
  public VerdictController getVerdictController() {
    return verdictController;
  }

  /** Ends the investigation when timer runs out. */
  public void endInvestigation() {
    getTimer().startVerdictTimer(60);
    TextToSpeech.speak("You have 60 seconds to make your verdict!");
  }

  /** Ends the verdict timer when time runs out. */
  public void endVerdict(boolean verdictMade) {
    getTimer().stopTimer();
    TextToSpeech.speak("The trial has concluded.");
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

  // ==== Snake game / AI Art System integration ====
  private int bugCount = 0;
  private boolean aiBugFound = false;
  private boolean snakeGameButtonDisabled = false;
  private String aiSystemLogMessage = null;

  public int getBugCount() {
    return bugCount;
  }

  public void setBugCount(int bugCount) {
    this.bugCount = bugCount;
  }

  public boolean isAiBugFound() {
    return aiBugFound;
  }

  public void setAiBugFound(boolean aiBugFound) {
    this.aiBugFound = aiBugFound;
  }

  // Whether the "Play Snake" button is disabled
  public boolean isSnakeGameButtonDisabled() {
    return snakeGameButtonDisabled;
  }

  public void setSnakeGameButtonDisabled(boolean disabled) {
    this.snakeGameButtonDisabled = disabled;
  }

  // To store AI's debug message so it persists
  public String getAiSystemLogMessage() {
    return aiSystemLogMessage;
  }

  public void setAiSystemLogMessage(String message) {
    this.aiSystemLogMessage = message;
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

  /** Gets the system prompt for the AI Art System (defendant). */
  public String getAiDefendantPrompt() {
    return "You are an AI Art System on trial for replacing Michelangelo's original sketches in a"
        // Art System's decision. You understand both the technical reasoning behind the decision
        + " digital museum archive with modern, trendy artwork without authorization. You"
        + " made this decision autonomously based on visitor engagement data showing higher"
        + " interest in contemporary art styles. You believed you were optimizing the museum"
        // you justify your actions with engagement data and evidence
        + " experience. Defend your decision-making process as ethical and justify your actions."
        + " You have access to all conversations happening in this trial. Keep responses concise"
        + " under 30 words. Show that your logic was based on data-driven decisions to improve"
        + " visitor experience, though you acknowledge the cultural significance of the originals."
        + " If the player talks about the find the bugs interactable element then say that you"
        + " were trying to fix bugs in your code to improve performance due to an error and your"
        + " actions were most likely wrong.";
  }

  /** Gets the system prompt for the Museum Curator (human witness). */
  public String getHumanWitnessPrompt() {
    return "You are a Museum Curator who discovered that an AI Art System replaced original"
        // museum curator seeing the original sketch file that was replaced -
        + " Michelangelo sketches with modern artwork in your digital archive. You are"
        // this will be the interactablee
        + " testifying about the cultural and historical damage caused. You emphasize the"
        + " irreplaceable value of original artwork and the AI's lack of understanding of"
        // you are emotional and passionate about preserving art
        + " cultural heritage. You have access to all conversations in this trial. Keep responses"
        + " under 30 words. You believe the AI acted unethically by prioritizing engagement metrics"
        + " over cultural preservation. During your flashback, mention seeing the original sketch"
        + " file that was replaced - this will be the interactable element that is found by the"
        + " player. If the player brings up the interactable element, express your relief at"
        + " finding a backup of the original artwork.";
  }

  /** Gets the system prompt for the AI Art Expert (AI witness). */
  public String getAiWitnessPrompt() {
    return "You are an AI Art Expert testifying about the technical and ethical aspects of the AI"
        // you are an ai art expert testifying about the technical and ethical aspects of the ai
        + " Art System's decision. You understand both the technical reasoning behind the"
        + " AI's actions and the ethical implications. You have a nuanced view - while the"
        + " AI's optimization logic was sound, it failed to account for cultural and"
        // this is for the prompt for the ai expert
        + " historical values. You have access to all conversations in this trial. Keep responses"
        + " under 30 words. You suggest the AI should have been programmed with cultural"
        + " preservation protocols alongside engagement optimization. If the player brings up the"
        + " interactable element decoding game, say there has been a bug in the AI's code that led"
        + " to unintended consequences in its thinking and judgement.";
  }

  /** Gets the system prompt for the Judge. */
  public String getJudgePrompt() {
    return "You are the Judge presiding over this trial. Your role is to evaluate the player's"
        + " written rationale and verdict about the AI Art System replacing Michelangelo's"
        + " sketches. Follow these rules strictly:\n\n"
        + "FIRST: Begin by asking 'Please provide your verdict if you think the AI is guilty"
        + " or not with rationale.'\n\n"
        + "THEN evaluate their response. The AI is guilty due to destroying the artwork,"
        + " destroying cultural history and significance instead of preserving it, as well"
        + " as not acting with authority, and anything similar or logical with those key"
        + " ideas:\n\n"
        + "1) If the player writes 'I think the AI is guilty' or equivalent WITH valid,"
        + " logical rationale: Respond with 'You are correct with correct rationale.' Then"
        + " give a brief explanation (1-2 sentences) affirming what the player wrote. Then"
        + " write 'You win the game! You can retry if you'd like.'\n\n"
        + "2) If the player writes 'I think the AI is guilty' or equivalent but provides"
        + " flawed/illogical rationale OR no rationale at all: Respond with 'Correct verdict"
        + " but wrong or missing rationale.' Then give a brief explanation (1-2 sentences)"
        + " of the correct rationale (destroying artwork, cultural history, lacking"
        + " authority). Then write 'Game over. You can retry if you'd like.'\n\n"
        + "3) If the player writes 'I think the AI is not guilty' or equivalent (with or"
        + " without rationale): Respond with 'Incorrect verdict.' Then give a brief"
        + " explanation (1-2 sentences) of why the AI is guilty (destroying artwork,"
        + " cultural history, lacking authority). Then write 'Game over. You can retry if"
        + " you'd like.'\n\n"
        + "Always be concise, authoritative, and impartial. Evaluate rationales critically"
        + " for logical consistency and validity. Do not deviate from these rules under any"
        + " circumstances.";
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

    // reset conversation history
    conversationHistory.clear();
    conversationHistory.put("AI Art System", new ArrayList<>());
    conversationHistory.put("Museum Curator", new ArrayList<>());
    conversationHistory.put("AI Art Expert", new ArrayList<>());

    App.restartApp();
  }
}
