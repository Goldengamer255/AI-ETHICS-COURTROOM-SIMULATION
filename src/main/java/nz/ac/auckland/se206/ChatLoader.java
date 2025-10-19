package nz.ac.auckland.se206;

import java.io.IOException;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import nz.ac.auckland.se206.controllers.ChatController;

public class ChatLoader {

  public static Parent loadChatRoot(String participantRole) throws IOException {
    FXMLLoader loader = new FXMLLoader(ChatLoader.class.getResource("/fxml/chat.fxml"));
    Parent root = loader.load();

    ChatController chatController = loader.getController();
    chatController.setProfession(participantRole);

    // Optionally store controller for later use
    return root;
  }
}
