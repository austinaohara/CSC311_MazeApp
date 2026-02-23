package view;

import controller.MazeController;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.util.Duration;
import model.MazeCell;

public class MazeApp extends Application {
    private static final int DEFAULT_ROWS = 12;
    private static final int DEFAULT_COLS = 12;
    private static final int PIXELS_PER_TILE = 24;
    private static final Color WALL_COLOR = new Color(50, 50, 50);
    private static final Color PATH_COLOR = new Color(248, 248, 248);
    private static final Color START_COLOR = new Color(46, 204, 113);
    private static final Color END_COLOR = new Color(231, 76, 60);
    private static final Color PLAYER_COLOR = new Color(52, 152, 219);
    private static final Duration MOVE_DURATION = Duration.millis(130);
    private static final Path SNAPSHOT_PATH = Paths.get("src", "main", "resources", "images", "test.png");

    private final MazeController controller = new MazeController();
    private final ImageView mazeImageView = new ImageView();
    private final StackPane centerPane = new StackPane();
    private final Circle playerNode = new Circle();
    private final DoubleProperty playerRow = new SimpleDoubleProperty();
    private final DoubleProperty playerCol = new SimpleDoubleProperty();
    private final Label statusLabel = new Label("Use Arrow Keys or WASD. N=new maze, P=save image.");
    private boolean moveAnimating;

    @Override
    public void start(Stage stage) {
        controller.generateNewMaze(DEFAULT_ROWS, DEFAULT_COLS);

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(8));
        centerPane.getChildren().setAll(mazeImageView, playerNode);
        centerPane.setMinSize(0, 0);
        root.setCenter(centerPane);
        root.setBottom(statusLabel);

        mazeImageView.setPreserveRatio(false);
        mazeImageView.setSmooth(true);
        mazeImageView.fitWidthProperty().bind(centerPane.widthProperty());
        mazeImageView.fitHeightProperty().bind(centerPane.heightProperty());
        playerNode.setFill(javafx.scene.paint.Color.rgb(
                PLAYER_COLOR.getRed(), PLAYER_COLOR.getGreen(), PLAYER_COLOR.getBlue()
        ));
        playerNode.setMouseTransparent(true);
        playerNode.setManaged(false);
        centerPane.widthProperty().addListener((obs, oldVal, newVal) -> updatePlayerNode());
        centerPane.heightProperty().addListener((obs, oldVal, newVal) -> updatePlayerNode());
        playerRow.addListener((obs, oldVal, newVal) -> updatePlayerNode());
        playerCol.addListener((obs, oldVal, newVal) -> updatePlayerNode());

        Scene scene = new Scene(root);
        scene.setOnKeyPressed(event -> {
            KeyCode code = event.getCode();
            if (moveAnimating) {
                return;
            }

            if (code == KeyCode.N) {
                controller.generateNewMaze(DEFAULT_ROWS, DEFAULT_COLS);
                statusLabel.setText("Generated new maze.");
                refreshBoard();
                syncPlayerToController();
                return;
            }

            if (code == KeyCode.P) {
                saveSnapshot();
                return;
            }

            MazeCell.Direction direction = keyToDirection(code);
            if (direction == null) {
                return;
            }

            double oldRow = playerRow.get();
            double oldCol = playerCol.get();
            if (!controller.movePlayer(direction)) {
                statusLabel.setText("Blocked.");
            } else if (controller.isPlayerAtEnd()) {
                statusLabel.setText("Reached the end.");
                animatePlayerTo(controller.getPlayer().getRow(), controller.getPlayer().getCol(), oldRow, oldCol);
            } else {
                statusLabel.setText("Moved " + direction.name().toLowerCase() + ".");
                animatePlayerTo(controller.getPlayer().getRow(), controller.getPlayer().getCol(), oldRow, oldCol);
            }
        });

        refreshBoard();
        syncPlayerToController();
        stage.setTitle("Maze Application");
        stage.setScene(scene);
        stage.setResizable(true);
        stage.sizeToScene();
        stage.show();
    }

    private void refreshBoard() {
        BufferedImage image = controller.getMaze().generateImage(
                PIXELS_PER_TILE,
                WALL_COLOR,
                PATH_COLOR,
                START_COLOR,
                END_COLOR
        );
        mazeImageView.setImage(SwingFXUtils.toFXImage(image, null));
        updatePlayerNode();
    }

    private void syncPlayerToController() {
        playerRow.set(controller.getPlayer().getRow());
        playerCol.set(controller.getPlayer().getCol());
    }

    private void animatePlayerTo(double targetRow, double targetCol, double oldRow, double oldCol) {
        playerRow.set(oldRow);
        playerCol.set(oldCol);
        moveAnimating = true;
        Timeline timeline = new Timeline(
                new KeyFrame(
                        MOVE_DURATION,
                        new KeyValue(playerRow, targetRow),
                        new KeyValue(playerCol, targetCol)
                )
        );
        timeline.setOnFinished(e -> moveAnimating = false);
        timeline.play();
    }

    private void updatePlayerNode() {
        if (controller.getMaze() == null || controller.getPlayer() == null) {
            return;
        }
        int panelRows = controller.getMaze().getPanelRows();
        int panelCols = controller.getMaze().getPanelCols();
        if (panelRows <= 0 || panelCols <= 0) {
            return;
        }

        double tileWidth = centerPane.getWidth() / panelCols;
        double tileHeight = centerPane.getHeight() / panelRows;
        double radius = Math.max(2.0, Math.min(tileWidth, tileHeight) * 0.35);

        playerNode.setCenterX(radius);
        playerNode.setCenterY(radius);
        playerNode.setRadius(radius);
        playerNode.setLayoutX((playerCol.get() + 0.5) * tileWidth - radius);
        playerNode.setLayoutY((playerRow.get() + 0.5) * tileHeight - radius);
    }

    private void saveSnapshot() {
        try {
            controller.saveImageWithPlayer(
                    SNAPSHOT_PATH,
                    PIXELS_PER_TILE,
                    WALL_COLOR,
                    PATH_COLOR,
                    START_COLOR,
                    END_COLOR,
                    PLAYER_COLOR
            );
            statusLabel.setText("Saved image: " + SNAPSHOT_PATH.toAbsolutePath());
        } catch (IOException e) {
            statusLabel.setText("Failed to save image: " + e.getMessage());
        }
    }

    private MazeCell.Direction keyToDirection(KeyCode code) {
        return switch (code) {
            case UP, W -> MazeCell.Direction.UP;
            case DOWN, S -> MazeCell.Direction.DOWN;
            case LEFT, A -> MazeCell.Direction.LEFT;
            case RIGHT, D -> MazeCell.Direction.RIGHT;
            default -> null;
        };
    }
}
