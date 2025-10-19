package nz.ac.auckland.se206.states;

import java.io.IOException;
import javafx.scene.Node;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import nz.ac.auckland.se206.App;
import nz.ac.auckland.se206.GameStateContext;
import nz.ac.auckland.se206.speech.TextToSpeech;

/**
 * The GameStarted state of the TrialAI game. Handles interactions during the investigation phase
 * where players can interact with participants and gather evidence.
 */
public class GameStarted implements GameState {

  private final GameStateContext context;
  // private JudgeHandler judgeHandler;
  public static boolean firstTimeInit = true;

  /** Constructs a new GameStarted state with the given game state context. */
  public GameStarted(GameStateContext context) {
    this.context = context;
    // this.judgeHandler = new JudgeHandler(context);
  }

  /** Handles participant interactions, showing flashbacks and transitioning to chat. */
  @Override
  public void handleRectangleClick(MouseEvent event, String rectangleId) throws IOException {
    if (context.isGameEnded()) {
      TextToSpeech.speak(
          "investigation over make verdict"); // ORIGINAL TTS: "The investigation phase is over.
      // Make your verdict!"
      return;
    }
    // Initialize flashbacks as not shown for all participants on first interaction
    if (firstTimeInit) {
      context.getFlashbackStates().put("rectAiDefendant", false);
      context.getFlashbackStates().put("rectHumanWitness", false);
      context.getFlashbackStates().put("rectAiWitness", false);
      firstTimeInit = false;
    }

    String participant = context.getParticipant(rectangleId);
    if (participant == null) {
      return; // Invalid participant
    }

    if (participant.equals("Judge")) {
      // judgeHandler.handleJudgeClick(event);
      if (!context.hasChattedWithAllParticipants()) {
        TextToSpeech.speak("Cannot talk to judge yet. Please speak to all participants first.");
        return;
      }
      App.openVerdictChat(event);
      return;
    }

    // Check if this is the first interaction (flashback needed)
    if (context.hasFlashbackBeenShown(rectangleId) == false) {

      App.openFirstRoom(event, rectangleId);
      context.markFlashbackShown(rectangleId);

    } else {
      // Already chatted before - go straight to chat
      String profession = getParticipantRole(rectangleId);
      Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
      App.openChat(profession, stage);
    }
  }

  /** Gets the role/profession for the chat system based on rectangle ID. */
  private String getParticipantRole(String rectangleId) {
    switch (rectangleId) { // Determine role based on rectangle ID to set chat context
      case "rectAiDefendant":
        return "AI Art System"; // defendant case for chat and flashback
      case "rectHumanWitness":
        return "Museum Curator"; // witness case for chat and flashback
      case "rectAiWitness":
        return "AI Art Expert"; // expert witness case
      case "rectJudge":
        return "Judge"; // judge case
      default:
        return "Unknown"; // fallback case
    }
  }

  /** Handles button clicks during the investigation phase. */
  @Override
  public void handleGuessClick() throws IOException {
    if (context.isGameEnded()) {
      TextToSpeech.speak(
          "Time up Make verdict"); // ORIGINAL TTS: "Time is up! Make your final verdict: Guilty or
      // Not Guilty?"
      context.setState(context.getGuessingState());
    } else {
      int timeRemaining = context.getTimeRemaining();
      int minutes = timeRemaining / 60;
      int seconds = timeRemaining % 60;
      TextToSpeech.speak(
          String.format("You have %d minutes and %d seconds remaining. ", minutes, seconds));
    }
  }

  /** Handles reset button click during the investigation phase. */
  @Override
  public void handleResetClick() throws IOException {
    context.handleResetClick();
    App.setRoot("room");
  }
}
