import controller.MazeController;
import model.Maze;
import model.MazeCell;
import model.Player;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;

public final class MazeTestMain {
    private MazeTestMain() {
    }

    public static void main(String[] args) {
        int rows = 5;
        int cols = 5;

        if (args.length == 2) {
            try {
                rows = Integer.parseInt(args[0]);
                cols = Integer.parseInt(args[1]);
            } catch (NumberFormatException ignored) {
                System.out.println("Invalid dimensions provided. Using default 10x10.");
            }
        }

        MazeController controller = new MazeController();
        controller.generateNewMaze(rows, cols);

        Maze maze = controller.getMaze();
        System.out.println("Start panel: (" + maze.getStartPanelRow() + ", " + maze.getStartPanelCol() + ")");
        System.out.println("End panel: (" + maze.getEndPanelRow() + ", " + maze.getEndPanelCol() + ")");

        Path outputPath = Paths.get("src", "main", "resources", "images", "test.png");
        try {
            controller.saveImageWithPlayer(outputPath);
            System.out.println("Saved image to: " + outputPath.toAbsolutePath());
        } catch (IOException e) {
            System.out.println("Failed to save initial image: " + e.getMessage());
        }

        try (Scanner scanner = new Scanner(System.in)) {
            System.out.println("Controls: u=up, d=down, l=left, r=right, q=quit");
            while (true) {
                System.out.print("Move> ");
                if (!scanner.hasNextLine()) {
                    break;
                }

                String input = scanner.nextLine().trim().toLowerCase();
                if (input.isEmpty()) {
                    continue;
                }
                if ("q".equals(input)) {
                    break;
                }

                MazeCell.Direction direction = switch (input) {
                    case "u" -> MazeCell.Direction.TOP;
                    case "d" -> MazeCell.Direction.BOTTOM;
                    case "l" -> MazeCell.Direction.LEFT;
                    case "r" -> MazeCell.Direction.RIGHT;
                    default -> null;
                };

                if (direction == null) {
                    System.out.println("Invalid input. Use u, d, l, r, or q.");
                    continue;
                }

                boolean moved = controller.movePlayer(direction);
                if (!moved) {
                    System.out.println("Blocked.");
                } else if (controller.hasPlayerExitedMaze()) {
                    System.out.println("Player exited the maze.");
                } else if (controller.isPlayerAtEnd()) {
                    System.out.println("Player reached the end cell.");
                } else {
                    Player player = controller.getPlayer();
                    System.out.println("Player: (" + player.getRow() + ", " + player.getCol() + ")");
                }

                try {
                    controller.saveImageWithPlayer(outputPath);
                    System.out.println("Saved: " + outputPath.toAbsolutePath());
                } catch (IOException e) {
                    System.out.println("Failed to save image: " + e.getMessage());
                }
            }
        }
    }
}
