package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.util.Duration;
import nz.ac.auckland.se206.App;
import nz.ac.auckland.se206.GameStateContext;
import nz.ac.auckland.se206.speech.TextToSpeech;

/** Controller for the first room view where participants are initially encountered. */
public class RoomFirstController {

  private GameStateContext context = GameStateContext.getInstance();
  private String currentParticipantId;
  private Timeline timerTimeline;

  @FXML private Label lblParticipantName;
  @FXML private Label lblTimer;
  @FXML private Button btnEnterSecondRoom;
  @FXML private Button btnBackToMain;
  @FXML private Button btnViewFlashback;

  /** Initializes the first room view. */
  @FXML
  public void initialize() {
    startTimerDisplay();
  }

  /** Sets the current participant and updates the display. */
  public void setParticipant(String rectangleId) {
    this.currentParticipantId = rectangleId;
    String participantName = context.getParticipant(rectangleId);
    lblParticipantName.setText(participantName + "'s Space");

    // Show flashback button if not viewed yet
    if (!context.hasFlashbackBeenShown(rectangleId)) {
      btnViewFlashback.setVisible(true);
    }
  }

  /** Handles entering the second room. */
  @FXML
  private void onEnterSecondRoom(ActionEvent event) throws IOException {
    String fxmlFile = getSecondRoomFxml(currentParticipantId);
    FXMLLoader loader = new FXMLLoader(App.class.getResource("/fxml/" + fxmlFile));
    Parent root = loader.load();

    // Pass participant info to second room
    RoomSecondController controller = loader.getController();
    controller.setParticipant(currentParticipantId);

    Scene scene = new Scene(root);
    Stage stage = (Stage) btnEnterSecondRoom.getScene().getWindow();
    stage.setScene(scene);
    stage.show();
  }

  /** Gets the appropriate second room FXML file for a participant. */
  private String getSecondRoomFxml(String rectangleId) {
    switch (rectangleId) {
      case "rectAiDefendant":
        return "room_ai_defendant_second.fxml";
      case "rectHumanWitness":
        return "room_curator_second.fxml";
      case "rectAiWitness":
        return "room_expert_second.fxml";
      default:
        return "room_second.fxml"; // fallback
    }
  }

  /** Handles going back to main room. */
  @FXML
  private void onBackToMain(ActionEvent event) throws IOException {
    App.setRoot("room");
  }

  /** Handles viewing flashback. */
  @FXML
  private void onViewFlashback(ActionEvent event) {
    if (currentParticipantId != null && !context.hasFlashbackBeenShown(currentParticipantId)) {
      String flashback = context.getFlashbackScenario(currentParticipantId);
      TextToSpeech.speak(flashback);
      context.markFlashbackShown(currentParticipantId);
      btnViewFlashback.setVisible(false); // Hide after viewing
    }
  }

  /** Starts the timer display update. */
  private void startTimerDisplay() {
    timerTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> updateTimerDisplay()));
    timerTimeline.setCycleCount(Timeline.INDEFINITE);
    timerTimeline.play();
  }

  /** Updates the timer display. */
  private void updateTimerDisplay() {
    if (context != null) {
      int timeRemaining = context.getTimeRemaining();
      int minutes = timeRemaining / 60;
      int seconds = timeRemaining % 60;
      lblTimer.setText(String.format("Time Remaining: %02d:%02d", minutes, seconds));
    }
  }
}
