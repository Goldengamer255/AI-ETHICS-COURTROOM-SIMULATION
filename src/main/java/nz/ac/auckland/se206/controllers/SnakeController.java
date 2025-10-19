package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javafx.animation.AnimationTimer;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;
import nz.ac.auckland.se206.GameTimer;

public class SnakeController {

  @FXML private AnchorPane root;
  @FXML private Canvas canvas;
  @FXML private Button btnStart;
  @FXML private Button btnReturn;
  @FXML private Label lblTimer;
  @FXML private Label lblInstruction;
  @FXML private Label lblStatus;

  // game constants
  private static final int WIDTH = 20, HEIGHT = 20, TILE = 20, SPEED = 6;
  private int foodX, foodY;
  private Dir direction = Dir.right;
  private boolean gameRunning = false;
  private boolean gameOver = false;
  private boolean win = false;

  private final List<Corner> snake = new ArrayList<>();
  private final Random rand = new Random();
  private AnimationTimer timer;
  private GameTimer gameTimer = GameTimer.getInstance();

  enum Dir {
    left,
    right,
    up,
    down
  }

  static class Corner {
    int x, y;

    Corner(int x, int y) {
      this.x = x;
      this.y = y;
    }
  }

  @FXML
  public void initialize() {
    lblStatus.setVisible(false);
    GraphicsContext gc = canvas.getGraphicsContext2D();
    resetGame(gc);

    // update timer display from global GameTimer
    Timeline timerDisplay =
        new Timeline(
            new KeyFrame(
                Duration.seconds(1),
                e -> {
                  int remaining = gameTimer.getTimeRemaining();
                  int minutes = remaining / 60;
                  int seconds = remaining % 60;
                  lblTimer.setText(String.format("Time Remaining: %02d:%02d", minutes, seconds));

                  // end Snake automatically if main timer hits 0
                  if (remaining <= 0 && gameRunning) {
                    gameOver = true;
                    win = false;
                  }
                }));
    timerDisplay.setCycleCount(Timeline.INDEFINITE);
    timerDisplay.play();
  }

  @FXML
  private void onStartClicked() {
    if (gameRunning) return;
    gameRunning = true;
    lblStatus.setVisible(false);
    root.requestFocus();

    root.setOnKeyPressed(
        event -> {
          switch (event.getCode()) {
            case W:
              if (direction != Dir.down) direction = Dir.up;
              break;
            case S:
              if (direction != Dir.up) direction = Dir.down;
              break;
            case A:
              if (direction != Dir.right) direction = Dir.left;
              break;
            case D:
              if (direction != Dir.left) direction = Dir.right;
              break;
            default:
              break;
          }
        });

    timer.start();
  }

  private void resetGame(GraphicsContext gc) {
    direction = Dir.right;
    gameRunning = false;
    gameOver = false;
    win = false;
    snake.clear();
    for (int i = 0; i < 3; i++) snake.add(new Corner(WIDTH / 2, HEIGHT / 2));
    newFood();
    drawStart(gc);
    setupAnimation(gc);
  }

  private void drawStart(GraphicsContext gc) {
    gc.setFill(Color.LIGHTGRAY);
    gc.fillRect(0, 0, WIDTH * TILE, HEIGHT * TILE);
    gc.setFill(Color.BLACK);
    gc.setFont(new Font(20));
    gc.fillText("Press START to begin", 80, HEIGHT * TILE / 2);
  }

  private void setupAnimation(GraphicsContext gc) {
    timer =
        new AnimationTimer() {
          long lastTick = 0;

          @Override
          public void handle(long now) {
            if (!gameRunning) return;
            if (lastTick == 0) {
              lastTick = now;
              tick(gc);
              return;
            }
            if (now - lastTick > 1_000_000_000 / SPEED) {
              lastTick = now;
              tick(gc);
            }
          }
        };
  }

  private void tick(GraphicsContext gc) {
    if (gameOver) {
      lblStatus.setVisible(true);
      lblStatus.setTextFill(win ? Color.GREEN : Color.RED);
      lblStatus.setText(win ? "You caught all the bugs!!" : "You hit the wall!");
      btnStart.setText("PLAY AGAIN");
      btnStart.setOnAction(
          e -> {
            try {
              // reload the whole FXML scene fresh
              FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/snake.fxml"));
              Parent newRoot = loader.load();

              Stage stage = (Stage) root.getScene().getWindow();
              stage.setScene(new Scene(newRoot));
              stage.show();
            } catch (IOException ex) {
              ex.printStackTrace();
            }
          });
      gameRunning = false;
      return;
    }

    // move snake
    for (int i = snake.size() - 1; i >= 1; i--) {
      snake.get(i).x = snake.get(i - 1).x;
      snake.get(i).y = snake.get(i - 1).y;
    }
    switch (direction) {
      case up:
        snake.get(0).y--;
        break;
      case down:
        snake.get(0).y++;
        break;
      case left:
        snake.get(0).x--;
        break;
      case right:
        snake.get(0).x++;
        break;
    }

    // check boundaries
    if (snake.get(0).x < 0
        || snake.get(0).x >= WIDTH
        || snake.get(0).y < 0
        || snake.get(0).y >= HEIGHT) {
      gameOver = true;
      win = false;
    }

    // check food
    if (snake.get(0).x == foodX && snake.get(0).y == foodY) {
      gameOver = true;
      win = true;
    }

    // draw
    gc.setFill(Color.WHITE);
    gc.fillRect(0, 0, WIDTH * TILE, HEIGHT * TILE);
    gc.setFill(Color.ORANGE);
    gc.fillOval(foodX * TILE, foodY * TILE, TILE, TILE);
    for (Corner c : snake) {
      gc.setFill(Color.LIGHTGREEN);
      gc.fillRect(c.x * TILE, c.y * TILE, TILE - 1, TILE - 1);
    }
  }

  private void newFood() {
    foodX = rand.nextInt(WIDTH);
    foodY = rand.nextInt(HEIGHT);
  }

  @FXML
  private void onReturnClicked() {
    try {
      Parent chatRoot = FXMLLoader.load(getClass().getResource("/fxml/chat.fxml"));
      Stage stage = (Stage) root.getScene().getWindow();
      stage.setScene(new Scene(chatRoot));
      stage.show();
    } catch (IOException e) {
      e.printStackTrace();
    }
  }
}
