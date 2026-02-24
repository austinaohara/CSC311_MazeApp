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
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.scene.Group;
import javafx.scene.image.Image;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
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

    private final StackPane playerNode = new StackPane();

    private Circle bluePlayerGraphic;
    private ImageView robotGraphic;
    private Group carGraphic;

    private final ComboBox<String> avatarDropdown = new ComboBox<>();
    private final Button selectMazeButton = new Button("Select Maze");
    private final Button randomMazeButton = new Button("Random Maze");
    private final TextField rowsField = new TextField();
    private final TextField colsField = new TextField();
    private final Button autocompleteButton = new Button("Autocomplete");
    private final DoubleProperty playerRow = new SimpleDoubleProperty();
    private final DoubleProperty playerCol = new SimpleDoubleProperty();
    private final Label statusLabel = new Label("Use Arrow Keys or WASD. N=new maze, P=save image.");
    private boolean moveAnimating;

    @Override
    public void start(Stage stage) {
        controller.generateNewMaze(DEFAULT_ROWS, DEFAULT_COLS);

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(8));
        root.setTop(buildNavigationBar());

        initializeAvatars();

        centerPane.getChildren().setAll(mazeImageView, playerNode);
        centerPane.setMinSize(0, 0);
        centerPane.setFocusTraversable(true);
        centerPane.setOnMouseClicked(event -> centerPane.requestFocus());
        root.setCenter(centerPane);
        root.setBottom(statusLabel);

        mazeImageView.setPreserveRatio(false);
        mazeImageView.setSmooth(true);
        mazeImageView.fitWidthProperty().bind(centerPane.widthProperty());
        mazeImageView.fitHeightProperty().bind(centerPane.heightProperty());

        playerNode.setMouseTransparent(true);
        playerNode.setManaged(false);

        centerPane.widthProperty().addListener((obs, oldVal, newVal) -> updatePlayerNode());
        centerPane.heightProperty().addListener((obs, oldVal, newVal) -> updatePlayerNode());
        playerRow.addListener((obs, oldVal, newVal) -> updatePlayerNode());
        playerCol.addListener((obs, oldVal, newVal) -> updatePlayerNode());

        Scene scene = new Scene(root);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            KeyCode code = event.getCode();
            if (moveAnimating) {
                return;
            }

            if (code == KeyCode.N) {
                generateMazeFromInputs();
                event.consume();
                return;
            }

            if (code == KeyCode.P) {
                saveSnapshot();
                event.consume();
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
                if (avatarDropdown.getValue().equals("Car")) {
                    updateCarHeading(direction);
                }
                animatePlayerTo(controller.getPlayer().getRow(), controller.getPlayer().getCol(), oldRow, oldCol);
            }
            event.consume();
        });

        refreshBoard();
        syncPlayerToController();
        stage.setTitle("Maze Application");
        stage.setScene(scene);
        stage.setResizable(true);
        stage.sizeToScene();
        stage.show();
    }

    private void initializeAvatars() {
        // Player
        bluePlayerGraphic = new Circle(8, javafx.scene.paint.Color.rgb(
                PLAYER_COLOR.getRed(), PLAYER_COLOR.getGreen(), PLAYER_COLOR.getBlue()
        ));

        // Robot
        try {
            Image robotImg = new Image(getClass().getResourceAsStream("/images/robot.png"));
            robotGraphic = new ImageView(robotImg);
            robotGraphic.setFitWidth(16);
            robotGraphic.setPreserveRatio(true);
        } catch (Exception e) {
            System.out.println("Could not load robot.png. Make sure it's in src/main/resources/images/");
            robotGraphic = new ImageView();
        }

        // Car
        carGraphic = new Group();
        Rectangle body = new Rectangle(20, 10, javafx.scene.paint.Color.CRIMSON);
        body.setY(8);
        Polygon roof = new Polygon();
        roof.getPoints().addAll(4.0, 8.0, 8.0, 0.0, 16.0, 0.0, 20.0, 8.0);
        roof.setFill(javafx.scene.paint.Color.DARKRED);
        Circle frontWheel = new Circle(16, 18, 4, javafx.scene.paint.Color.BLACK);
        Circle backWheel = new Circle(4, 18, 4, javafx.scene.paint.Color.BLACK);
        carGraphic.getChildren().addAll(roof, body, frontWheel, backWheel);

        playerNode.getChildren().add(bluePlayerGraphic);
    }

    private void updateCarHeading(MazeCell.Direction direction) {
        switch (direction) {
            case RIGHT -> carGraphic.setRotate(0);
            case DOWN -> carGraphic.setRotate(90);
            case LEFT -> carGraphic.setRotate(180);
            case UP -> carGraphic.setRotate(270);
        }
    }

    private ToolBar buildNavigationBar() {
        avatarDropdown.getItems().addAll("Blue Player", "Robot", "Car");
        avatarDropdown.setValue("Blue Player");
        avatarDropdown.setPrefWidth(140);

        avatarDropdown.setOnAction(e -> {
            playerNode.getChildren().clear();
            String selection = avatarDropdown.getValue();
            if ("Robot".equals(selection)) {
                playerNode.getChildren().add(robotGraphic);
            } else if ("Car".equals(selection)) {
                playerNode.getChildren().add(carGraphic);
            } else {
                playerNode.getChildren().add(bluePlayerGraphic);
            }
        });

        rowsField.setPromptText("Rows");
        rowsField.setText(String.valueOf(DEFAULT_ROWS));
        rowsField.setPrefColumnCount(4);
        colsField.setPromptText("Cols");
        colsField.setText(String.valueOf(DEFAULT_COLS));
        colsField.setPrefColumnCount(4);
        randomMazeButton.setOnAction(e -> generateMazeFromInputs());

        return new ToolBar(
                new Label("Avatar:"),
                avatarDropdown,
                new Separator(),
                selectMazeButton,
                randomMazeButton,
                new Separator(),
                new Label("Rows:"),
                rowsField,
                new Label("Cols:"),
                colsField,
                new Separator(),
                autocompleteButton
        );
    }

    private void generateMazeFromInputs() {
        int rows;
        int cols;
        try {
            rows = Integer.parseInt(rowsField.getText().trim());
            cols = Integer.parseInt(colsField.getText().trim());
            if (rows <= 0 || cols <= 0) {
                statusLabel.setText("Rows and columns must be positive integers.");
                return;
            }
        } catch (NumberFormatException ex) {
            statusLabel.setText("Invalid row/column values.");
            return;
        }

        controller.generateNewMaze(rows, cols);
        statusLabel.setText("Generated random maze: " + rows + " x " + cols + ".");
        refreshBoard();
        syncPlayerToController();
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

        playerNode.setPrefSize(tileWidth, tileHeight);
        playerNode.setLayoutX(playerCol.get() * tileWidth);
        playerNode.setLayoutY(playerRow.get() * tileHeight);

        if (bluePlayerGraphic != null) {
            bluePlayerGraphic.setRadius(radius);
        }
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
