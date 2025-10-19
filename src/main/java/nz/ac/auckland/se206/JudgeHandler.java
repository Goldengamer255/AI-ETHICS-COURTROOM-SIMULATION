package nz.ac.auckland.se206;

import java.io.IOException;
import javafx.scene.input.MouseEvent;
import nz.ac.auckland.se206.controllers.ChatController;
import nz.ac.auckland.se206.speech.TextToSpeech;

public class JudgeHandler {

  private final GameStateContext context;
  private final ChatController chatController;

  public JudgeHandler(GameStateContext context, ChatController chatController) {
    this.context = context;
    this.chatController = chatController;
  }

  public void handleJudgeClick(MouseEvent event) throws IOException {
    if (!context.hasChattedWithAllParticipants()) {
      System.out.println(
          "Debug: Tried to talk to judge before all participants "
              + context.hasChattedWithAllParticipants());
      TextToSpeech.speak("Cannot talk to judge yet. Please speak to all participants first.");
      return;
    }

    App.openChat(event, "Judge");
    chatController.showJudgeIntroMessage();
  }
}
