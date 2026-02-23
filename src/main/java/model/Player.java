package model;

public class Player {
    private int row;
    private int col;

    public Player(int row, int col) {
        this.row = row;
        this.col = col;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public void setPosition(int row, int col) {
        this.row = row;
        this.col = col;
    }

    public void moveBy(int rowDelta, int colDelta) {
        row += rowDelta;
        col += colDelta;
    }

    public void moveUp() {
        moveBy(-1, 0);
    }

    public void moveRight() {
        moveBy(0, 1);
    }

    public void moveDown() {
        moveBy(1, 0);
    }

    public void moveLeft() {
        moveBy(0, -1);
    }
}
