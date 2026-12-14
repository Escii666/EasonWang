package core;

/**
 * 表示世界中的一个矩形房间（仅记录内部地板区域的左下角坐标与宽高）。
 */
public class Room {
    private final int x;
    private final int y;
    private final int width;
    private final int height;

    public Room(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int centerX() {
        return x + width / 2;
    }

    public int centerY() {
        return y + height / 2;
    }

    /**
     * 判断当前房间与另一个房间在保留指定边距（padding）时是否重叠。
     * 例如 padding = 1 表示两个房间之间至少需要保留 1 格空隙以便放墙。
     */
    public boolean overlaps(Room other, int padding) {
        return this.x - padding < other.x + other.width
                && this.x + this.width + padding > other.x
                && this.y - padding < other.y + other.height
                && this.y + this.height + padding > other.y;
    }
}
