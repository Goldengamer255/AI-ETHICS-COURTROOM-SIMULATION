package nz.ac.auckland.se206.controllers;

import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;
import java.util.ResourceBundle;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;

public class MemoryGameController implements Initializable {
  ArrayList<String> possibleButtons =
      new ArrayList<>(
          Arrays.asList("btn1", "btn2", "btn3", "btn4", "btn5", "btn6", "btn7", "btn8", "btn9"));

  ArrayList<Button> buttons = new ArrayList<>();
  ArrayList<String> sequence = new ArrayList<>();

  int patternSequence = 0;

  Random random = new Random();

  int count = 0;
  int turn = 1;
  // whether the game is currently showing the sequence / running
  private boolean running = false;

  @FXML private Button btn1;

  @FXML private Button btn2;

  @FXML private Button btn3;

  @FXML private Button btn4;

  @FXML private Button btn5;

  @FXML private Button btn6;

  @FXML private Button btn7;

  @FXML private Button btn8;

  @FXML private Button btn9;

  @FXML private Text text;

  @FXML private Button btnStart;

  @FXML private Label lblTimer;

  private Timeline timerTimeline;

  @FXML private Button btnEnterSecondRoom;

  @Override
  public void initialize(URL url, ResourceBundle resourceBundle) {
    buttons.addAll(Arrays.asList(btn1, btn2, btn3, btn4, btn5, btn6, btn7, btn8, btn9));

    // start updating the shared game timer display
    timerTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> updateTimerDisplay()));
    timerTimeline.setCycleCount(Timeline.INDEFINITE);
    timerTimeline.play();
  }

  private void updateTimerDisplay() {
    int timeRemaining = nz.ac.auckland.se206.GameStateContext.getInstance().getTimeRemaining();
    int minutes = timeRemaining / 60;
    int seconds = timeRemaining % 60;
    if (lblTimer != null) {
      lblTimer.setText(String.format("Time Remaining: %02d:%02d", minutes, seconds));
      if (timeRemaining <= 30) {
        lblTimer.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
      } else if (timeRemaining <= 60) {
        lblTimer.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");
      }
    }
  }

  @FXML
  void buttonClicked(ActionEvent event) {
    // ignore clicks while sequence is being shown
    if (running) {
      return;
    }

    if (((Button) event.getSource()).getId().equals(sequence.get(count))) {
      // display score as 1-based (showing progress like 1,2,3...)
      text.setText("Correct! " + (count + 1));
      Button btn = buttons.get(getIndexOfButton(event));
      changeButtonColor(btn, "-fx-base: lightgreen");
      count++;
    } else {
      Button btn = buttons.get(getIndexOfButton(event));
      changeButtonColor(btn, "-fx-base: red");
      text.setText("Wrong! ");
      return;
    }

    if (count == turn) {
      // player has completed the current turn
      if (turn >= 5) {
        // player wins when turn reaches 5
        text.setText("The Ai Art System Has Malfunctioned leading to a lapse in judgement.");
        running = true; // prevent further input
        if (btnStart != null) {
          btnStart.setDisable(true);
        }
        return;
      }

      nextTurn();
    }
  }

  @FXML
  void start(ActionEvent event) {
    // start a new game only if not currently running
    if (running) {
      return;
    }

    sequence.clear();
    sequence.add(possibleButtons.get(random.nextInt(possibleButtons.size())));

    // reset counters
    count = 0;
    turn = 1;
    text.setText("");

    // mark as running and disable start
    running = true;
    if (btnStart != null) {
      btnStart.setDisable(true);
    }

    showSequence();
    System.out.println(sequence);
  }

  private void nextTurn() {
    count = 0;
    turn++;
    sequence.add(possibleButtons.get(random.nextInt(possibleButtons.size())));
    showSequence();
    System.out.println(sequence);
  }

  private int getIndexOfButton(ActionEvent event) {
    String buttonId = ((Button) event.getSource()).getId();
    // IDs are btn1..btn9, map to 0..8 for the buttons list
    return Integer.parseInt(buttonId.substring(buttonId.length() - 1)) - 1;
  }

  private int getIndexOfButton(String button) {
    // IDs are like "btn1".."btn9"; convert to zero-based index
    return Integer.parseInt(button.substring(button.length() - 1)) - 1;
  }

  private void showSequence() {
    PauseTransition pause = new PauseTransition(Duration.seconds(1));
    pause.setOnFinished(
        e -> {
          Timeline timeline =
              new Timeline(
                  new KeyFrame(
                      Duration.seconds(1),
                      event -> {
                        showNext();
                      }));
          timeline.setCycleCount(sequence.size());
          timeline.play();
        });
    pause.play();
  }

  private void showNext() {
    Button button = buttons.get(getIndexOfButton(sequence.get(patternSequence)));
    changeButtonColor(button, "-fx-base: gray");
    patternSequence++;

    if (patternSequence == turn) {
      patternSequence = 0;
      // finished showing sequence for this turn; allow player input
      running = false;
      // re-enable start so player can restart between turns if desired
      if (btnStart != null) {
        btnStart.setDisable(false);
      }
    }
  }

  private void changeButtonColor(Button button, String color) {
    button.setStyle(color);
    PauseTransition pause = new PauseTransition(Duration.seconds(0.5));
    pause.setOnFinished(
        e -> {
          button.setStyle(null);
        });
    pause.play();
  }

  @FXML
  void onReturnToAiExpert(ActionEvent event) {
    // Close the modal window so underlying chat UI remains unchanged
    // stop the timer updater
    if (timerTimeline != null) {
      timerTimeline.stop();
    }

    Stage stage = (Stage) btnEnterSecondRoom.getScene().getWindow();
    stage.close();
  }
}
