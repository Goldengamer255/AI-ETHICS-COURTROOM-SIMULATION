package nz.ac.auckland.se206.states;

import java.io.IOException;
import javafx.scene.input.MouseEvent;
import nz.ac.auckland.se206.App;
import nz.ac.auckland.se206.GameStateContext;
import nz.ac.auckland.se206.JudgeHandler;
import nz.ac.auckland.se206.controllers.ChatController;
import nz.ac.auckland.se206.speech.TextToSpeech;

/**
 * The Guessing (Verdict) state of the TrialAI game. Handles the logic for when the player is making
 * their final verdict about the AI defendant's ethical accountability.
 */
public class Guessing implements GameState {

  private final GameStateContext context;
  private JudgeHandler judgeHandler;

  /** Constructs a new Guessing state with the given game state context. */
  public Guessing(GameStateContext context, ChatController chatController) {
    this.context = context;
    this.judgeHandler = new JudgeHandler(context, chatController);
  }

  /**
   * Handles participant clicks during verdict phase - participants can still be clicked but no new
   * flashbacks or interactions are allowed.
   */
  @Override
  public void handleRectangleClick(MouseEvent event, String rectangleId) throws IOException {
    String participant = context.getParticipant(rectangleId);
    if (participant != null) {
      TextToSpeech.speak(
          "investigation over make verdict"); // ORIGINAL TTS: "The investigation phase is over. You
      // must now decide: Is the " + participant + " acting
      // ethically? Click Guilty or Not Guilty to make your
      // verdict."
      if (participant.equals("Judge")) {
        judgeHandler.handleJudgeClick(event);
      }
    } else {
      TextToSpeech.speak(
          "time up"); // ORIGINAL TTS: ""Time is up! Make your final verdict: Guilty or Not Guilty?"
    }
  }

  /** Handles verdict decision during the guessing phase. */
  @Override
  public void handleGuessClick() throws IOException {
    if (!context.hasChattedWithAllParticipants()) {
      TextToSpeech.speak(
          "question all people first"); // ORIGINAL TTS: "You must question all three participants
      // before making a verdict! Continue investigating."
    } else {
      TextToSpeech.speak(
          "make verdict"); // ORIGINAL TTS: "Make your final verdict now! Click either the GUILTY or
      // NOT GUILTY button. "
    }
  }

  /** Handles reset button click during the guessing phase. */
  @Override
  public void handleResetClick() throws IOException {
    context.handleResetClick();
    App.setRoot("room");
  }
}
