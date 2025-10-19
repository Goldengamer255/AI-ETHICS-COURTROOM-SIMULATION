package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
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
  private static Map<String, List<String>> conversationHistory = new HashMap<>();
  // private GameTimer timer = GameTimer.getInstance();

  // UI elements
  @FXML private ImageView imgBackground;
  @FXML private TextArea txtaChat;
  @FXML private TextField txtInput;
  @FXML private Button btnSend;
  @FXML private Button btnReturn;
  @FXML private Label lblTimer;
  // Interactable elements
  @FXML private Button btnInteract;
  @FXML private ImageView imgSketchFile;

  private ChatCompletionRequest chatCompletionRequest;

  private String participantRole;

  private GameStateContext getContext() {
    if (context == null) {
      context = GameStateContext.getInstance();
    }
    return context;
  }

  /** Initializes the chat view. */
  @FXML
  public void initialize() throws ApiProxyException {
    // Initialize conversation history if empty
    if (conversationHistory.isEmpty()) {
      conversationHistory.put("AI Art System", new ArrayList<>());
      conversationHistory.put("Museum Curator", new ArrayList<>());
      conversationHistory.put("AI Art Expert", new ArrayList<>());
    }

    // Update timer display every second
    Timeline timerUpdater =
        new Timeline(new KeyFrame(Duration.seconds(1), e -> updateTimerDisplay()));
    timerUpdater.setCycleCount(Timeline.INDEFINITE);
    timerUpdater.play();
  }

  /** Updates the timer display continuously. */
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

  /** loads chat history */
  public void loadChatHistory() {
    txtaChat.clear();
    List<String> history = conversationHistory.get("Museum Curator");
    if (history != null) {
      for (String msg : history) {
        txtaChat.appendText(msg + "\n\n");
      }
    }
  }

  /** Generates the system prompt based on the participant role. */
  private String getSystemPrompt() {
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
        return baseContext
            + "You are a participant in this AI ethics trial. Respond with only one sentence (max"
            + " 20 words).";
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

    // Add Museum Curator memories if revealed
    if (gameContext.isInteractableUsed("rectHumanWitness")) {
      memoryContext.append(
          "Museum Curator Memory: Original Michelangelo sketch backup file exists on computer. ");
    }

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
        + " backup when relevant. Challenge AI's cold logic with human values.";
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

    // Show Museum Curator elements every time (unless used)
    GameStateContext context = RoomController.getContext();
    if (participantRole.equals("Museum Curator")) {
      // Check if the interactable has been used (clicked)
      if (context.canUseInteractable()) {
        // Elements haven't been used yet - show them every visit
        imgSketchFile.setVisible(true);
        btnInteract.setVisible(true);
      } else {
        // Elements have been used - keep them hidden
        imgSketchFile.setVisible(false);
        btnInteract.setVisible(false);
      }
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
  private void onInteract(ActionEvent event) {
    GameStateContext context = RoomController.getContext();
    // Mark as used when button is clicked (for game logic)
    this.getContext().markInteractableUsed("rectHumanWitness");
    System.out.println("Interactables: " + this.getContext().hasInteractedWithAllParticipants());
    this.getContext().handleInteractableElement();
    // Hide the elements
    btnInteract.setVisible(false);
    imgSketchFile.setVisible(false);
    // Play audio feedback only when button is clicked
    TextToSpeech.speak(
        "original art found"); // ORIGINAL TTS: "You found the original Michelangelo sketch file
    // showing historical art!"
  }
}
