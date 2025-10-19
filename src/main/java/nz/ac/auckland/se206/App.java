package nz.ac.auckland.se206;

import java.io.IOException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import nz.ac.auckland.se206.controllers.ChatController;
import nz.ac.auckland.se206.controllers.RoomFirstController;

/**
 * This is the entry point of the TrialAI JavaFX application. TrialAI is an interactive AI
 * accountability simulation where players evaluate AI decision-making through simulated legal
 * proceedings.
 */
public class App extends Application {

  private static Scene scene;

  /**
   * The main method that launches the TrialAI application.
   *
   * @param args the command line arguments
   */
  public static void main(final String[] args) {
    launch();
  }

  /**
   * Sets the root of the scene to the specified FXML file.
   *
   * @param fxml the name of the FXML file (without extension)
   * @throws IOException if the FXML file is not found
   */
  public static void setRoot(String fxml) throws IOException {
    scene.setRoot(loadFxml(fxml));
  }

  /**
   * Loads the FXML file and returns the associated node.
   *
   * @param fxml the name of the FXML file (without extension)
   * @return the root node of the FXML file
   * @throws IOException if the FXML file is not found
   */
  private static Parent loadFxml(final String fxml) throws IOException {
    return new FXMLLoader(App.class.getResource("/fxml/" + fxml + ".fxml")).load();
  }

  /**
   * Opens the first room view for a participant.
   *
   * @param event the mouse event that triggered the method
   * @param rectangleId the ID of the participant rectangle
   * @throws IOException if the FXML file is not found
   */
  public static void openFirstRoom(MouseEvent event, String rectangleId)
      throws IOException { // this opens the first room view for the flashback
    String fxmlFile = getFirstRoomFxml(rectangleId);
    // loads the fxml for thee first room
    FXMLLoader loader = new FXMLLoader(App.class.getResource("/fxml/" + fxmlFile));
    Parent root = loader.load();

    RoomFirstController controller = loader.getController();
    controller.setParticipant(rectangleId); // sets the participant for the controller

    Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
    scene = new Scene(root); // creates a new scene for the first room
    stage.setScene(scene);
    stage.show();
  }

  /** Gets the appropriate first room FXML file for a participant. */
  private static String getFirstRoomFxml(String rectangleId) {
    switch (rectangleId) {
      case "rectAiDefendant":
        return "room_ai_defendant_first.fxml";
      case "rectHumanWitness":
        return "room_curator_first.fxml";
      case "rectAiWitness":
        return "room_expert_first.fxml";
      default:
        return "room_first.fxml"; // fallback
    }
  }

  /**
   * Opens the chat view for interaction with trial participants.
   *
   * @param event the mouse event that triggered the method
   * @param participantRole the role of the participant (AI Art System, Museum Curator, AI Art
   *     Expert)
   * @throws IOException if the FXML file is not found
   */
  public static void openChat(MouseEvent event, String participantRole) throws IOException {
    FXMLLoader loader = new FXMLLoader(App.class.getResource("/fxml/chat.fxml"));
    Parent root = loader.load();

    ChatController chatController = loader.getController();
    chatController.setProfession(participantRole);

    Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
    scene = new Scene(root);
    stage.setScene(scene);
    stage.show();

    // show message from judge if role is judge
    if (participantRole.equals("Judge")) {
      System.out.println("DEBUG - Now make your verdict, and type your rationale");
      chatController.showJudgeIntroMessage();
    } else {
      // load chat history
      chatController.loadChatHistory(participantRole);
    }
  }

  /**
   * Starts the TrialAI application with the courtroom scene.
   *
   * @param stage the primary stage of the application
   * @throws IOException if the room.fxml file is not found
   */
  @Override
  public void start(final Stage stage) throws IOException {
    Parent root = loadFxml("room");
    scene = new Scene(root);
    stage.setTitle("TrialAI - AI Ethics Simulation");
    stage.setScene(scene);
    stage.show();
    root.requestFocus();
    GameStateContext.getInstance().setStage(stage);
  }

  /** Restarts the application by closing and reopening the main stage. */
  public static void restartApp() {
    Stage primaryStage = (Stage) scene.getWindow();
    primaryStage.close();
    try {
      new App().start(new Stage());
    } catch (IOException e) {
      e.printStackTrace();
    }
  }
}
