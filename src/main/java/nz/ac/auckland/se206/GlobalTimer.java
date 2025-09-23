package nz.ac.auckland.se206;

import java.util.Timer;
import java.util.TimerTask;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/* Singleton class to manage the global timer  */
public class GlobalTimer {

  private static GlobalTimer instance;
  private final StringProperty timeText = new SimpleStringProperty();
  private int timeRemaining; // in seconds
  private Timer timer;
  private boolean running = false;

  private GlobalTimer() {}

  /**
   * Gets the singleton instance of the GlobalTimer.
   *
   * @return the singleton instance
   */
  public static GlobalTimer getInstance() {
    if (instance == null) {
      instance = new GlobalTimer();
    }
    return instance;
  }

  /**
   * Gets the time text property.
   *
   * @return the time text property
   */
  public StringProperty timeTextProperty() {
    return timeText;
  }

  /**
   * Starts the timer with the specified number of seconds.
   *
   * @param seconds
   */
  public void start(int seconds) {
    if (running) {
      return; // Already running
    }
    running = true;

    this.timeRemaining = seconds;
    timer = new Timer();
    updateLabel();

    timer.scheduleAtFixedRate(
        new TimerTask() {
          @Override
          public void run() {
            if (timeRemaining > 0) {
              timeRemaining--;
              updateLabel();
            } else {
              timer.cancel();
              running = false;
              Platform.runLater(
                  () -> {
                    try {
                      App.setRoot("verdict"); // Replace with your timeout FXML
                    } catch (Exception e) {
                      e.printStackTrace();
                    }
                  });
            }
          }
        },
        1000,
        1000);
  }

  /** Stops the timer and allows the finish callback to run */
  public void stop() {
    if (timer != null) {
      timer.cancel();
      timer = null;
    }
  }

  /** Updates the timer label with the remaining time. */
  private void updateLabel() {
    Platform.runLater(
        () -> {
          String minutes = String.format("%02d", timeRemaining / 60);
          String seconds = String.format("%02d", timeRemaining % 60);
          timeText.set("Time Left: " + minutes + ":" + seconds);
        });
  }
}
