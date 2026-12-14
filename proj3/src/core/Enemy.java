package core;

import tileengine.TETile;

import java.util.ArrayList;
import java.util.List;

/**
 * 表示世界中的一个寻路敌人，封装位置、移动周期、外观瓦片及当前预测路径。
 */
public class Enemy {
    private int x;
    private int y;
    private final int movePeriod;
    private final TETile tile;
    private List<int[]> path;

    public Enemy(int x, int y, int movePeriod, TETile tile) {
        this.x = x;
        this.y = y;
        this.movePeriod = movePeriod;
        this.tile = tile;
        this.path = new ArrayList<>();
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getMovePeriod() {
        return movePeriod;
    }

    public TETile getTile() {
        return tile;
    }

    public List<int[]> getPath() {
        return path;
    }

    public void setPosition(int newX, int newY) {
        this.x = newX;
        this.y = newY;
    }

    public void setPath(List<int[]> newPath) {
        this.path = newPath;
    }

    public boolean isAt(int tx, int ty) {
        return this.x == tx && this.y == ty;
    }

    public boolean isOnPath(int tx, int ty) {
        for (int[] pos : path) {
            if (pos[0] == tx && pos[1] == ty) {
                return true;
            }
        }
        return false;
    }
}
