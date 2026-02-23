package core;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class MazeTestMain {
    private MazeTestMain() {
    }

    public static void main(String[] args) {
        int rows = 15;
        int cols = 15;

        if (args.length == 2) {
            try {
                rows = Integer.parseInt(args[0]);
                cols = Integer.parseInt(args[1]);
            } catch (NumberFormatException ignored) {
                System.out.println("Invalid dimensions provided. Using default 10x10.");
            }
        }

        Maze maze = new Maze(rows, cols);
        maze.generate();
        MazeCell start = maze.getStartCell();
        MazeCell end = maze.getEndCell();
        System.out.println("Start: (" + start.getRow() + ", " + start.getCol() + ")");
        System.out.println("End: (" + end.getRow() + ", " + end.getCol() + ")");

        Path outputPath = Paths.get("src", "main", "resources", "images", "test.png");
        try {
            maze.generateImage(outputPath);
            System.out.println();
            System.out.println("Saved image to: " + outputPath.toAbsolutePath());
        } catch (IOException e) {
            System.out.println();
            System.out.println("Failed to save image: " + e.getMessage());
        }
    }
}
