package nz.ac.auckland.se206;

import java.io.IOException;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import nz.ac.auckland.se206.controllers.ChatController;

public class ChatLoader {
  /**
   * Loads the chat view for the specified participant role.
   *
   * @param stage the stage to set the scene on
   * @param participantRole the role of the participant (e.g., "Judge", "Defendant", etc.)
   * @throws IOException if loading the FXML fails
   */
  public static void loadChatRoot(Stage stage, String participantRole) throws IOException {
    FXMLLoader loader = new FXMLLoader(ChatLoader.class.getResource("/fxml/chat.fxml"));
    Parent root = loader.load();

    ChatController chatController = loader.getController();
    chatController.setProfession(participantRole);

    stage.setScene(new Scene(root));
    stage.show();
  }
}
