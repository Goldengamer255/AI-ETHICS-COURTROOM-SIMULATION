package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import nz.ac.auckland.se206.App;
import nz.ac.auckland.se206.GlobalTimer;
import nz.ac.auckland.se206.speech.TextToSpeech;

/**
 * Controller class for the room view. Handles user interactions within the room where the user can
 * chat with customers and guess their profession.
 */
public class RoomController {

  @FXML private Rectangle defendantRect;
  @FXML private Rectangle humanRect;
  @FXML private Rectangle aiRect;
  @FXML private Text timerText;
  @FXML private Button exitButton;

  private static boolean isFirstTimeInit = true;

  /**
   * Initializes the room view. If it's the first time initialization, it will provide instructions
   * via text-to-speech.
   */
  @FXML
  public void initialize() {

    if (isFirstTimeInit) {

      TextToSpeech.speak("Evaluate whether the decision made by the AI was reasonable and ethical");
      isFirstTimeInit = false;
    }
    // Bind the text label to the global timer
    timerText.textProperty().bind(GlobalTimer.getInstance().timeTextProperty());

    // Start the timer if it hasn't already started
    GlobalTimer.getInstance().start(120);
  }

  /**
   * Handles the key pressed event.
   *
   * @param event the key event
   */
  @FXML
  public void onKeyPressed(KeyEvent event) {
    System.out.println("Key " + event.getCode() + " pressed");
  }

  /**
   * Handles the key released event.
   *
   * @param event the key event
   */
  @FXML
  public void onKeyReleased(KeyEvent event) {
    System.out.println("Key " + event.getCode() + " released");
  }

  /**
   * Handles mouse clicks on the defendant rectangle.
   *
   * @param event the mouse event triggered by clicking the rectangle
   * @throws IOException if there is an I/O error
   */
  @FXML
  private void defendantClicked(MouseEvent event) throws IOException {
    App.setRoot("defendantflashback");
  }

  /**
   * Handles mouse clicks on the human rectangle.
   *
   * @param event the mouse event triggered by clicking the rectangle
   * @throws IOException if there is an I/O error
   */
  @FXML
  private void humanClicked(MouseEvent event) throws IOException {
    App.setRoot("humanwitnessflashback");
  }

  /**
   * Handles mouse clicks on the AI rectangle.
   *
   * @param event the mouse event triggered by clicking the rectangle
   * @throws IOException if there is an I/O error
   */
  @FXML
  private void aiClicked(MouseEvent event) throws IOException {
    App.setRoot("aiwitnessflashback");
  }

  @FXML
  private void exit(MouseEvent event) throws IOException {
    GlobalTimer.getInstance().stop();
  }
}
