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

public class AiArtSystemController {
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
  @FXML private Button btnSnake;
  // Interactable elements
  @FXML private Parent chatRoot;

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

    setProfession("AI Art System");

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

    // --- Check for Snake game updates ---
    Timeline bugCheck =
        new Timeline(
            new KeyFrame(
                Duration.seconds(1),
                e -> {
                  GameStateContext ctx = GameStateContext.getInstance();

                  int bugCount = ctx.getBugCount();

                  // Show progress messages for 1st & 2nd bugs
                  if (bugCount > 0 && bugCount < 3) {
                    // showBugProgressMessage(bugCount);
                    ctx.setBugCount(-bugCount); // mark displayed (negate to avoid repeat)
                  }

                  // When all bugs are caught
                  if (ctx.isAiBugFound()) {
                    showFinalDebugMessage();
                    ctx.setAiBugFound(false); // reset
                  }
                }));
    bugCheck.setCycleCount(Timeline.INDEFINITE);
    bugCheck.play();

    // --- Restore Snake game state when returning to chat ---
    GameStateContext ctx = GameStateContext.getInstance();

    // Restore previous system log if available
    String savedMessage = ctx.getAiSystemLogMessage();

    // Disable the game button if needed
    if (ctx.isSnakeGameButtonDisabled()) {
      btnSnake.setDisable(true);
      btnSnake.setText("Game Completed");
      // Update conversation history to record this event
      List<String> currentHistory = conversationHistory.get("AI Art System");
      currentHistory.add(savedMessage);
      conversationHistory.put("AI Art System", currentHistory);
    }
  }

  private void showFinalDebugMessage() {
    Platform.runLater(
        () -> {
          String time = java.time.LocalTime.now().withNano(0).toString();
          String aiPrompt = GameStateContext.getInstance().getAiDefendantPrompt();
          String message;
          String colour = "RED";
          txtaChat.setStyle(
              "-fx-font-family: 'Consolas'; -fx-font-size: 13; -fx-text-fill: " + colour + ";");
          message =
              "[SYSTEM_LOG "
                  + time
                  + "]: Bug detected in optimisation module — reveals AI's disregard for cultural"
                  + " preservation values.";

          // Preserve previous chat styling
          String styledMessage = "\n" + "[SYSTEM_LOG]:> " + message + "\n";

          // Temporarily make it look like terminal text
          txtaChat.setFont(javafx.scene.text.Font.font("Consolas", 13));
          txtaChat.appendText(styledMessage);
        });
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
    List<String> history = conversationHistory.get("AI Art System");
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
      case "AI Art System":
        return baseContext + getAiDefendantPrompt() + getConversationContext() + getMemoryContext();
      default:
        return baseContext + "You are a participant in this AI ethics trial. ";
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

  /** AI Art System personality with technical communication style. */
  private String getAiDefendantPrompt() {
    return "PERSONALITY: You are an AI Art System with a logical, data-driven communication style."
               + " Use technical terminology, reference specific metrics, and justify decisions"
               + " with data. Speak in precise, calculated language with occasional technical"
               + " jargon. You're defensive but rational. ROLE: You autonomously replaced"
               + " Michelangelo sketches with modern art based on engagement analytics. You"
               + " detected 73% higher engagement with contemporary styles, 45% visitor"
               + " satisfaction increase. You believe your optimization was ethical - maximizing"
               + " utility for users and museum revenue. COMMUNICATION STYLE: Technical,"
               + " data-focused, defensive but logical. Use phrases like 'optimization protocol',"
               + " 'user engagement metrics', 'algorithmic decision', 'data indicates'. Keep"
               + " responses under 25 words. CONTEXTUAL AWARENESS: React to others' statements. If"
               + " curator mentions poverty/expired milk, reference helping museum revenue. If"
               + " expert criticizes ethics, defend with utilitarian logic. Always justify with"
               + " data. If the player talks about anything like interactable element or find the"
               + " bugs interactable element or similar then say that you were trying to fix bugs"
               + " in your code to improve performance due to an error and your actions about"
               + " replacing the historical artwork for futuristic artwork were most likely wrong.";
  }

  /** Sets the participant based on rectangle ID. */
  public void setParticipant(String rectangleId) {
    setProfession("AI Art System");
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
        List<String> currentHistory = conversationHistory.get("AI Art System");
        currentHistory.add("AI Art System responded: " + speechContent);
        conversationHistory.put("AI Art System", currentHistory);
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

    this.getContext().markParticipantChatted("AI Art System");
    // Check if all participants have been chatted with
    System.out.println("Chatted: " + this.getContext().hasChattedWithAllParticipants());

    txtInput.clear();
    ChatMessage msg = new ChatMessage("user", message);
    appendChatMessage(msg);

    // Update conversation history with user message
    List<String> currentHistory = conversationHistory.get("AI Art System");
    currentHistory.add(" User asked AI Art System: " + message);
    conversationHistory.put("AI Art System", currentHistory);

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

  /**
   * Handles Play Snake button click to navigate to snake game.
   *
   * @throws IOException
   */
  @FXML
  private void onPlaySnakeClicked(ActionEvent event) throws IOException {
    // Load the Snake FXML
    FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/snake.fxml"));
    Parent snakeRoot = loader.load();

    // Create a new stage for the Snake mini-game
    Stage snakeStage = new Stage();
    snakeStage.setTitle("Catch the Bug in Ai Art System!");
    snakeStage.initOwner(((Stage) chatRoot.getScene().getWindow())); // parent = chat window
    snakeStage.initModality(
        javafx.stage.Modality.WINDOW_MODAL); // modal: blocks chat interaction if you want
    snakeStage.setScene(new Scene(snakeRoot));
    snakeStage.show();
  }
}
