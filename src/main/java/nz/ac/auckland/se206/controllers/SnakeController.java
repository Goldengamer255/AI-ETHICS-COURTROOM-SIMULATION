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

  /**
   * Handles the "Start" button click event to begin the game loop.
   *
   * <p>If the game is not already running, this method:
   *
   * <ul>
   *   <li>Sets the game state to active.
   *   <li>Hides the status label from the screen.
   *   <li>Registers keyboard input handlers for player movement using the WASD keys.
   *   <li>Prevents illegal direction reversals (e.g., moving directly from UP to DOWN).
   *   <li>Starts the game timer to trigger regular updates of the game state.
   * </ul>
   *
   * This method ensures that the game begins only once per session and properly configures input
   * handling for real-time gameplay.
   */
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

  /**
   * Resets the game state and prepares a new session.
   *
   * <p>This method reinitialises all key gameplay variables to their default states:
   *
   * <ul>
   *   <li>Sets the initial snake direction to {@code RIGHT}.
   *   <li>Clears previous game flags ({@code gameRunning}, {@code gameOver}, {@code win}).
   *   <li>Resets the snake to its starting length and centred position.
   *   <li>Generates a new set of bugs (food items).
   *   <li>Redraws the start screen and reinitialises the animation timer.
   * </ul>
   *
   * It effectively restarts the game so the player can begin a new round after a win or loss.
   *
   * @param gc the {@link GraphicsContext} used for drawing the initial game state
   */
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

  /**
   * Draws the initial start screen for the game.
   *
   * <p>This method clears the canvas and displays a simple message prompting the player to start
   * the game and showing the movement controls. It fills the background with a light gray colour,
   * sets the text style, and renders the text at the centre area of the screen.
   *
   * @param gc the GraphicsContext used for drawing onto the canvas
   */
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

  /**
   * Sets up the main game animation loop using an {@link AnimationTimer}.
   *
   * <p>This method creates a timer that repeatedly calls the {@code tick(GraphicsContext)} method
   * at a fixed rate defined by {@code SPEED}, ensuring smooth and consistent game updates. The
   * timer only runs when the game is active ({@code gameRunning == true}) and controls the pacing
   * of gameplay by comparing the current system time with the last tick time.
   *
   * <p>Key behaviours:
   *
   * <ul>
   *   <li>Initialises {@code lastTick} on the first frame to synchronise timing.
   *   <li>Invokes {@code tick(gc)} once every {@code 1_000_000_000 / SPEED} nanoseconds.
   *   <li>Pauses automatically when the game is not running.
   * </ul>
   *
   * @param gc the {@link GraphicsContext} used for rendering the game frame
   */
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

  /**
   * Executes a single frame update (or "tick") of the Snake mini-game.
   *
   * <p>This method is repeatedly called by the {@link AnimationTimer} to update game logic and
   * redraw the scene. It manages the snake’s movement, boundary and collision checks, win/lose
   * conditions, and triggers UI and narrative responses accordingly.
   *
   * <p>Key behaviours:
   *
   * <ul>
   *   <li><b>Game Over Handling:</b> Displays a status message, changes the button to “PLAY AGAIN”,
   *       and reloads the FXML scene to reset the game.
   *   <li><b>Movement:</b> Updates the snake’s position based on the current direction.
   *   <li><b>Boundary Check:</b> Ends the game if the snake moves outside the grid.
   *   <li><b>Bug Collision:</b> Detects when the snake eats a bug, updates the count, and triggers
   *       win conditions when all bugs are collected.
   *   <li><b>Integration:</b> Communicates with {@code GameStateContext} to unlock subsequent AI
   *       narrative actions (e.g., AI Art System message on win).
   *   <li><b>Rendering:</b> Clears the canvas, redraws bugs and snake segments, and adds letter
   *       overlays for the snake body (“Y”, “O”, “U”).
   * </ul>
   *
   * @param gc the {@link GraphicsContext} used to render the current game frame
   */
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
