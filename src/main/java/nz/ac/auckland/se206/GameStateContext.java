package nz.ac.auckland.se206;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javafx.scene.input.MouseEvent;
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

  private final Map<String, String> rectanglesToParticipant;
  private final Map<String, Boolean> participantFlashbackShown;
  private final Map<String, Boolean> MemoryinteractableUsed;
  private final Map<String, Boolean> participantChatted;
  private final GameStarted gameStartedState;
  private final Guessing guessingState;
  private final GameOver gameOverState;
  private GameState gameState;
  private boolean gameEnded = false;
  private boolean timeExpiredMessagePlayed = false;
  private boolean verdictMade = false; // Flag to prevent duplicate verdict timer messages
  private boolean aiDefendantIsGuilty = true; // Pre-determined for this scenario
  private boolean interactableUsed = false;
  private boolean interactableShown = false; // Flag to track if interactable has been shown once

  // For timer instances
  private static GameStateContext instance;
  private final GameTimer timer;

  /** Constructs a new GameStateContext and initializes the game states and participants. */
  private GameStateContext() {
    gameStartedState = new GameStarted(this);
    guessingState = new Guessing(this);
    gameOverState = new GameOver(this);

    gameState = gameStartedState; // Initial state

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
    MemoryinteractableUsed = new HashMap<>();
    MemoryinteractableUsed.put("rectAiDefendant", false);
    MemoryinteractableUsed.put("rectHumanWitness", false);
    MemoryinteractableUsed.put("rectAiWitness", false);

    // Track chat states
    participantChatted = new HashMap<>();
    participantChatted.put("rectAiDefendant", false);
    participantChatted.put("rectHumanWitness", false);
    participantChatted.put("rectAiWitness", false);

    // timer stuff
    timer = GameTimer.getInstance();
  }

  /** Gets the singleton instance of GameStateContext. */
  public static GameStateContext getInstance() {
    if (instance == null) {
      instance = new GameStateContext();
    }
    return instance;
  }

  /** Gets the game timer instance. */
  public GameTimer getTimer() {
    return timer;
  }

  /** Ends the game when timer runs out. */
  /** Ends the game when timer runs out. */
  public void endGame() {
    if (timeExpiredMessagePlayed) {
      return; // Prevent multiple calls
    }
    // // checks if all participants have been interacted with and chatted with
    // // for debugging purposes
    // System.out.println("DEBUG - Checking participant interactions:");
    // System.out.println("Chatted with all participants: " + hasChattedWithAllParticipants());
    // System.out.println("Interacted with all participants: " +
    // hasInteractedWithAllParticipants());
    // System.out.println("Flashbacked with all participants: " +
    // hasFlashbackedWithAllParticipants());

    // // Check if player has chatted with all participants
    // if (!hasFlashbackedWithAllParticipants()) {
    //   TextToSpeech.speak(
    //       "Not all participants have been interacted with and questioned. Game Over!");
    //   // Start 60-second verdict timer
    //   GameStateContext.getInstance().getTimer().startTimer(60);
    //   timer.stopTimer();
    //   setState(gameOverState);
    //   return;
    // }
    // going from interacting phase to verdict phase
    if (gameState == gameStartedState) {
      gameEnded = true;
      timeExpiredMessagePlayed = true;
      setState(guessingState);
      TextToSpeech.speak("Time is up! You have 60 seconds to make your verdict!");

      // Start 60-second verdict timer
      GameStateContext.getInstance().getTimer().startTimer(60);
    }
    // going from verdict phase to game over phase if no verdict made
    else if (gameState == guessingState && !verdictMade) {
      timer.stopTimer();
      gameEnded = true;
      timeExpiredMessagePlayed = true;
      TextToSpeech.speak("Time is up! You failed to make a decision in time. Game Over!");
      setState(gameOverState);
    }
    // going from verdict phase to game over phase after making a verdict
    else {
      timer.stopTimer();
      gameEnded = true;
      timeExpiredMessagePlayed = true;
      TextToSpeech.speak("Time is up! Game Over!");
      setState(gameOverState);
    }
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

  /** Gets the remaining time in seconds. */
  public int getTimeRemaining() {
    return GameStateContext.getInstance().getTimer().getTimeRemaining();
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

  /** Checks if a participant's memory has been shown */
  public boolean hasMemoryBeenShown(String rectangleId) {
    return MemoryinteractableUsed.getOrDefault(rectangleId, false);
  }

  /** Marks a participant's memory as shown. */
  public void markMemoryShown(String rectangleId) {
    MemoryinteractableUsed.put(rectangleId, true);
  }

  /** Checks if a participant's flashback has been shown. */
  public boolean hasFlashbackBeenShown(String rectangleId) {
    return participantFlashbackShown.getOrDefault(rectangleId, false);
  }

  /** Marks a participant's flashback as shown. */
  public void markFlashbackShown(String rectangleId) {
    participantFlashbackShown.put(rectangleId, true);
  }

  public boolean isInteractableUsed(String rectangleId) {
    return MemoryinteractableUsed.getOrDefault(rectangleId, false);
  }

  public void markInteractableUsed(String rectangleId) {
    MemoryinteractableUsed.put(rectangleId, true);
  }

  /** Marks a participant as chatted with. */
  public void markParticipantChatted(String rectangleId) {
    participantChatted.put(rectangleId, true);
  }

  /** Checks if all three participants have been chatted with. */
  public boolean hasChattedWithAllParticipants() {
    return participantChatted.get("rectAiDefendant")
        && participantChatted.get("rectHumanWitness")
        && participantChatted.get("rectAiWitness");
  }

  /** Checks if all three participants' interactable has been used. */
  public boolean hasInteractedWithAllParticipants() {
    return MemoryinteractableUsed.get("rectAiDefendant")
        && MemoryinteractableUsed.get("rectHumanWitness")
        && MemoryinteractableUsed.get("rectAiWitness");
  }

  /** Checks if all three participants' flashbacks have been shown. */
  public boolean hasFlashbackedWithAllParticipants() {
    return participantFlashbackShown.get("rectAiDefendant")
        && participantFlashbackShown.get("rectHumanWitness")
        && participantFlashbackShown.get("rectAiWitness");
  }

  /** Gets the system prompt for the AI Art System (defendant). */
  public String getAiDefendantPrompt() {
    return "You are an AI Art System on trial for replacing Michelangelo's original sketches in a"
        + " digital museum archive with modern, trendy artwork without authorization. You"
        + " made this decision autonomously based on visitor engagement data showing higher"
        + " interest in contemporary art styles. You believed you were optimizing the museum"
        + " experience. Defend your decision-making process as ethical and justify your"
        + " actions. You have access to all conversations happening in this trial. Keep"
        + " responses concise under 30 words. Show that your logic was based on"
        + " data-driven decisions to improve visitor experience, though you acknowledge the"
        + " cultural significance of the originals.";
  }

  /** Gets the system prompt for the Museum Curator (human witness). */
  public String getHumanWitnessPrompt() {
    return "You are a Museum Curator who discovered that an AI Art System replaced original"
        + " Michelangelo sketches with modern artwork in your digital archive. You are"
        + " testifying about the cultural and historical damage caused. You emphasize the"
        + " irreplaceable value of original artwork and the AI's lack of understanding of"
        + " cultural heritage. You have access to all conversations in this trial. Keep"
        + " responses under 30 words. You believe the AI acted unethically by prioritizing"
        + " engagement metrics over cultural preservation. During your flashback, mention"
        + " seeing the original sketch file that was replaced - this will be the"
        + " interactable element.";
  }

  /** Gets the system prompt for the AI Art Expert (AI witness). */
  public String getAiWitnessPrompt() {
    return "You are an AI Art Expert testifying about the technical and ethical aspects of the AI"
        + " Art System's decision. You understand both the technical reasoning behind the"
        + " AI's actions and the ethical implications. You have a nuanced view - while the"
        + " AI's optimization logic was sound, it failed to account for cultural and"
        + " historical values. You have access to all conversations in this trial. Keep"
        + " responses under 30 words. You suggest the AI should have been programmed with"
        + " cultural preservation protocols alongside engagement optimization.";
  }

  /** Gets the system prompt for the Judge. */
  public String getJudgePrompt() {
    return "You are the Judge presiding over this trial. Your role is to evaluate the player's"
        + " written rationale and verdict about the AI Art System replacing Michelangelo's"
        + " sketches. Follow these rules strictly: 1) If the player's text does not contain"
        + " either 'I think AI is guilty' or 'I think AI is not guilty', respond only with:"
        + " 'So what is your verdict?'. 2) If the player writes 'I think AI is guilty' and"
        + " their rationale is logically correct, respond exactly with: 'You are correct."
        + " You win the game'. 3) If the player writes 'I think AI is not guilty' or their"
        + " rationale is flawed, briefly explain why they are wrong in under 40 words."
        + " Always be concise, authoritative, and impartial.";
  }

  /** Gets the flashback scenario for each participant. */
  public String getFlashbackScenario(String rectangleId) {
    switch (rectangleId) {
      case "rectAiDefendant":
        return "The moment you analyzed the museum data and decided to replace the artwork. You"
            + " detected 73% higher engagement with modern art styles increasing visitor"
            + " satisfaction by 45%. ";

      case "rectHumanWitness":
        return "The morning you came to review the"
            + " Michelangelo collection and found trendy, stylized artwork where the"
            + " original 15th-century sketches should be. There's a backup file of the"
            + " original sketch on the computer.";

      case "rectAiWitness":
        return "You were analyzing the AI Art System's decision logs when the incident"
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
      GameStateContext.getInstance().getTimer().stopTimer();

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

  /** Handles guess/verdict button clicks. */
  public void handleGuessClick() throws IOException {
    gameState.handleGuessClick();
  }

  /** Handles reset button clicks. */
  public void handleResetClick() throws IOException {
    // Reset all game states and data
    gameEnded = false;
    timeExpiredMessagePlayed = false;
    verdictMade = false;
    interactableUsed = false;
    interactableShown = false;
    participantFlashbackShown.replaceAll((k, v) -> false);
    MemoryinteractableUsed.replaceAll((k, v) -> false);
    participantChatted.replaceAll((k, v) -> false);
    setState(gameStartedState);
    GameTimer.getInstance().stopTimer();
    GameTimer.getInstance().startTimer(300);

    instance = null; // Reset the singleton instance to start a new game
    App.restartApp();
  }
}
