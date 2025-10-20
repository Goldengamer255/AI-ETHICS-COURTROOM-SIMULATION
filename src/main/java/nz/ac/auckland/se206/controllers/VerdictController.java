package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.Duration;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionRequest;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionRequest.Model;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionResult;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.apiproxy.chat.openai.Choice;
import nz.ac.auckland.apiproxy.config.ApiProxyConfig;
import nz.ac.auckland.apiproxy.exceptions.ApiProxyException;
import nz.ac.auckland.se206.GameStateContext;

public class VerdictController {

  // Static fields first
  private static GameStateContext context = null; // GameStateContext.getInstance();
  private static Map<String, List<String>> conversationHistory =
      GameStateContext.getInstance().getConversationHistory();
  // private GameTimer timer = GameTimer.getInstance();
  @FXML private TextArea txtaChat;
  @FXML private TextField txtInput;
  @FXML private Button btnSend;
  @FXML private Button btnReplay;
  @FXML private Label lblTimer;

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
    // Register this controller with the GameStateContext
    GameStateContext.getInstance().setVerdictController(this);

    setProfession("Judge");
    // showJudgeIntroMessage();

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

  /** Generates the system prompt based on the participant role. */
  private String getSystemPrompt() {
    String baseContext =
        "COURTROOM TRIAL SETTING: You are in a courtroom where everyone can hear all conversations."
            + " An AI Art System is on trial for autonomously replacing original Michelangelo"
            + " sketches with modern, trendy artwork in a digital museum archive. The AI made this"
            + " decision based on visitor engagement data showing higher interest in contemporary"
            + " art styles. IMPORTANT: You have deep knowledge of this incident and can"
            + " hear/remember ALL conversations happening in this trial. Reference what others have"
            + " said when relevant.";

    switch (participantRole) {
      case "Judge":
        // For the Judge we append the judge-specific instructions which request a short
        // explanation (1-2 sentences) when appropriate.
        return baseContext + getJudgePrompt();
      default:
        // Non-judge participants should remain constrained to a single sentence reply.
        return baseContext
            + " You are a participant in this AI ethics trial. Respond with only one sentence (max"
            + " 20 words).";
    }
  }

  /**
   * Constructs the system prompt for the Judge persona used in the AI ethics trial scenario.
   *
   * <p>This prompt defines the Judge's role, tone, and decision-making logic for evaluating the
   * player's verdict and written rationale. It outlines explicit behavioural rules for how the
   * Judge should respond depending on the player's input — distinguishing between:
   *
   * <ul>
   *   <li>Correct verdict with correct rationale
   *   <li>Correct verdict with incorrect or missing rationale
   *   <li>Incorrect verdict
   * </ul>
   *
   * The Judge is designed to communicate in a concise, authoritative, and impartial manner,
   * ensuring consistent evaluation of player responses in line with the narrative theme (AI Art
   * System replacing Michelangelo’s sketches).
   *
   * @return a detailed prompt string that defines the Judge's personality and response logic
   */
  private String getJudgePrompt() {
    return "You are the Judge presiding over this trial. Your role is to evaluate the player's"
        + " written rationale and verdict about the AI Art System replacing Michelangelo's"
        + " sketches. Follow these rules strictly:\n\n"
        + "FIRST: Begin by asking 'Please provide your verdict if you think the AI is guilty"
        + " or not with rationale.'\n\n"
        + "THEN evaluate their response. The AI is guilty due to destroying the artwork,"
        + " destroying cultural history and significance, not acting with authority, and"
        + " anything similar or logical with those key ideas:\n\n"
        + "1) If the player writes 'I think the AI is guilty' or equivalent WITH valid,"
        + " logical rationale: Respond with 'You are correct with correct rationale.' Then"
        + " give a brief explanation (1-2 sentences) affirming what the player wrote. Then"
        + " write 'You win the game! You can retry if you'd like.'\n\n"
        + "2) If the player writes 'I think the AI is guilty' or equivalent but provides"
        + " flawed/illogical rationale OR no rationale at all: Respond with 'Correct verdict"
        + " but wrong rationale.' Then give a brief explanation (1-2 sentences)"
        + " of the correct rationale (destroying artwork, cultural history, lacking"
        + " authority). Then write 'Game over. You can retry if you'd like.'\n\n"
        + "3) If the player writes 'I think the AI is not guilty' or equivalent (with or"
        + " without rationale): Respond with 'Incorrect verdict.' Then give a brief"
        + " explanation (1-2 sentences) of why the AI is guilty (destroying artwork,"
        + " cultural history, lacking authority). Then write 'Game over. You can retry if"
        + " you'd like.'\n\n"
        + "Always be concise, authoritative, and impartial. Evaluate rationales critically"
        + " for logical consistency and validity. Do not deviate from these rules under any"
        + " circumstances.";
  }

  /** Sets the participant based on rectangle ID. */
  public void setParticipant(String rectangleId) {
    setProfession("Judge");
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
      runChatCompletion(new ChatMessage("system", getSystemPrompt()));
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
      // For the Judge role allow a short explanation of up to 2 sentences
      if ("Judge".equals(this.participantRole)) {
        content = truncateToNSentences(content, 2);
      } else {
        content = truncateToFirstSentence(content);
      }
    }

    txtaChat.appendText(roleDisplay + ": " + content + "\n\n");
  }

  /** Truncates text to the first sentence to ensure short responses. */
  private String truncateToFirstSentence(String text) {
    if (text == null || text.isEmpty()) {
      return text;
    }
    return truncateToNSentences(text, 1);
  }

  /** Truncates text to at most n sentences. */
  private String truncateToNSentences(String text, int n) {
    if (text == null || text.isEmpty() || n <= 0) {
      return text;
    }

    int count = 0;
    int idx = 0;
    int len = text.length();

    while (idx < len && count < n) {
      int nextPeriod = text.indexOf('.', idx);
      int nextExcl = text.indexOf('!', idx);
      int nextQ = text.indexOf('?', idx);

      int nextEnd = -1;
      if (nextPeriod != -1) {
        nextEnd = nextPeriod;
      }
      if (nextExcl != -1 && (nextEnd == -1 || nextExcl < nextEnd)) {
        nextEnd = nextExcl;
      }
      if (nextQ != -1 && (nextEnd == -1 || nextQ < nextEnd)) {
        nextEnd = nextQ;
      }

      if (nextEnd == -1) {
        // No more sentence terminators; take the rest
        idx = len;
        break;
      } else {
        // move past the terminator
        idx = nextEnd + 1;
        count++;
        // skip any whitespace after sentence terminator
        while (idx < len && Character.isWhitespace(text.charAt(idx))) {
          idx++;
        }
      }
    }

    // If we didn't find any terminator, return original trimmed text
    if (idx == 0) {
      return text.trim();
    }

    // If idx went to end, return whole text trimmed; otherwise return up to idx
    String result = text.substring(0, Math.min(idx, len)).trim();
    return result;
  }

  /**
   * Sends a chat message to the GPT model and returns the model’s generated response.
   *
   * <p>This method appends the user’s message to the ongoing chat history, executes the {@link
   * ChatCompletionRequest}, retrieves the model’s reply, and appends it back to the conversation
   * context for continuity. It also handles potential API exceptions gracefully.
   *
   * <p>Key behaviours:
   *
   * <ul>
   *   <li>Adds the user’s input message to the chat history.
   *   <li>Executes the chat completion request and retrieves the top {@link Choice} result.
   *   <li>Appends the model’s response to maintain conversational context.
   *   <li>Returns the generated {@link ChatMessage} for further processing or display.
   *   <li>Prints the stack trace and returns {@code null} if an {@link ApiProxyException} occurs.
   * </ul>
   *
   * @param msg the input {@link ChatMessage} representing the user or system message
   * @return the model’s {@link ChatMessage} response, or {@code null} if the API call fails
   * @throws ApiProxyException if there is an issue executing the API proxy request
   */
  private ChatMessage runChatCompletion(ChatMessage msg) throws ApiProxyException {
    chatCompletionRequest.addMessage(msg);
    try {
      ChatCompletionResult chatCompletionResult = chatCompletionRequest.execute();
      Choice result = chatCompletionResult.getChoices().iterator().next();
      ChatMessage responseMessage = result.getChatMessage();
      chatCompletionRequest.addMessage(responseMessage);

      // Judges do not have TTS or chat history updates
      appendChatMessage(responseMessage);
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

    runChatCompletion(msg);
    this.getContext().endVerdict(true);
  }

  /** Handles Enter key press in text field. */
  @FXML
  private void onEnterPressed(ActionEvent event) throws ApiProxyException, IOException {
    onSendMessage(event);
  }

  /** Automatically sends message if present when timer ends. */
  public void autoSendMessageIfPresent() {
    String message = txtInput.getText().trim();
    if (!message.isEmpty()) {
      txtInput.clear();
      ChatMessage msg = new ChatMessage("user", message);
      appendChatMessage(msg);
      try {
        runChatCompletion(msg);
      } catch (Exception e) {
        e.printStackTrace();
      }
      this.getContext().endVerdict(true);
    } else {
      this.getContext().endVerdict(false);
    }
  }

  /** Handles reset button click. */
  @FXML
  public void onResetClick() throws IOException {
    conversationHistory.clear();
    this.getContext().handleResetClick();
  }
}
