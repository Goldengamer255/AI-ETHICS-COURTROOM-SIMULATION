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

/** Controller for the second room view where participants can be interrogated. */
public class RoomSecondController {

  private GameStateContext context = GameStateContext.getInstance();
  private String currentParticipantId;
  private Timeline timerTimeline;

  @FXML private Label lblParticipantName;
  @FXML private Label lblTimer;
  @FXML private Button btnStartChat;
  @FXML private Button btnBackToFirstRoom;
  @FXML private Button btnInteractable;

  /** Initializes the second room view. */
  @FXML
  public void initialize() {
    startTimerDisplay();
  }

  /** Sets the current participant and updates the display. */
  public void setParticipant(String rectangleId) {
    this.currentParticipantId = rectangleId;
    String participantName = context.getParticipant(rectangleId);
    lblParticipantName.setText(participantName + "'s Inner Room");

    // Show interactable if available (for Museum Curator) and if button exists
    if (context.shouldShowInteractable()
        && "rectHumanWitness".equals(rectangleId)
        && btnInteractable != null) {
      btnInteractable.setVisible(true);
      context.markInteractableShown();
    }
  }

  /** Handles starting the chat/interrogation. */
  @FXML
  private void onStartChat(ActionEvent event) throws IOException {
    // Mark participant as chatted with
    context.markParticipantChatted(currentParticipantId);

    // Load chat scene
    FXMLLoader loader = new FXMLLoader(App.class.getResource("/fxml/chat.fxml"));
    Parent root = loader.load();

    // Pass participant info to chat controller
    ChatController controller = loader.getController();
    controller.setParticipant(currentParticipantId);

    Scene scene = new Scene(root);
    Stage stage = (Stage) btnStartChat.getScene().getWindow();
    stage.setScene(scene);
    stage.show();
  }

  /** Handles going back to first room. */
  @FXML
  private void onBackToFirstRoom(ActionEvent event) throws IOException {
    String fxmlFile = getFirstRoomFxml(currentParticipantId);
    FXMLLoader loader = new FXMLLoader(App.class.getResource("/fxml/" + fxmlFile));
    Parent root = loader.load();

    // Pass participant info back
    RoomFirstController controller = loader.getController();
    controller.setParticipant(currentParticipantId);

    Scene scene = new Scene(root);
    Stage stage = (Stage) btnBackToFirstRoom.getScene().getWindow();
    stage.setScene(scene);
    stage.show();
  }

  /** Gets the appropriate first room FXML file for a participant. */
  private String getFirstRoomFxml(String rectangleId) {
    switch (rectangleId) {
      case "rectAiDefendant":
        return "room_ai_defendant_first.fxml";
      case "rectHumanWitness":
        return "room_curator_first.fxml";
      case "rectAiWitness":
        return "room_expert_first.fxml";
      default:
        return "room_first.fxml"; // fallback
    }
  }

  /** Handles interactable element click. */
  @FXML
  private void onInteractableClick(ActionEvent event) {
    if (context.canUseInteractable()) {
      context.handleInteractableElement();
      // Add specific feedback for the original sketch file
      if ("rectHumanWitness".equals(currentParticipantId) && btnInteractable != null) {
        // TextToSpeech.speak("You found the original Michelangelo sketch file!");
        btnInteractable.setText("Evidence Found!");
      }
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
