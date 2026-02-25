package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionRequest;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionRequest.Model;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionResult;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.apiproxy.chat.openai.Choice;
import nz.ac.auckland.apiproxy.config.ApiProxyConfig;
import nz.ac.auckland.apiproxy.exceptions.ApiProxyException;
import nz.ac.auckland.se206.App;
import nz.ac.auckland.se206.GameStateContext;
import nz.ac.auckland.se206.speech.TextToSpeech;

public class MuseumCuratorController {
  // Static fields first
  private static GameStateContext context = null; // GameStateContext.getInstance();
  private static Map<String, List<String>> conversationHistory =
      GameStateContext.getInstance().getConversationHistory();
  // private GameTimer timer = GameTimer.getInstance();

  // UI elements
  @FXML private ImageView imgBackground;
  @FXML private TextArea txtaChat;
  @FXML private TextField txtInput;
  @FXML private Button btnSend;
  @FXML private Button btnReturn;
  @FXML private Label lblTimer;
  // Interactable elements
  @FXML private ImageView imgSketchFile;
  @FXML private ImageView imgSketchFile2;
  @FXML private ImageView imgSketchFile3;
  @FXML private Rectangle btnInteract;

  private ChatCompletionRequest chatCompletionRequest;

  private String participantRole = "Museum Curator";

  private GameStateContext getContext() {
    if (context == null) {
      context = GameStateContext.getInstance();
    }
    return context;
  }

  /** Initializes the chat view. */
  @FXML
  public void initialize() throws ApiProxyException {

    setProfession("Museum Curator");

    // Auto-scroll chat area to bottom whenever text changes
    txtaChat
        .textProperty()
        .addListener(
            (obs, oldText, newText) -> {
              txtaChat.setScrollTop(Double.MAX_VALUE);
            });

    // Update timer display every second
    Timeline timerUpdater =
        new Timeline(new KeyFrame(Duration.seconds(1), e -> updateTimerDisplay()));
    timerUpdater.setCycleCount(Timeline.INDEFINITE);
    timerUpdater.play();
  }

  /**
   * Continuously updates the on-screen countdown timer display.
   *
   * <p>This method retrieves the remaining time (in seconds) from the shared {@link
   * GameStateContext}, converts it into minutes and seconds, and updates the {@code lblTimer} label
   * accordingly. The label text follows the format "Time Remaining: mm:ss" and dynamically changes
   * color based on how much time is left:
   *
   * <ul>
   *   <li>🔴 Red when ≤ 30 seconds remain — critical warning.
   *   <li>🟠 Orange when ≤ 60 seconds remain — approaching end.
   *   <li>⚪ Default (inherited style) otherwise.
   * </ul>
   *
   * <p>This function is typically called every second through a {@link Timeline} in {@code
   * initialize()}, ensuring real-time synchronization between the game timer and the UI. It
   * performs only lightweight operations (text and style updates) suitable for the JavaFX
   * application thread.
   */
  private void updateTimerDisplay() { // Start a new thread to update the timer
    int timeRemaining = this.getContext().getTimeRemaining();
    int minutes = timeRemaining / 60;
    int seconds = timeRemaining % 60;
    lblTimer.setText(String.format("Time Remaining: %02d:%02d", minutes, seconds));

    // Change color when time is low
    if (timeRemaining <= 30) {
      lblTimer.setStyle("-fx-text-fill: red; -fx-font-weight: bold;"); // Change to red when
      // under 30 seconds
    } else if (timeRemaining <= 60) {
      lblTimer.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;"); // Change to orange
      // when under 1 minute
    }
  }

  /** loads chat history. */
  public void loadChatHistory() {
    txtaChat.clear();
    List<String> history = conversationHistory.get("Museum Curator");
    if (history != null) {
      for (String msg : history) {
        txtaChat.appendText(msg + "\n\n");
      }
    }
    // Force auto-scroll once the UI finishes updating
    Platform.runLater(() -> txtaChat.setScrollTop(Double.MAX_VALUE));
  }

  /** Generates the system prompt based on the participant role. */
  private String getSystemPrompt() {
    GameStateContext context = RoomController.getContext();
    String baseContext =
        "COURTROOM TRIAL SETTING: You are in a courtroom where everyone can hear all conversations."
            + " An AI Art System is on trial for autonomously replacing original Michelangelo"
            + " sketches with modern, trendy artwork in a digital museum archive. The AI made this"
            + " decision based on visitor engagement data showing higher interest in contemporary"
            + " art styles. IMPORTANT: You have deep knowledge of this incident and can"
            + " hear/remember ALL conversations happening in this trial. Reference what others have"
            + " said when relevant (respond with a sentence maximum, make it clear and concise). ";

    switch (participantRole) {
      case "Museum Curator":
        return baseContext
            + getHumanWitnessPrompt()
            + getConversationContext()
            + getMemoryContext();
      default:
        return baseContext + "You are a participant in this AI ethics trial.";
    }
  }

  /** Gets the conversation context from ALL participants including current one. */
  private String getConversationContext() {
    StringBuilder context =
        new StringBuilder(
            "\n\nALL TRIAL CONVERSATIONS (everyone can hear everything):\n"); // the participants
    // can now hear
    // everything
    for (Map.Entry<String, List<String>> entry : conversationHistory.entrySet()) {
      if (!entry.getValue().isEmpty()) {
        context
            .append("=== ")
            .append(entry.getKey())
            .append(" conversations ===\n"); // added context header for clarity
        for (String message : entry.getValue()) {
          context.append(message).append("\n");
        }
        context.append("\n");
      }
    }
    context.append(
        "Remember: You are all in the same"
            + " courtroom and can hear all"
            + " conversations. Reference"
            + " and" // this is for for clarity so that they hear everything
            + " react to what others have said when relevant.");
    return context.toString();
  }

  /** Gets memory context that all participants are aware of. */
  private String getMemoryContext() {
    StringBuilder memoryContext = new StringBuilder("\n\nSHARED MEMORIES VISIBLE TO ALL:\n");

    GameStateContext gameContext = RoomController.getContext();

    return memoryContext.toString();
  }

  /** Enhanced Museum Curator personality with emotional, human communication style. */
  private String getHumanWitnessPrompt() {
    return "PERSONALITY: You are a passionate Museum Curator with emotional, humanistic"
        + " communication style. Express feelings, use passionate language, emphasize"
        + " cultural heritage and tradition. You're heartbroken, angry, and defensive about"
        + " art preservation. Speak with emotion and conviction. ROLE: You discovered the AI"
        + " replaced irreplaceable Michelangelo originals with trendy modern art. You"
        + " emphasize cultural destruction, loss of historical authenticity, and violation"
        + " of artistic integrity. You had backup files of originals showing the devastating"
        + " scope of replacement. COMMUNICATION STYLE: Emotional, passionate, humanistic."
        + " Use phrases like 'cultural heritage', 'irreplaceable history', 'artistic soul',"
        + " 'devastating loss'. Express outrage and sadness. Keep responses under 25 words."
        + " CONTEXTUAL AWARENESS: React emotionally to AI's data-driven justifications. If"
        + " AI mentions metrics, counter with heritage value. Reference original sketch"
        + " backup when relevant. Challenge AI's cold logic with human values. If the player"
        + " brings up the interactable element or original artwork or hidden artwork or"
        + " similar, express your relief at finding a backup of the original artwork which"
        + " has been saved.";
  }

  /** Sets the participant based on rectangle ID. */
  public void setParticipant(String rectangleId) {
    setProfession("Museum Curator");
  }

  /** Sets the participant role for the chat context. */
  public void setProfession(String participantRole) {
    // Initialize the chat completion request for ALL participants
    try {
      ApiProxyConfig config = ApiProxyConfig.readConfig();
      chatCompletionRequest =
          new ChatCompletionRequest(config)
              .setN(1)
              .setTemperature(0.3)
              .setTopP(0.8)
              .setModel(Model.GPT_4_1_MINI)
              .setMaxTokens(2500); // Very short responses - single sentence only

      runGpt(new ChatMessage("system", getSystemPrompt()));
    } catch (ApiProxyException e) {
      e.printStackTrace();
    }
  }

  /** Appends a chat message to the chat text area. */
  private void appendChatMessage(ChatMessage msg) {
    // adding memory display so that it won't be truncated
    String roleDisplay;
    switch (msg.getRole()) {
      case "assistant":
        roleDisplay = participantRole;
        break;
      case "memory":
        roleDisplay = "Memory";
        break;
      default:
        roleDisplay = "You";
        break;
    }
    String content = msg.getContent();

    // Truncate to first sentence if response is too long
    if (msg.getRole().equals("assistant")) {
      content = truncateToFirstSentence(content);
    }

    txtaChat.appendText(roleDisplay + ": " + content + "\n\n");
  }

  /** Truncates text to the first sentence to ensure short responses. */
  private String truncateToFirstSentence(String text) {
    if (text == null || text.isEmpty()) {
      return text;
    }

    // Find the first sentence ending
    int firstPeriod = text.indexOf('.');
    int firstExclamation = text.indexOf('!');
    int firstQuestion = text.indexOf('?');

    int firstSentenceEnd = text.length();
    if (firstPeriod != -1) {
      firstSentenceEnd = Math.min(firstSentenceEnd, firstPeriod + 1);
    }
    if (firstExclamation != -1) {
      firstSentenceEnd = Math.min(firstSentenceEnd, firstExclamation + 1);
    }
    if (firstQuestion != -1) {
      firstSentenceEnd = Math.min(firstSentenceEnd, firstQuestion + 1);
    }

    return text.substring(0, firstSentenceEnd).trim();
  }

  /** Runs the GPT model with a given chat message. */
  private ChatMessage runGpt(ChatMessage msg) throws ApiProxyException {
    chatCompletionRequest.addMessage(msg);
    try {
      ChatCompletionResult chatCompletionResult = chatCompletionRequest.execute();
      Choice result = chatCompletionResult.getChoices().iterator().next();
      ChatMessage responseMessage = result.getChatMessage();
      chatCompletionRequest.addMessage(responseMessage);

      // Only append and speak if it's not the initial system message
      if (!msg.getRole().equals("system")) {
        appendChatMessage(responseMessage);
        // Text-to-speech removed for chat conversations
        String speechContent = truncateToFirstSentence(responseMessage.getContent());

        // Update conversation history with response (personality-aware)
        List<String> currentHistory = conversationHistory.get("Museum Curator");
        currentHistory.add("Museum Curator responded: " + speechContent);
        conversationHistory.put("Museum Curator", currentHistory);
      }

      return responseMessage;
    } catch (ApiProxyException e) {
      e.printStackTrace();
      return null;
    }
  }

  /** Sends a message to the participant. */
  @FXML
  private void onSendMessage(ActionEvent event) throws ApiProxyException, IOException {
    String message = txtInput.getText().trim();
    if (message.isEmpty()) {
      return;
    }

    this.getContext().markParticipantChatted("Museum Curator");
    // Check if all participants have been chatted with
    System.out.println("Chatted: " + this.getContext().hasChattedWithAllParticipants());

    txtInput.clear();
    ChatMessage msg = new ChatMessage("user", message);
    appendChatMessage(msg);

    // Update conversation history with user message
    List<String> currentHistory = conversationHistory.get("Museum Curator");
    currentHistory.add(" User asked Museum Curator: " + message);
    conversationHistory.put("Museum Curator", currentHistory);

    runGpt(msg);
  }

  /** Returns to the courtroom view. */
  @FXML
  private void onGoBack(ActionEvent event) {
    try {
      System.out.println("DEBUG: onGoBack method called - attempting to return to main courtroom");

      // Use the same pattern as other navigation methods
      FXMLLoader loader = new FXMLLoader(App.class.getResource("/fxml/room.fxml"));
      Parent root = loader.load();

      Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
      Scene scene = new Scene(root);
      stage.setScene(scene);
      stage.show();

      System.out.println("DEBUG: Successfully returned to room using stage navigation");
    } catch (IOException e) {
      System.err.println("ERROR: Failed to return to room - " + e.getMessage());
      e.printStackTrace();
    }
  }

  /** Handles Enter key press in text field. */
  @FXML
  private void onEnterPressed(ActionEvent event) throws ApiProxyException, IOException {
    onSendMessage(event);
  }

  /** Handles interaction with the original sketch file. */
  @FXML
  private void onInteract(MouseEvent event) {
    GameStateContext context = RoomController.getContext();

    // Determine which ImageView was clicked. The rectangle overlaps one image so clicks
    // may report the rectangle as source; use scene coordinates to detect the underlying
    // image when needed.
    Object src = event.getSource();
    ImageView clickedImage = null;

    if (src instanceof ImageView) {
      clickedImage = (ImageView) src;
    } else {
      // Use scene coordinates and bounds to figure out which image (if any) was clicked.
      double sceneX = event.getSceneX();
      double sceneY = event.getSceneY();
      try {
        if (imgSketchFile != null
            && imgSketchFile
                .localToScene(imgSketchFile.getBoundsInLocal())
                .contains(sceneX, sceneY)) {
          clickedImage = imgSketchFile;
        } else if (imgSketchFile2 != null
            && imgSketchFile2
                .localToScene(imgSketchFile2.getBoundsInLocal())
                .contains(sceneX, sceneY)) {
          clickedImage = imgSketchFile2;
        } else if (imgSketchFile3 != null
            && imgSketchFile3
                .localToScene(imgSketchFile3.getBoundsInLocal())
                .contains(sceneX, sceneY)) {
          clickedImage = imgSketchFile3;
        }
      } catch (Exception e) {
        // In case layout not yet ready, fallback to no image
        clickedImage = null;
      }
    }

    // If the clicked image is already disabled, ignore the click
    if (clickedImage != null && clickedImage.isDisabled()) {
      return;
    }

    // Default: not the original
    boolean foundOriginal = false;
    if (clickedImage != null && clickedImage == imgSketchFile) {
      foundOriginal = true;
    }

    // Mark as used when interaction happens (for game logic)
    this.getContext().markInteractableUsed("rectHumanWitness");
    System.out.println("Interactables: " + this.getContext().hasInteractedWithAllParticipants());
    this.getContext().handleInteractableElement();
    // If an image was clicked, immediately disable the interact rectangle so it cannot
    // be clicked afterwards (requirement: once an image is clicked its rectangle cannot
    // be clicked again).
    if (clickedImage != null && btnInteract != null) {
      btnInteract.setDisable(true);
      btnInteract.setMouseTransparent(true);
      btnInteract.setOpacity(0.6);
    }

    if (foundOriginal) {
      // Disable all sketch images now that original is found so none are clickable
      if (imgSketchFile != null) {
        imgSketchFile.setDisable(true);
        imgSketchFile.setMouseTransparent(true);
      }
      if (imgSketchFile2 != null) {
        imgSketchFile2.setDisable(true);
        imgSketchFile2.setMouseTransparent(true);
      }
      if (imgSketchFile3 != null) {
        imgSketchFile3.setDisable(true);
        imgSketchFile3.setMouseTransparent(true);
      }

      // interact rectangle already disabled above when image clicked; ensure it's disabled
      if (btnInteract != null) {
        btnInteract.setDisable(true);
        btnInteract.setMouseTransparent(true);
      }

      // Display chat message that the original artwork was found (as Museum Curator)
      ChatMessage systemMsg =
          new ChatMessage("assistant", "Original historical artwork was found.");
      appendChatMessage(systemMsg);

      // Update conversation history to record this event
      List<String> currentHistory = conversationHistory.get("Museum Curator");
      currentHistory.add("Museum Curator responded: Original historical artwork was found.");
      conversationHistory.put("Museum Curator", currentHistory);

      // Play audio feedback for the correct choice only
      TextToSpeech.speak("Original artwork found");
    } else {
      // If wrong selection provide brief feedback in chat only (no TTS)
      txtaChat.appendText("System: That is not the original artwork. Try another file.\n\n");

      // Disable the clicked image so it can't be clicked again
      if (clickedImage != null) {
        clickedImage.setDisable(true);
        clickedImage.setMouseTransparent(true);
        clickedImage.setOpacity(0.6);
      }
    }
  }
}
