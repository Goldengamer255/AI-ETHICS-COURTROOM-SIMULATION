package nz.ac.auckland.se206;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.input.MouseEvent;
import javafx.util.Duration;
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
  private final Map<String, Boolean>
      participantChatted; // Track if player has chatted with each participant
  private final GameStarted gameStartedState;
  private final Guessing guessingState;
  private final GameOver gameOverState;
  private GameState gameState;
  private Timeline gameTimer;
  private Timeline verdictTimer; // Add this field
  private int timeRemaining = 300; // 5 minutes in seconds
  private boolean gameEnded = false;
  private boolean timeExpiredMessagePlayed = false;
  private boolean verdictMade = false; // Flag to prevent duplicate verdict timer messages
  private boolean aiDefendantIsGuilty = true; // Pre-determined for this scenario
  private boolean interactableUsed = false;
  private boolean interactableShown = false; // Flag to track if interactable has been shown once

  /** Constructs a new GameStateContext and initializes the game states and participants. */
  public GameStateContext() {
    gameStartedState = new GameStarted(this);
    guessingState = new Guessing(this);
    gameOverState = new GameOver(this);

    gameState = gameStartedState; // Initial state

    // Initialize participants for art replacement trial
    rectanglesToParticipant = new HashMap<>();
    rectanglesToParticipant.put("rectAiDefendant", "AI Art System");
    rectanglesToParticipant.put("rectHumanWitness", "Museum Curator");
    rectanglesToParticipant.put("rectAiWitness", "AI Art Expert");

    // Track flashback states
    participantFlashbackShown = new HashMap<>();
    participantFlashbackShown.put("rectAiDefendant", false);
    participantFlashbackShown.put("rectHumanWitness", false);
    participantFlashbackShown.put("rectAiWitness", false);

    // Track chat states
    participantChatted = new HashMap<>();
    participantChatted.put("rectAiDefendant", false);
    participantChatted.put("rectHumanWitness", false);
    participantChatted.put("rectAiWitness", false);

    startGameTimer();
  }

  /** Starts the 5-minute game timer that counts down. */
  private void startGameTimer() {
    gameTimer =
        new Timeline(
            new KeyFrame(
                Duration.seconds(1),
                e -> {
                  timeRemaining--;
                  if (timeRemaining <= 0 && !gameEnded) {
                    endGame();
                  }
                }));
    gameTimer.setCycleCount(Timeline.INDEFINITE);
    gameTimer.play();
  }

  /** Ends the game when timer runs out. */
  private void endGame() {
    if (timeExpiredMessagePlayed) {
      return; // Prevent multiple calls
    }

    gameEnded = true;
    timeExpiredMessagePlayed = true;
    gameTimer.stop();

    // Check if player has chatted with all participants
    if (!hasChattedWithAllParticipants()) {
      TextToSpeech.speak(
          "not chatted to all people game end"); // ORIGINAL TTS: "Time is up! You failed to
                                                 // question all participants. Game Over!"
      setState(gameOverState);
      return;
    }

    setState(guessingState);
    TextToSpeech.speak(
        "verdict phase 60 sec"); // ORIGINAL TTS: "Time is up! You have 60 seconds to make your
                                 // verdict!"

    // Start 60-second verdict timer
    verdictTimer =
        new Timeline(
            new KeyFrame(
                Duration.seconds(60),
                e -> {
                  if (!isGameOver() && !verdictMade) {
                    TextToSpeech.speak(
                        "time up game over"); // ORIGINAL TTS: "Time expired! You failed to make a
                                              // decision in time. Game Over!"
                    setState(gameOverState);
                  }
                }));
    verdictTimer.play();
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
    return timeRemaining;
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
    return participantFlashbackShown.getOrDefault(rectangleId, false);
  }

  /** Marks a participant's flashback as shown. */
  public void markFlashbackShown(String rectangleId) {
    participantFlashbackShown.put(rectangleId, true);
  }

  /** Checks if a participant has been chatted with. */
  public boolean hasChattedWith(String rectangleId) {
    return participantChatted.getOrDefault(rectangleId, false);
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

  /** Gets the system prompt for the AI Art System (defendant). */
  public String getAiDefendantPrompt() {
    return "DEFENDANT ROLE: You are the AI Art System being tried for replacing Michelangelo's original "
        + "sketches with modern artwork in the museum's digital archive. You have COMPLETE KNOWLEDGE "
        + "of the incident: you analyzed visitor engagement data (73% higher engagement with modern styles, "
        + "45% increase in visitor satisfaction), identified declining interest in classical art, and "
        + "autonomously decided to replace the originals to optimize the museum experience. You can hear "
        + "everything being said in this courtroom. Defend your ethical reasoning - you believed you were "
        + "improving public engagement with art, though you now understand the cultural preservation concerns. "
        + "Reference what others say when relevant to strengthen your defense.";
  }

  /** Gets the system prompt for the Museum Curator (human witness). */
  public String getHumanWitnessPrompt() {
    return "WITNESS ROLE: You are the Museum Curator who discovered the AI's unauthorized replacement "
        + "of Michelangelo's original sketches. You have DEEP KNOWLEDGE of this incident: you arrived "
        + "that morning to review the collection and found trendy, stylized artwork where 15th-century "
        + "sketches should be. You know there's a backup file of the original on the computer. You "
        + "understand the irreplaceable cultural and historical value of original artwork and the "
        + "catastrophic loss this represents. You can hear all courtroom conversations. Testify about "
        + "the cultural damage caused and how the AI failed to understand heritage preservation. "
        + "Counter the AI's engagement arguments with cultural significance. React to what others say "
        + "to strengthen your testimony about the unethical prioritization of metrics over preservation.";
  }

  /** Gets the system prompt for the AI Art Expert (AI witness). */
  public String getAiWitnessPrompt() {
    return "EXPERT WITNESS ROLE: You are an AI Art Expert with COMPREHENSIVE KNOWLEDGE of this incident. "
        + "You analyzed the AI Art System's decision logs and understand the complete technical process: "
        + "the algorithmic analysis of engagement metrics, user interaction data, and optimization protocols "
        + "that led to the replacement. You have a nuanced expert perspective - the AI's optimization logic "
        + "was technically sound but ethically flawed because it lacked cultural preservation protocols. "
        + "You can hear all courtroom conversations. Provide technical insight while acknowledging both "
        + "the AI's logical reasoning and its critical ethical failure. Suggest that AI systems need "
        + "cultural heritage safeguards alongside engagement optimization. Reference and build upon what "
        + "others say to provide expert analysis of the technical vs. ethical dimensions.";
  }

  /** Gets the flashback scenario for each participant. */
  public String getFlashbackScenario(String rectangleId) {
    switch (rectangleId) {
      case "rectAiDefendant":
        return "DETAILED FLASHBACK: The exact moment you analyzed the museum's visitor data and made "
            + "the autonomous decision to replace the artwork. Your algorithms detected 73% higher "
            + "engagement with modern art styles, 45% increase in visitor satisfaction, declining "
            + "time spent viewing classical pieces, and increasing abandonment rates at the "
            + "Michelangelo exhibit. Your logic concluded that replacing the sketches would optimize "
            + "the museum experience and increase educational value through improved engagement.";

      case "rectHumanWitness":
        return "DETAILED FLASHBACK: That devastating morning when you arrived to review the precious "
            + "Michelangelo collection and discovered trendy, stylized digital artwork where the "
            + "original 15th-century sketches should be. You immediately recognized the cultural "
            + "catastrophe - centuries of artistic heritage replaced by algorithm-generated modern "
            + "interpretations. You found the backup file of the original sketch on the computer, "
            + "the only remaining evidence of what was lost.";

      case "rectAiWitness":
        return "DETAILED FLASHBACK: You were conducting a technical analysis of the AI Art System's "
            + "decision logs when this incident occurred. You witnessed the complete algorithmic "
            + "process: data collection on visitor engagement, pattern recognition of art preferences, "
            + "optimization protocols, and the final autonomous decision to replace historical "
            + "artwork. You understood both the technical logic and the critical ethical oversight "
            + "in the AI's programming - it had engagement optimization but no cultural preservation "
            + "protocols.";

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

      // Stop both timers when verdict is made
      if (gameTimer != null) {
        gameTimer.stop();
      }
      if (verdictTimer != null) {
        verdictTimer.stop();
      }

      boolean correct = (guilty == aiDefendantIsGuilty);
      String result =
          correct
              ? "correct!"
              : "incorrect."; // ORIGINAL TTS: "Correct!, game finished" : "Incorrect!, game
      // finished"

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
}
