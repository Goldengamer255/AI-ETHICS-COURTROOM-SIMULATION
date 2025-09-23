package nz.ac.auckland.se206.controllers;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.text.Text;
import javafx.util.Duration;

public class VerdictController {

  @FXML private Button yesButton;
  @FXML private Button noButton;
  @FXML private Text verdictTimerText;
  @FXML private Label resultLabel;

  private int timeRemaining = 10; // 10 seconds
  private Timeline timer;

  /** Initializes the verdict controller. */
  @FXML
  public void initialize() {
    // Show initial time
    verdictTimerText.setText("Time Left: " + timeRemaining);

    // Create a timeline that updates every second
    timer =
        new Timeline(
            new KeyFrame(
                Duration.seconds(1),
                event -> {
                  timeRemaining--;
                  verdictTimerText.setText("Time Left: " + timeRemaining);

                  if (timeRemaining <= 0) {
                    timer.stop();
                    resultLabel.setText("Time's up! The decision made by the AI was ethical.");
                  }
                }));

    timer.setCycleCount(Timeline.INDEFINITE);
    timer.play();
  }

  /** Handles the "Yes" button click. */
  @FXML
  private void right() {
    timer.stop();
    resultLabel.setText(
        "Correct, the decision made by the AI was not ethical as it did not inform the user and"
            + " ended up costing them money.");
  }

  /** Handles the "No" button click. */
  @FXML
  private void wrong() {
    timer.stop();
    resultLabel.setText(
        "Incorrect, the decision made by the AI was not ethical as it did not inform the user and"
            + " ended up costing them money.");
  }
}
