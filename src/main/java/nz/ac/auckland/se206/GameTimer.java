package nz.ac.auckland.se206;

import java.io.IOException;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import javafx.util.Duration;

public class GameTimer {
  // Static fields first
  private static GameTimer instance;
  private static GameStateContext context = GameStateContext.getInstance();

  /**
   * Gets the singleton instance of GameTimer.
   *
   * @return the singleton instance of GameTimer
   */
  public static GameTimer getInstance() {
    if (instance == null) {
      instance = new GameTimer();
    }
    return instance;
  }

  // Instance fields after getInstance
  private int timeRemaining; // Time remaining in seconds
  private Timeline timer;

  @FXML private Pane room;

  // Constructor
  private GameTimer() {}

  /**
   * Starts a timer that counts down from the given time.
   *
   * @param seconds the starting time in seconds
   */
  public void startTimer(int seconds) {
    stopTimer(); // Stop any existing timer
    timeRemaining = seconds;

    // actual timer logic
    timer =
        new Timeline(
            new KeyFrame(
                Duration.seconds(1),
                e -> {
                  timeRemaining--;
                  if (timeRemaining <= 0) {
                    stopTimer();
                    context.setState(context.getGuessingState());
                    context.endGame(); // Notify context that time expired

                    // Switch to Judge chat after timer runs out
                    Platform.runLater(
                        () -> {
                          Stage stage = context.getStage();
                          System.out.println("DEBUG: Stage fetched from context = " + stage);
                          try {
                            ChatLoader.loadChatRoot(stage, "Judge");
                          } catch (IOException ex) {
                            ex.printStackTrace();
                          }
                        });
                  }
                }));
    timer.setCycleCount(Timeline.INDEFINITE);
    timer.play();
  }

  /**
   * Starts a verdict countdown timer of 60 seconds.
   *
   * @param seconds the starting time in seconds
   */
  public void startVerdictTimer(int seconds) {
    stopTimer(); // Stop any existing timer
    timeRemaining = seconds;

    // actual timer logic
    timer =
        new Timeline(
            new KeyFrame(
                Duration.seconds(1),
                e -> {
                  timeRemaining--;
                  if (timeRemaining <= 0) {
                    stopTimer();
                    context.setState(context.getGameOverState());
                    context.endVerdict(false);
                  }
                }));
    timer.setCycleCount(Timeline.INDEFINITE);
    timer.play();
  }

  /** Stops the timer. */
  public void stopTimer() {
    if (timer != null) {
      timer.stop();
    }
  }

  /**
   * Returns the time remaining in seconds.
   *
   * @return time remaining in seconds
   */
  public int getTimeRemaining() {
    return timeRemaining;
  }
}
