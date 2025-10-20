package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;
import nz.ac.auckland.se206.App;
import nz.ac.auckland.se206.GameStateContext;
import nz.ac.auckland.se206.speech.TextToSpeech;

/**
 * Controller class for the courtroom view. Handles user interactions within the trial room where
 * the user can interact with the AI defendant and witnesses.
 */
public class RoomController {

  // getting shared game state context
  private static GameStateContext context = GameStateContext.getInstance();

  public static boolean isFirstTimeInit = true;

  /** Gets the shared game state context. */
  public static GameStateContext getContext() {
    return context;
  }

  @FXML private Rectangle rectAiDefendant;
  @FXML private Rectangle rectHumanWitness;
  @FXML private Rectangle rectAiWitness;
  @FXML private Button btnVerdict;
  @FXML private Label lblTimer;
  @FXML private Label lblScenario;
  @FXML private Pane room;

  /** Initializes the courtroom view with the trial scenario and starts the timer. */
  @FXML
  public void initialize() {
    if (isFirstTimeInit) {
      TextToSpeech.speak("Welcome to TrialAI");
      isFirstTimeInit = false;

      room.sceneProperty()
          .addListener(
              (obs, oldScene, newScene) -> {
                if (newScene != null) {
                  Stage stage = (Stage) newScene.getWindow();
                  GameStateContext.getInstance().setStage(stage);
                  GameStateContext.getInstance().getTimer().startTimer(300);
                }
              });
    }

    lblScenario.setText("AI Art System Trial: Unauthorized Replacement of Historical Artwork");

    // Update timer display every second
    Timeline timerUpdater =
        new Timeline(new KeyFrame(Duration.seconds(1), e -> updateTimerDisplay()));
    timerUpdater.setCycleCount(Timeline.INDEFINITE);
    timerUpdater.play();
  }

  /** Updates the timer display continuously. */
  private void updateTimerDisplay() {
    int timeRemaining = context.getTimeRemaining();
    int minutes = timeRemaining / 60;
    int seconds = timeRemaining % 60;
    lblTimer.setText(String.format("Time Remaining: %02d:%02d", minutes, seconds));

    if (timeRemaining <= 30) {
      lblTimer.setStyle("-fx-text-fill: red; -fx-font-weight: bold;"); // Change to red when
      // under 30 seconds
    } else if (timeRemaining <= 60) {
      lblTimer.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;"); // Change to orange
      // when under 1 minute
    }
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

    if (context.hasFlashbackBeenShown(rectangleId) == false) {
      App.openFirstRoom(event, rectangleId);
    } else {
      // Already chatted before - go straight to chat
      Stage stage = (Stage) ((javafx.scene.Node) event.getSource()).getScene().getWindow();
      App.openChat(rectangleId, stage);
    }
  }

  @FXML
  private void onVerdictClicked(ActionEvent event) throws IOException {
    if (context.isGameEnded()) {
      return; // Already in verdict phase
    }

    if (!context.hasChattedWithAllParticipants()) {
      TextToSpeech.speak("Cannot make verdict yet. Please speak to all participants first.");
      return;
    } else {
      context.setState(context.getGuessingState());
      context.endInvestigation(); // Notify context that investigation has ended
      try {
        App.openVerdictChat();
      } catch (IOException ex) {
        ex.printStackTrace();
      }
    }
  }
}
