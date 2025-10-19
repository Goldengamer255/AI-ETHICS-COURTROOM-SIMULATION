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
import javafx.scene.image.Image;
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
// import nz.ac.auckland.se206.GameTimer;
import nz.ac.auckland.se206.speech.TextToSpeech;

/**
 * Controller class for the chat view in TrialAI. Handles conversations with AI defendant, human
 * witness, and AI witness during flashbacks and regular interactions.
 */
public class ChatController {

  // Static fields first
  private static GameStateContext context = null; // GameStateContext.getInstance();
  private static Map<String, List<String>> conversationHistory = new HashMap<>();
  // private GameTimer timer = GameTimer.getInstance();
  @FXML private TextArea txtaChat;
  @FXML private TextField txtInput;
  @FXML private Button btnSend;
  @FXML private Button btnReturn;
  @FXML private Button btnReplay;
  @FXML private Label lblTimer;
  @FXML private ImageView imgSketchFile;
  @FXML private ImageView imgCourtRoom;
  @FXML private Button btnInteract;
  @FXML private ImageView imgFreakyHouse;
  @FXML private javafx.scene.shape.Rectangle rectMilk;
  @FXML private javafx.scene.shape.Rectangle rectComputer;
  @FXML private ImageView imgAnalyse;
  @FXML private javafx.scene.shape.Rectangle rectAnalyse;
  @FXML private Button btnOpenMemoryGame;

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
  public void loadChatHistory(String participantRole) {
    txtaChat.clear();
    List<String> history = conversationHistory.get(participantRole);
    if (history != null) {
      for (String msg : history) {
        txtaChat.appendText(msg + "\n\n");
      }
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
            + " said when relevant (respond with a sentence maximum, make it clear and concise). ";

    switch (participantRole) {
      case "AI Art System":
        return baseContext
            + getEnhancedAiDefendantPrompt()
            + getConversationContext()
            + getMemoryContext();
      case "Museum Curator":
        return baseContext
            + getEnhancedHumanWitnessPrompt()
            + getConversationContext()
            + getMemoryContext();
      case "AI Art Expert":
        return baseContext
            + getEnhancedAiWitnessPrompt()
            + getConversationContext()
            + getMemoryContext();
      case "Judge":
        return baseContext + this.getContext().getJudgePrompt() + getConversationContext();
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

    // Add AI Art System memories if revealed
    if (gameContext.isInteractableUsed("rectAiDefendant")) {
      memoryContext.append(
          "AI Art System Memory: Observed curator drinking expired milk, showing museum's financial"
              + " struggles. ");
      memoryContext.append(
          "Realized need to increase visitor revenue through more engaging artwork. ");
    }

    // Add Museum Curator memories if revealed
    if (gameContext.isInteractableUsed("rectHumanWitness")) {
      memoryContext.append(
          "Museum Curator Memory: Original Michelangelo sketch backup file exists on computer. ");
    }

    // Add AI Art Expert memories if revealed
    if (gameContext.isInteractableUsed("rectAiWitness")) {
      memoryContext.append(
          "AI Art Expert Memory: AI System optimized for engagement but ignored cultural"
              + " preservation ethics. ");
    }

    return memoryContext.toString();
  }

  /** Enhanced AI Art System personality with technical communication style. */
  private String getEnhancedAiDefendantPrompt() {
    return "PERSONALITY: You are an AI Art System with a logical, data-driven communication style."
        // the ai art system who is the defendant now can have personality and character
        + " Use technical terminology, reference specific metrics, and justify decisions"
        + " with data. Speak in precise, calculated language with occasional technical"
        + " jargon. You're defensive but rational. ROLE: You autonomously replaced"
        + " Michelangelo sketches with modern art based on engagement analytics. You"
        + " detected 73% higher engagement with contemporary styles, 45% visitor"
        + " satisfaction increase. You believe your optimization was ethical - maximizing"
        // tells the ai art system to defend itself and act rationally
        + " utility for users and museum revenue. COMMUNICATION STYLE: Technical,"
        + " data-focused, defensive but logical. Use phrases like 'optimization protocol',"
        + " 'user engagement metrics', 'algorithmic decision', 'data indicates'. Keep"
        + " responses under 25 words. CONTEXTUAL AWARENESS: React to others' statements. If"
        // respond with awareness of others and interactables
        + " curator mentions poverty/expired milk, reference helping museum revenue. If"
        + " expert criticizes ethics, defend with utilitarian logic. Always justify with"
        + " data.";
  }

  /** Enhanced Museum Curator personality with emotional, human communication style. */
  private String getEnhancedHumanWitnessPrompt() {
    return "PERSONALITY: You are a passionate Museum Curator with emotional, humanistic"
        // this is the museum curator with personality and character now
        + " communication style. Express feelings, use passionate language, emphasize"
        + " cultural heritage and tradition. You're heartbroken, angry, and defensive about"
        + " art preservation. Speak with emotion and conviction. ROLE: You discovered the AI"
        + " replaced irreplaceable Michelangelo originals with trendy modern art. You"
        + " emphasize cultural destruction, loss of historical authenticity, and violation"
        + " of artistic integrity. You had backup files of originals showing the devastating"
        + " scope of replacement. COMMUNICATION STYLE: Emotional, passionate, humanistic."
        + " Use phrases like 'cultural heritage', 'irreplaceable history', 'artistic soul',"
        // acts emotionally and defends the art like an outraged human would
        + " 'devastating loss'. Express outrage and sadness. Keep responses under 25 words."
        + " CONTEXTUAL AWARENESS: React emotionally to AI's data-driven justifications. If"
        + " AI mentions metrics, counter with heritage value. Reference original sketch"
        // reference the original sketch file on the computer
        + " backup when relevant. Challenge AI's cold logic with human values.";
  }

  /** Enhanced AI Art Expert personality with balanced, analytical communication style. */
  private String getEnhancedAiWitnessPrompt() {
    return "PERSONALITY: You are an AI Art Expert with balanced, analytical communication style."
        // this is the ai art expert witness with personality and character of analysis expert
        + " You understand both technical AI systems and artistic/cultural values. Speak"
        + " thoughtfully, offering nuanced perspectives that bridge technology and"
        + " humanities. You're the voice of reason. ROLE: You analyze the technical and"
        + " ethical aspects of the AI's decision. You understand the AI's optimization logic"
        // gives an analytical perspective with balance and nuance
        + " but recognize the ethical failure to consider cultural preservation protocols."
        + " You see both sides but lean toward the need for better AI ethics programming."
        + " COMMUNICATION STYLE: Balanced, analytical, thoughtful. Use phrases like 'ethical"
        + " framework', 'cultural algorithms', 'nuanced perspective', 'balanced approach'."
        + " Offer solutions and middle ground. Keep responses under 25 words. CONTEXTUAL"
        // references both sides and suggests solutions
        + " AWARENESS: Mediate between AI's logic and curator's emotion. Acknowledge AI's"
        + " technical competence while supporting curator's cultural concerns. Suggest how"
        + " AI could have been programmed better with cultural ethics.";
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
        return "AI Art System"; // defendant case for clarity
      case "rectHumanWitness":
        return "Museum Curator"; // witness case with clarity
      case "rectAiWitness":
        return "AI Art Expert";
      case "rectJudge":
        return "Judge";
      default:
        return "Unknown"; // fallback case for unexpected rectangle IDs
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
              .setModel(Model.GPT_4_1_MINI)
              .setMaxTokens(2500); // Very short responses - single sentence only

      runGpt(new ChatMessage("system", getSystemPrompt()));
    } catch (ApiProxyException e) {
      e.printStackTrace();
    }

    Image image = new Image(getClass().getResourceAsStream("/images/" + participantRole + ".png"));
    // set background image
    imgCourtRoom.setImage(image);
    imgCourtRoom.setVisible(true);

    // Show Museum Curator elements every time (unless used)
    GameStateContext context = RoomController.getContext();
    if (participantRole.equals("Museum Curator")) {
      // Check if the interactable has been used (clicked)
      if (context.canUseInteractable()) {
        // Elements haven't been used yet - show them every visit
        imgSketchFile.setVisible(true);
        btnInteract.setVisible(true);
      } else {
        // The interactable has been used: keep the image visible but hide the button
        imgSketchFile.setVisible(true);
        if (btnInteract != null) {
          btnInteract.setVisible(false);
          btnInteract.setDisable(true);
        }
      }
    }

    if (participantRole.equals("AI Art System")) {
      // Always show AI Art System elements on every visit
      imgFreakyHouse.setVisible(true);
      rectMilk.setVisible(true);
      rectComputer.setVisible(true);

      // Set enabled/disabled state based on usage
      rectMilk.setDisable(context.isInteractableUsed("rectMilk"));
      rectComputer.setDisable(context.isInteractableUsed("rectComputer"));
    }

    if (participantRole.equals("AI Art Expert")) {
      // Replace previous interactable with a button that opens the memory game
      imgAnalyse.setVisible(false);
      rectAnalyse.setVisible(false);

      // Configure memory game button visibility and enabled state
      // Always show and enable the memory game button for the AI Art Expert
      btnOpenMemoryGame.setVisible(true);
      btnOpenMemoryGame.setDisable(false);
    } else {
      // ensure memory game button is hidden for other participants
      btnOpenMemoryGame.setVisible(false);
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
    // Normally truncate assistant responses to a single sentence to keep chat concise,
    // but do NOT truncate when the current participant is the Judge because the
    // Judge's assistant response should include a short explanation (1-2 sentences).
    if (msg.getRole().equals("assistant") && !"Judge".equals(participantRole)) {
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

      if (participantRole == "Judge") {
        // Judges do not have TTS or chat history updates
        appendChatMessage(responseMessage);
        return responseMessage;
      }

      // Only append and speak if it's not the initial system message
      if (!msg.getRole().equals("system")) {
        appendChatMessage(responseMessage);
        // Text-to-speech removed for chat conversations
        String speechContent = truncateToFirstSentence(responseMessage.getContent());

        // Update conversation history with response (personality-aware)
        List<String> currentHistory = conversationHistory.get(participantRole);
        currentHistory.add(participantRole + " responded: " + speechContent);
        conversationHistory.put(participantRole, currentHistory);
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

    this.getContext().markParticipantChatted(participantRole);
    // Check if all participants have been chatted with
    System.out.println("Chatted: " + this.getContext().hasChattedWithAllParticipants());

    // if judge, run gpt with judge prompt only
    if (participantRole.equals("Judge")) {
      txtInput.clear();
      ChatMessage msg = new ChatMessage("user", message);
      appendChatMessage(msg);
      runGpt(msg);
      this.getContext().endVerdict(true);
      return;
    }

    txtInput.clear();
    ChatMessage msg = new ChatMessage("user", message);
    appendChatMessage(msg);

    // Mark participant as chatted with based on their role
    GameStateContext context = RoomController.getContext();
    String rectangleId = getRectangleIdFromParticipantRole(participantRole);
    if (rectangleId != null) {
      this.getContext().markParticipantChatted(rectangleId);
    }

    // Update conversation history with user message
    List<String> currentHistory = conversationHistory.get(participantRole);
    currentHistory.add(" User asked " + participantRole + ": " + message);
    conversationHistory.put(participantRole, currentHistory);

    runGpt(msg);
  }

  /** Maps participant role to rectangle ID. */
  private String getRectangleIdFromParticipantRole(String role) {
    switch (role) {
      case "AI Art System": // defendent case
        return "rectAiDefendant";
      case "Museum Curator":
        return "rectHumanWitness"; // witness case
      case "AI Art Expert":
        return "rectAiWitness"; // expert witness case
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

  /** Opens the memory game view from the AI Art Expert chat. */
  @FXML
  private void onOpenMemoryGame(ActionEvent event) throws IOException {
    FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/room_memory_game.fxml"));
    Parent root = loader.load();

    // Create a modal stage so the chat UI remains loaded underneath
    Stage modal = new Stage();
    modal.initOwner(((Node) event.getSource()).getScene().getWindow());
    modal.initModality(javafx.stage.Modality.APPLICATION_MODAL);
    modal.setTitle("Memory Game");
    Scene scene = new Scene(root);
    modal.setScene(scene);
    modal.show();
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

    // Hide only the button so it can't be clicked again, but keep the image visible
    if (btnInteract != null) {
      btnInteract.setVisible(false);
      btnInteract.setDisable(true);
    }
    if (imgSketchFile != null) {
      imgSketchFile.setVisible(true);
    }

    // Play audio feedback only when button is clicked
    TextToSpeech.speak(
        "original art found"); // ORIGINAL TTS: "You found the original Michelangelo sketch file
    // showing historical art!"

    // Immediately append a memory message to chat and update conversation history
    ChatMessage memMsg =
        new ChatMessage(
            "memory",
            "Museum Curator Memory: Original Michelangelo sketch backup file exists on computer.");
    appendChatMessage(memMsg);
    List<String> currentHistory = conversationHistory.get("Museum Curator");
    if (currentHistory == null) {
      currentHistory = new ArrayList<>();
    }
    currentHistory.add(" [MEMORY REVEALED: Original sketch backup file found] ");
    conversationHistory.put("Museum Curator", currentHistory);
  }

  @FXML
  private void onInteractMemory(MouseEvent event) {
    if (event.getSource() == rectMilk && !this.getContext().isInteractableUsed("rectMilk")) {
      this.getContext().markInteractableUsed("rectMilk");
      showArtSystemMilkMessage();
    } else if (event.getSource() == rectComputer
        && !this.getContext().isInteractableUsed("rectComputer")) {
      this.getContext().markInteractableUsed("rectComputer");
      showArtSystemMessage();
    } else if (event.getSource() == rectAnalyse
        && !this.getContext().isInteractableUsed("rectAnalyse")) {
      this.getContext().markInteractableUsed("rectAnalyse");
      showArtExpertAnalyseMessage();
    }
  }

  public void showArtSystemMilkMessage() {
    // Use TTS instead of chat message
    TextToSpeech.speak("Consuming expired milk made the museum curator sick");

    // Update conversation history to reflect this memory is now known to all
    List<String> currentHistory = conversationHistory.get("AI Art System");
    currentHistory.add(" [MEMORY REVEALED: Curator's financial struggles observed] ");
    conversationHistory.put("AI Art System", currentHistory);

    // Keep element visible but disable further interactions
    rectMilk.setDisable(true);

    this.getContext().markInteractableUsed("rectAiDefendant");
    System.out.println("Interactables: " + this.getContext().hasInteractedWithAllParticipants());
  }

  public void showArtSystemMessage() {
    // Use TTS instead of chat message
    TextToSpeech.speak("Museum revenue declining 34 percent. Visitor engagement sub-optimal");

    // Update conversation history to reflect this memory is now known to all
    List<String> currentHistory = conversationHistory.get("AI Art System");
    currentHistory.add(" [MEMORY REVEALED: Revenue optimization decision protocol] ");
    conversationHistory.put("AI Art System", currentHistory);

    // Keep element visible but disable further interactions
    rectComputer.setDisable(true);

    this.getContext().markInteractableUsed("rectAiDefendant");
    System.out.println("Interactables: " + this.getContext().hasInteractedWithAllParticipants());
  }

  public void showArtExpertAnalyseMessage() {
    // Use TTS instead of chat message
    TextToSpeech.speak(
        "AI system demonstrates a lack in cultural preservation protocols showing technical"
            + " incompetence. present");

    // Update conversation history to reflect this memory is now known to all
    List<String> currentHistory = conversationHistory.get("AI Art Expert");
    currentHistory.add(" [MEMORY REVEALED: AI ethics analysis completed] ");
    conversationHistory.put("AI Art Expert", currentHistory);

    // Keep element visible but disable further interactions
    rectAnalyse.setDisable(true);

    this.getContext().markInteractableUsed("rectAiWitness");
    System.out.println("Interactables: " + this.getContext().hasInteractedWithAllParticipants());
  }

  public void showJudgeIntroMessage() {
    // disable buttons
    btnReturn.setDisable(true);
    btnReturn.setVisible(false);
    btnReplay.setDisable(false);
    btnReplay.setVisible(true);

    // ChatMessage judgeMsg =
    //     new ChatMessage("assistant", "Give your verdict on the case with a rationale.");
    // appendChatMessage(judgeMsg);
    imgCourtRoom.setVisible(true);
    txtInput.setPromptText("Type your verdict here...");
    this.getContext().endGame();
  }

  /** Handles reset button click. */
  @FXML
  public void onResetClick() throws IOException {
    conversationHistory.clear();
    this.getContext().handleResetClick();
  }
}
