package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.Rectangle;
import nz.ac.auckland.se206.GameStateContext;
import nz.ac.auckland.se206.speech.TextToSpeech;

/**
 * Controller class for the courtroom view. Handles user interactions within the trial room where
 * the user can interact with the AI defendant and witnesses.
 */
public class RoomController {

  private static GameStateContext context = new GameStateContext();

  private static boolean isFirstTimeInit = true;

  /** Gets the shared game state context. */
  public static GameStateContext getContext() {
    return context;
  }

  @FXML private Rectangle rectAiDefendant;
  @FXML private Rectangle rectHumanWitness;
  @FXML private Rectangle rectAiWitness;
  @FXML private Rectangle rectInteractable;
  @FXML private Label lblTimer;
  @FXML private Label lblScenario;
  @FXML private Button btnGuilty;
  @FXML private Button btnNotGuilty;

  /** Initializes the courtroom view with the trial scenario and starts the timer. */
  @FXML
  public void initialize() {
    if (isFirstTimeInit) {
      TextToSpeech.speak(
          "Welcome to TrialAI"); // ORIGINAL TTS: "Welcome to TrialAI. You have 5 minutes to
                                 // question all three participants and determine if the AI Art
                                 // System acted ethically"
      isFirstTimeInit = false;
    }

    lblScenario.setText("AI Art System Trial: Unauthorized Replacement of Historical Artwork");

    // Update timer display every second
    Platform.runLater(() -> updateTimerDisplay());
  }

  /** Updates the timer display continuously. */
  private void updateTimerDisplay() { // Start a new thread to update the timer
    new Thread(
            () -> {
              while (!context.isGameOver()) { // Continuously update until game is over
                try {
                  Thread.sleep(1000); // Sleep for 1 second
                  Platform.runLater(
                      () -> {
                        int timeRemaining =
                            context.getTimeRemaining(); // Get time remaining from context
                        int minutes = timeRemaining / 60;
                        int seconds = timeRemaining % 60;
                        lblTimer.setText(
                            String.format(
                                "Time Remaining: %02d:%02d",
                                minutes, seconds)); // Update timer label

                        // Change color when time is low
                        if (timeRemaining <= 30) {
                          lblTimer.setStyle(
                              "-fx-text-fill: red; -fx-font-weight: bold;"); // Change to red when
                          // under 30 seconds
                        } else if (timeRemaining <= 60) {
                          lblTimer.setStyle(
                              "-fx-text-fill: orange; -fx-font-weight: bold;"); // Change to orange
                          // when under 1
                          // minute
                        }
                      });
                } catch (InterruptedException e) { // Handle thread interruption
                  Thread.currentThread().interrupt();
                  break;
                }
              }
            })
        .start();
  }

  /** Handles key pressed events. */
  @FXML
  public void onKeyPressed(KeyEvent event) {
    System.out.println("Key " + event.getCode() + " pressed");
  }

  /** Handles key released events. */
  @FXML
  public void onKeyReleased(KeyEvent event) {
    System.out.println("Key " + event.getCode() + " released");
  }

  /** Handles mouse clicks on participant rectangles. */
  @FXML
  private void handleRectangleClick(MouseEvent event) throws IOException {
    if (context.isGameEnded() && !context.isGameOver()) {
      // During verdict phase, don't allow new interactions
      return;
    }

    Rectangle clickedRectangle = (Rectangle) event.getSource();
    String rectangleId = clickedRectangle.getId();

    context.handleRectangleClick(event, rectangleId);
  }

  /** Handles guilty verdict button click. */
  @FXML
  private void onGuiltyClick(ActionEvent event) {
    System.out.println("DEBUG: Guilty button clicked!");
    System.out.println("DEBUG: isGameEnded = " + context.isGameEnded());
    System.out.println("DEBUG: isGameOver = " + context.isGameOver());

    if (context.isGameEnded() && !context.isGameOver()) {
      // Check if all participants have been chatted with
      if (!context.hasChattedWithAllParticipants()) {
        TextToSpeech.speak(
            "question all participants"); // ORIGINAL TTS: "You must question all three participants
                                          // before making a verdict!"
        return;
      }
      System.out.println("DEBUG: Calling makeVerdict(true)");
      context.makeVerdict(true);
    } else if (context.isGameOver()) {
      System.out.println("DEBUG: Game is already over - verdict already made");
      TextToSpeech.speak("game has ended."); // ORIGINAL TTS: "The game has already ended"
    } else {
      System.out.println("DEBUG: Game not in verdict phase yet");
      TextToSpeech.speak(
          "investigation not complete"); // ORIGINAL TTS: "You must wait for the investigation phase
                                         // to complete before making a verdict."
    }
  }

  /** Handles not guilty verdict button click. */
  @FXML
  private void onNotGuiltyClick(ActionEvent event) {
    if (context.isGameEnded() && !context.isGameOver()) {
      // Check if all participants have been chatted with
      if (!context.hasChattedWithAllParticipants()) {
        TextToSpeech.speak(
            "question all three participants"); // ORIGINAL TTS: "You must question all three
                                                // participants before making a verdict!"
        return;
      }
      context.makeVerdict(false);
    } else if (context.isGameOver()) {
      TextToSpeech.speak("game has ended."); // ORIGINAL TTS: "The game has already ended"
    } else {
      TextToSpeech.speak(
          "investigation not complete"); // ORIGINAL TTS: "You must wait for the investigation phase
                                         // to complete before making a verdict."
    }
  }

  /** Handles the legacy guess button (redirects to verdict phase). */
  @FXML
  private void handleGuessClick(ActionEvent event) throws IOException {
    if (!context.isGameEnded()) {
      TextToSpeech.speak(
          "Continue investigating"); // ORIGINAL TTS: "Continue investigating! Click on participants
                                     // to learn more about the incident."
    } else {
      TextToSpeech.speak(
          "Make your verdict"); // ORIGINAL TTS: "Make your verdict: Is the AI guilty or not guilty
                                // of acting unethically?"
    }
  }
}
