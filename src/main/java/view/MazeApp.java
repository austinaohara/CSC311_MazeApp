package view;

import controller.MazeController;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import javafx.application.Application;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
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
    private static final Path SNAPSHOT_PATH = Paths.get("src", "main", "resources", "images", "test.png");

    private final MazeController controller = new MazeController();
    private final ImageView mazeImageView = new ImageView();
    private final Label statusLabel = new Label("Use Arrow Keys or WASD. N=new maze, P=save image.");

    @Override
    public void start(Stage stage) {
        controller.generateNewMaze(DEFAULT_ROWS, DEFAULT_COLS);

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(8));
        StackPane centerPane = new StackPane(mazeImageView);
        centerPane.setMinSize(0, 0);
        root.setCenter(centerPane);
        root.setBottom(statusLabel);

        mazeImageView.setPreserveRatio(false);
        mazeImageView.setSmooth(true);
        mazeImageView.fitWidthProperty().bind(centerPane.widthProperty());
        mazeImageView.fitHeightProperty().bind(centerPane.heightProperty());

        Scene scene = getScene(root);

        refreshImage();
        stage.setTitle("Maze Application");
        stage.setScene(scene);
        stage.setResizable(true);
        stage.sizeToScene();
        stage.show();
    }

    private Scene getScene(BorderPane root) {
        Scene scene = new Scene(root);
        scene.setOnKeyPressed(event -> {
            KeyCode code = event.getCode();
            if (code == KeyCode.N) {
                controller.generateNewMaze(DEFAULT_ROWS, DEFAULT_COLS);
                statusLabel.setText("Generated new maze.");
                refreshImage();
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

            if (!controller.movePlayer(direction)) {
                statusLabel.setText("Blocked.");
            } else if (controller.isPlayerAtEnd()) {
                statusLabel.setText("Reached the end.");
            } else {
                statusLabel.setText("Moved " + direction.name().toLowerCase() + ".");
            }
            refreshImage();
        });
        return scene;
    }

    private void refreshImage() {
        BufferedImage image = controller.generateImageWithPlayer(
                PIXELS_PER_TILE,
                WALL_COLOR,
                PATH_COLOR,
                START_COLOR,
                END_COLOR,
                PLAYER_COLOR
        );
        mazeImageView.setImage(SwingFXUtils.toFXImage(image, null));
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
