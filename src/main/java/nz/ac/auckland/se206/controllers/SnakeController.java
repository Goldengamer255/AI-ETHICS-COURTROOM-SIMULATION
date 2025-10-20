package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javafx.animation.AnimationTimer;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.layout.AnchorPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;
import nz.ac.auckland.se206.GameStateContext;
import nz.ac.auckland.se206.GameTimer;

public class SnakeController {

  @FXML private AnchorPane root;
  @FXML private Canvas canvas;
  @FXML private Button btnStart;
  @FXML private Button btnReturn;
  @FXML private Label lblTimer;
  @FXML private Label lblStatus;

  // game constants
  private static final int TILE = 20;
  private static final int SPEED = 6;
  private static final int WIDTH = 400 / TILE;
  private static final int HEIGHT = 400 / TILE;
  private Dir direction = Dir.RIGHT;
  private boolean gameRunning = false;
  private boolean gameOver = false;
  private boolean win = false;

  private final List<Corner> snake = new ArrayList<>();
  private final Random random = new Random();
  private AnimationTimer timer;
  private GameTimer gameTimer = GameTimer.getInstance();
  private GameStateContext context = GameStateContext.getInstance();
  private int bugsCaught = 0;
  private Image bugImage = new Image(getClass().getResourceAsStream("/images/ladybug-icon.png"));

  enum Dir {
    LEFT,
    RIGHT,
    UP,
    DOWN
  }

  static class Bug {
    int x, y;
    Dir dir;

    Bug(int x, int y, Dir dir) {
      this.x = x;
      this.y = y;
      this.dir = dir;
    }
  }

  private final List<Bug> bugs = new ArrayList<>();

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
    if (gameRunning) {
      return;
    }
    gameRunning = true;
    lblStatus.setVisible(false);
    root.requestFocus();

    root.setOnKeyPressed(
        event -> {
          switch (event.getCode()) {
            case W:
              if (direction != Dir.DOWN) {
                direction = Dir.UP;
              }
              break;
            case S:
              if (direction != Dir.UP) {
                direction = Dir.DOWN;
              }
              break;
            case A:
              if (direction != Dir.RIGHT) {
                direction = Dir.LEFT;
              }
              break;
            case D:
              if (direction != Dir.LEFT) {
                direction = Dir.RIGHT;
              }
              break;
            default:
              break;
          }
        });

    timer.start();
  }

  private void resetGame(GraphicsContext gc) {
    direction = Dir.RIGHT;
    gameRunning = false;
    gameOver = false;
    win = false;
    snake.clear();
    for (int i = 0; i < 3; i++) {
      snake.add(new Corner(WIDTH / 2, HEIGHT / 2));
    }
    newBugs();
    drawStart(gc);
    setupAnimation(gc);
  }

  private void drawStart(GraphicsContext gc) {
    gc.setFill(Color.LIGHTGRAY);
    gc.fillRect(0, 0, WIDTH * TILE, HEIGHT * TILE);
    gc.setFill(Color.BLACK);
    gc.setFont(new Font(20));
    gc.fillText("Press START to begin \n Use WASD to move", 80, HEIGHT * TILE / 2);
  }

  private void onGameWon() {
    // Store a flag or directly trigger AI message
    context.setAiBugFound(true);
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
      case UP:
        snake.get(0).y--;
        break;
      case DOWN:
        snake.get(0).y++;
        break;
      case LEFT:
        snake.get(0).x--;
        break;
      case RIGHT:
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

    // check bug collisions
    for (Bug bug : bugs) {
      double dx = (snake.get(0).x - bug.x);
      double dy = (snake.get(0).y - bug.y);
      if (Math.abs(dx) < 1 && Math.abs(dy) < 1) {
        bugs.remove(bug);
        bugsCaught++;
        context.setBugCount(bugsCaught);
        if (bugs.isEmpty()) {
          context.setAiBugFound(true);
          context.setSnakeGameButtonDisabled(true);
          context.setAiSystemLogMessage(
              "YOU FOUND A BUG: \n"
                  + " [SYSTEM_LOG]: Bug detected in optimisation module — reveals AI's disregard"
                  + " for cultural preservation values.");
          gameOver = true;
          win = true;
          lblStatus.setTextFill(Color.GREEN);
          lblStatus.setText("You found all 3 bugs!");
          btnStart.setDisable(false);

          // 🔧 Trigger AI Art System message after winning
          onGameWon();
        }
        break;
      }
    }

    moveBugs();
    // draw
    gc.setFill(Color.WHITE);
    gc.fillRect(0, 0, WIDTH * TILE, HEIGHT * TILE);
    for (Bug bug : bugs) {
      if (random.nextBoolean()) {
        gc.drawImage(bugImage, (bug.x + 1) * TILE - 2, bug.y * TILE + 2, -(TILE - 4), TILE - 4);
      } else {
        gc.drawImage(bugImage, bug.x * TILE + 2, bug.y * TILE + 2, TILE - 4, TILE - 4);
      }
    }

    String[] letters = {"Y", "O", "U"};
    for (int i = 0; i < snake.size(); i++) {
      Corner c = snake.get(i);
      gc.setFill(Color.LIGHTGREEN);
      gc.fillRect(c.x * TILE, c.y * TILE, TILE, TILE);

      if (i < letters.length) {
        gc.setFill(Color.BLACK);
        gc.setFont(new Font(14));
        gc.fillText(letters[i], c.x * TILE + TILE / 3.0, c.y * TILE + TILE * 0.7);
      }
    }
  }

  private void newBugs() {
    bugs.clear();
    for (int i = 0; i < 3; i++) {
      bugs.add(
          new Bug(random.nextInt(WIDTH), random.nextInt(HEIGHT), Dir.values()[random.nextInt(4)]));
    }
  }

  private void moveBugs() {
    for (int s = 0; s < 1; s++) {
      for (Bug bug : bugs) {
        switch (bug.dir) {
          case UP:
            bug.y--;
            break;
          case DOWN:
            bug.y++;
            break;
          case LEFT:
            bug.x--;
            break;
          case RIGHT:
            bug.x++;
            break;
        }

        // bounce if bug hits snake body
        for (Corner part : snake) {
          if (bug.x == part.x && bug.y == part.y) {
            // reverse bug direction like hitting a wall
            switch (bug.dir) {
              case UP:
                bug.dir = Dir.DOWN;
                bug.y += 1;
                break;
              case DOWN:
                bug.dir = Dir.UP;
                bug.y -= 1;
                break;
              case LEFT:
                bug.dir = Dir.RIGHT;
                bug.x += 1;
                break;
              case RIGHT:
                bug.dir = Dir.LEFT;
                bug.x -= 1;
                break;
            }
            break;
          }
        }

        // bounce off walls
        if (bug.x <= 0 && bug.dir == Dir.LEFT) {
          bug.dir = Dir.RIGHT;
        }
        if (bug.x >= WIDTH - 1 && bug.dir == Dir.RIGHT) {
          bug.dir = Dir.LEFT;
        }
        if (bug.y <= 0 && bug.dir == Dir.UP) {
          bug.dir = Dir.DOWN;
        }
        if (bug.y >= HEIGHT - 1 && bug.dir == Dir.DOWN) {
          bug.dir = Dir.UP;
        }

        // occasionally change direction
        if (random.nextInt(10) == 0) {
          bug.dir = Dir.values()[random.nextInt(4)];
        }
      }
    }
  }

  @FXML
  private void onReturnClicked(ActionEvent event) {
    Stage stage = (Stage) btnReturn.getScene().getWindow();
    stage.close();
  }
}
