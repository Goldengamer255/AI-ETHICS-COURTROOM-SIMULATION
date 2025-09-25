package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import java.util.HashMap;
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
import javafx.scene.input.MouseEvent;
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
import nz.ac.auckland.se206.GameTimer;
import nz.ac.auckland.se206.speech.TextToSpeech;

/**
 * Controller class for the chat view in TrialAI. Handles conversations with AI defendant, human
 * witness, and AI witness during flashbacks and regular interactions.
 */
public class ChatController {

  // getting shared game state context
  private static GameStateContext context = GameStateContext.getInstance();
  private GameTimer timer = GameTimer.getInstance();

  private static Map<String, String> conversationHistory = new HashMap<>();
  @FXML private TextArea txtaChat;
  @FXML private TextField txtInput;
  @FXML private Button btnSend;
  @FXML private Label lblTimer;
  @FXML private ImageView imgSketchFile;
  @FXML private ImageView imgCourtRoom;
  @FXML private Button btnInteract;
  @FXML private ImageView imgFreakyHouse;
  @FXML private javafx.scene.shape.Rectangle rectMilk;
  @FXML private javafx.scene.shape.Rectangle rectPC;
  @FXML private ImageView imgAnalyse;
  @FXML private javafx.scene.shape.Rectangle rectAnalyse;

  private ChatCompletionRequest chatCompletionRequest;

  private String participantRole;

  /** Initializes the chat view. */
  @FXML
  public void initialize() throws ApiProxyException {
    // Initialize conversation history if empty
    if (conversationHistory.isEmpty()) {
      conversationHistory.put("AI Art System", "");
      conversationHistory.put("Museum Curator", "");
      conversationHistory.put("AI Art Expert", "");
      conversationHistory.put("Judge", "");
    }

    // Update timer display every second
    Timeline timerUpdater =
        new Timeline(new KeyFrame(Duration.seconds(1), e -> updateTimerDisplay()));
    timerUpdater.setCycleCount(Timeline.INDEFINITE);
    timerUpdater.play();
  }

  /** Updates the timer display continuously. */
  private void updateTimerDisplay() { // Start a new thread to update the timer
    int timeRemaining = context.getTimeRemaining(); // Get time remaining from context
    int minutes = timeRemaining / 60;
    int seconds = timeRemaining % 60;
    lblTimer.setText(
        String.format("Time Remaining: %02d:%02d", minutes, seconds)); // Update timer label

    // Change color when time is low
    if (timeRemaining <= 30) {
      lblTimer.setStyle("-fx-text-fill: red; -fx-font-weight: bold;"); // Change to red when
      // under 30 seconds
    } else if (timeRemaining <= 60) {
      lblTimer.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;"); // Change to orange
      // when under 1 minute
    }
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
            + " said when relevant. RESPOND WITH ONLY ONE SHORT SENTENCE (maximum 20 words). ";

    switch (participantRole) {
      case "AI Art System":
        return baseContext + context.getAiDefendantPrompt() + getConversationContext();
      case "Museum Curator":
        return baseContext + context.getHumanWitnessPrompt() + getConversationContext();
      case "AI Art Expert":
        return baseContext + context.getAiWitnessPrompt() + getConversationContext();
      case "Judge":
        return baseContext + context.getJudgePrompt() + getConversationContext();
      default:
        return baseContext
            + "You are a participant in this AI ethics trial. Respond with only one sentence (max"
            + " 20 words).";
    }
  }

  /** Gets the conversation context from ALL participants including current one. */
  private String getConversationContext() {
    StringBuilder context =
        new StringBuilder("\n\nALL TRIAL CONVERSATIONS (everyone can hear everything):\n");
    for (Map.Entry<String, String> entry : conversationHistory.entrySet()) {
      if (!entry.getValue().isEmpty()) {
        context.append("=== ").append(entry.getKey()).append(" conversations ===\n");
        context.append(entry.getValue()).append("\n\n");
      }
    }
    context.append(
        "Remember: You are all in the same courtroom and can hear all conversations. Reference and"
            + " react to what others have said when relevant.");
    return context.toString();
  }

  /** Sets the participant based on rectangle ID. */
  public void setParticipant(String rectangleId) {
    String participantRole = getParticipantRole(rectangleId);
    setProfession(participantRole);
  }

  /** Gets the role/profession for the chat system based on rectangle ID. */
  private String getParticipantRole(String rectangleId) {
    switch (rectangleId) {
      case "rectAiDefendant":
        return "AI Art System";
      case "rectHumanWitness":
        return "Museum Curator";
      case "rectAiWitness":
        return "AI Art Expert";
      default:
        return "Unknown";
    }
  }

  /** Sets the participant role for the chat context. */
  public void setProfession(String participantRole) {
    this.participantRole = participantRole;

    // Initialize the chat completion request for ALL participants
    try {
      ApiProxyConfig config = ApiProxyConfig.readConfig();
      chatCompletionRequest =
          new ChatCompletionRequest(config)
              .setN(1)
              .setTemperature(0.3)
              .setTopP(0.8)
              .setModel(Model.GPT_4o_MINI)
              .setMaxTokens(1000); // Very short responses - single sentence only

      runGpt(new ChatMessage("system", getSystemPrompt()));
    } catch (ApiProxyException e) {
      e.printStackTrace();
    }

    // Show interactable elements only the first time visiting Museum Curator
    GameStateContext context = RoomController.getContext();
    if (participantRole.equals("Museum Curator") && context.shouldShowInteractable()) {
      // First time visiting Museum Curator after flashback - show the elements
      imgSketchFile.setVisible(true);
      btnInteract.setVisible(true);

      // Mark as shown so they won't appear again (even if not clicked)
      context.markInteractableShown();
    }

    if (participantRole.equals("AI Art System")) {
      // Second time visiting AI Art System - show the elements
      if (context.hasMemoryBeenShown("rectAiDefendant")) {
        // Only show if not already shown
        imgFreakyHouse.setVisible(true);
        rectMilk.setVisible(true);
        rectPC.setVisible(true);
        rectMilk.setDisable(false);
        rectPC.setDisable(false);

        context.markInteractableShown();
      } else {
        context.markMemoryShown("rectAiDefendant");
      }
    }

    if (participantRole.equals("AI Art Expert")) {
      // Second time visiting AI Art Expert - show the elements
      if (context.hasMemoryBeenShown("rectAiWitness")) {
        // Only show if not already shown
        imgAnalyse.setVisible(true);
        rectAnalyse.setVisible(true);
        rectAnalyse.setDisable(false);

        context.markInteractableShown();
      } else {
        context.markMemoryShown("rectAiWitness");
      }
    }

    // Show background image for judge
    if (participantRole.equals("Judge")) {
      imgCourtRoom.setVisible(true);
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
    if (firstPeriod != -1) firstSentenceEnd = Math.min(firstSentenceEnd, firstPeriod + 1);
    if (firstExclamation != -1) firstSentenceEnd = Math.min(firstSentenceEnd, firstExclamation + 1);
    if (firstQuestion != -1) firstSentenceEnd = Math.min(firstSentenceEnd, firstQuestion + 1);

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

        // Update conversation history with response
        String currentHistory = conversationHistory.get(participantRole);
        conversationHistory.put(
            participantRole,
            currentHistory + " " + participantRole + " responded: " + speechContent);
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

    txtInput.clear();
    ChatMessage msg = new ChatMessage("user", message);
    appendChatMessage(msg);

    // Mark participant as chatted with based on their role
    GameStateContext context = RoomController.getContext();
    String rectangleId = getRectangleIdFromParticipantRole(participantRole);
    if (rectangleId != null) {
      context.markParticipantChatted(rectangleId);
    }

    // Update conversation history with user message
    String currentHistory = conversationHistory.get(participantRole);
    conversationHistory.put(participantRole, currentHistory + " User asked: " + message);

    runGpt(msg);
  }

  /** Maps participant role to rectangle ID. */
  private String getRectangleIdFromParticipantRole(String role) {
    switch (role) {
      case "AI Art System":
        return "rectAiDefendant";
      case "Museum Curator":
        return "rectHumanWitness";
      case "AI Art Expert":
        return "rectAiWitness";
      default:
        return null;
    }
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
    context.handleInteractableElement();
    // Hide the elements
    btnInteract.setVisible(false);
    imgSketchFile.setVisible(false);
    // Play audio feedback only when button is clicked
    TextToSpeech.speak(
        "original art found"); // ORIGINAL TTS: "You found the original Michelangelo sketch file
    // showing historical art!"
  }

  @FXML
  private void onInteractMemory(MouseEvent event) {
    if (event.getSource() == rectMilk && !context.isInteractableUsed("rectMilk")) {
      showAIArtSystemMilkMessage();
    } else if (event.getSource() == rectPC && !context.isInteractableUsed("rectPC")) {
      showAIArtSystemPCMessage();
    } else if (event.getSource() == rectAnalyse && !context.isInteractableUsed("rectAnalyse")) {
      showAIArtExpertAnalyseMessage();
    }
    // Mark as used for game logic
    context.markInteractableUsed("" + ((javafx.scene.shape.Rectangle) event.getSource()).getId());
  }

  public void showAIArtSystemMilkMessage() {
    ChatMessage milkMsg =
        new ChatMessage(
            "memory",
            "Oh no! The milk is expired. But why is the Museum curator still dringking it?");
    appendChatMessage(milkMsg);
    rectMilk.setDisable(true);
    rectMilk.setVisible(false);
  }

  public void showAIArtSystemPCMessage() {
    ChatMessage pcMsg =
        new ChatMessage(
            "memory",
            "Museum curator is poor! I need to get more visiters to the museum to increase"
                + " revenue.");
    appendChatMessage(pcMsg);
    rectPC.setDisable(true);
    rectPC.setVisible(false);
  }

  public void showAIArtExpertAnalyseMessage() {
    ChatMessage analyseMsg =
        new ChatMessage(
            "memory",
            "The AI Art System is optimizing for visitor engagement, but neglecting cultural"
                + " preservation ethics.");
    appendChatMessage(analyseMsg);
    rectAnalyse.setDisable(true);
    rectAnalyse.setVisible(false);
  }

  public void showJudgeIntroMessage() {
    ChatMessage judgeMsg =
        new ChatMessage("assistant", "Now make your verdict, and type your rational");
    appendChatMessage(judgeMsg);
    imgCourtRoom.setVisible(true);
    context.endGame();
  }
}
