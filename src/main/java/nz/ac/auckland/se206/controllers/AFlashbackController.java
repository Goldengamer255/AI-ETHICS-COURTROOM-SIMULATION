package nz.ac.auckland.se206.controllers;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.text.Text;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionRequest;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionRequest.Model;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionResult;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.apiproxy.chat.openai.Choice;
import nz.ac.auckland.apiproxy.config.ApiProxyConfig;
import nz.ac.auckland.apiproxy.exceptions.ApiProxyException;
import nz.ac.auckland.se206.App;
import nz.ac.auckland.se206.GlobalTimer;
import nz.ac.auckland.se206.prompts.PromptEngineering;
import nz.ac.auckland.se206.speech.TextToSpeech;

public class AFlashbackController {
  @FXML private TextField inputText;
  @FXML private Button sendButton;
  @FXML private Button backButton;
  @FXML private TextArea outputText;
  @FXML private Text timerText;
  @FXML private Button interactButton;
  @FXML private Label interactLabel;

  // chat file
  private static final String CHAT_FILE = "a_flashback_chat.txt";

  private static boolean isFirstTimeInit = true;
  private ChatCompletionRequest chatCompletionRequest;

  /**
   * Initializes the chat view.
   *
   * @throws ApiProxyException if there is an error communicating with the API proxy
   */
  @FXML
  public void initialize() throws ApiProxyException {
    // Bind label to the global timer
    timerText.textProperty().bind(GlobalTimer.getInstance().timeTextProperty());

    if (isFirstTimeInit) {
      isFirstTimeInit = false;
      startChat();
    }
    // Load saved chat
    String history = loadChatHistory();
    if (!history.isEmpty()) {
      outputText.appendText(history);
    }

    // Register shutdown hook to delete the file when the app closes
    Runtime.getRuntime().addShutdownHook(new Thread(this::clearChatHistory));
  }

  /**
   * Sets the first prompt for the chat context and initializes the ChatCompletionRequest.
   *
   * @param none
   */
  public void startChat() {
    try {
      ApiProxyConfig config = ApiProxyConfig.readConfig();
      chatCompletionRequest =
          new ChatCompletionRequest(config)
              .setN(1)
              .setTemperature(0.2)
              .setTopP(0.5)
              .setModel(Model.GPT_4_1_MINI)
              .setMaxTokens(100);
      runGpt(new ChatMessage("system", PromptEngineering.getPrompt("aiwitness.txt")));
    } catch (ApiProxyException e) {
      e.printStackTrace();
    }
  }

  /**
   * Appends a chat message to the chat text area and also saves to a file
   *
   * @param msg the chat message to append
   */
  private void appendChatMessage(ChatMessage msg) {
    String formatted = msg.getRole() + ": " + msg.getContent() + "\n\n";
    outputText.appendText(formatted);
    // Save to file
    try (BufferedWriter writer = new BufferedWriter(new FileWriter(CHAT_FILE, true))) {
      writer.write(formatted);
    } catch (IOException e) {
      e.printStackTrace();
    }
  }

  /** Loads the chat history from file. */
  private String loadChatHistory() {
    try {
      if (Files.exists(Paths.get(CHAT_FILE))) {
        return new String(Files.readAllBytes(Paths.get(CHAT_FILE)));
      }
    } catch (IOException e) {
      e.printStackTrace();
    }
    return "";
  }

  /** Deletes the chat file when the app closes. */
  private void clearChatHistory() {
    try {
      Files.deleteIfExists(Paths.get(CHAT_FILE));
    } catch (IOException e) {
      e.printStackTrace();
    }
  }

  /**
   * Runs the GPT model with a given chat message.
   *
   * @param msg the chat message to process
   * @return the response chat message
   * @throws ApiProxyException if there is an error communicating with the API proxy
   */
  private ChatMessage runGpt(ChatMessage msg) throws ApiProxyException {
    chatCompletionRequest.addMessage(msg);
    try {
      ChatCompletionResult chatCompletionResult = chatCompletionRequest.execute();
      Choice result = chatCompletionResult.getChoices().iterator().next();
      chatCompletionRequest.addMessage(result.getChatMessage());
      appendChatMessage(result.getChatMessage());
      String speechText = result.getChatMessage().getContent();
      if (speechText != null && !speechText.isBlank()) {
        TextToSpeech.speak(speechText);
      }
      return result.getChatMessage();
    } catch (ApiProxyException e) {
      e.printStackTrace();
      return null;
    }
  }

  /**
   * Sends a message to the GPT model.
   *
   * @param event the action event triggered by the send button
   * @throws ApiProxyException if there is an error communicating with the API proxy
   * @throws IOException if there is an I/O error
   */
  @FXML
  private void onSendMessage(ActionEvent event) throws ApiProxyException, IOException {
    String message = inputText.getText().trim();
    if (message.isEmpty()) {
      return;
    }
    inputText.clear();
    ChatMessage msg = new ChatMessage("user", message);
    appendChatMessage(msg);
    runGpt(msg);
  }

  /** Handles the interaction button click event. */
  @FXML
  private void interactable() {
    interactLabel.setText(
        "Useful Information: The data from the traffic on the day shows that either route would"
            + " have taken approximately the same time.");
  }

  /**
   * Navigates back to the previous view.
   *
   * @param event the action event triggered by the go back button
   * @throws ApiProxyException if there is an error communicating with the API proxy
   * @throws IOException if there is an I/O error
   */
  @FXML
  private void onGoBack(ActionEvent event) throws ApiProxyException, IOException {
    App.setRoot("room");
  }
}
