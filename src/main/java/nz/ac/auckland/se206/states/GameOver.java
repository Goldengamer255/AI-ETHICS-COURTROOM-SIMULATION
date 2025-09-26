package nz.ac.auckland.se206.states;

import java.io.IOException;
import javafx.scene.input.MouseEvent;
import nz.ac.auckland.se206.App;
import nz.ac.auckland.se206.GameStateContext;
import nz.ac.auckland.se206.speech.TextToSpeech;

/**
 * The GameOver state of the TrialAI game. Handles interactions after the trial has concluded and a
 * verdict has been rendered.
 */
public class GameOver implements GameState {

  private final GameStateContext context;

  /** Constructs a new GameOver state with the given game state context. */
  public GameOver(GameStateContext context) {
    this.context = context;
  }

  /**
   * Handles clicks on participants after the game has ended. Provides information about each
   * participant's role in the concluded trial.
   */
  @Override
  public void handleRectangleClick(MouseEvent event, String rectangleId) throws IOException {
    String participant = context.getParticipant(rectangleId);
    if (participant == null) {
      return;
    }

    TextToSpeech.speak(
        "Trial concluded. "); // ORIGINAL TTS: "Trial concluded. " + participant and postTrialInfo
  }

  /** Handles button clicks after the game has ended. */
  @Override
  public void handleGuessClick() throws IOException {
    TextToSpeech.speak("ended"); // ORIGINAL TTS: "The TrialAI simulation has concluded."
  }

  /** Handles reset button click after the game has ended. */
  @Override
  public void handleResetClick() throws IOException {
    context.handleResetClick();
    App.setRoot("room");
  }
}
