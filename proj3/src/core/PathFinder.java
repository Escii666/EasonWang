package core;

import tileengine.TETile;
import tileengine.Tileset;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Queue;

public class PathFinder {
    private static final int[][] DIRS = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};

    public static List<int[]> findPath(TETile[][] tiles,
                                       int startX, int startY,
                                       int targetX, int targetY) {
        List<int[]> path = new ArrayList<>();
        if (startX == targetX && startY == targetY) {
            return path;
        }

        int width = tiles.length;
        int height = tiles[0].length;
        boolean[][] visited = new boolean[width][height];
        int[][] parentX = new int[width][height];
        int[][] parentY = new int[width][height];

        Queue<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{startX, startY});
        visited[startX][startY] = true;

        boolean find = false;
        while (!queue.isEmpty()) {
            int[] cur = queue.remove();
            int cx = cur[0];
            int cy = cur[1];

            if (cx == targetX && cy == targetY) {
                find = true;
                break;
            }

            for (int[] dir : DIRS) {
                int nx = cx + dir[0];
                int ny = cy + dir[1];

                if (nx >= 0 && nx < width && ny >= 0 && ny < height
                        && !visited[nx][ny]
                        && !Tileset.WALL.equals(tiles[nx][ny])
                        && !Tileset.NOTHING.equals(tiles[nx][ny])) {
                    visited[nx][ny] = true;
                    parentX[nx][ny] = cx;
                    parentY[nx][ny] = cy;
                    queue.add(new int[]{nx, ny});
                }
            }
        }
        if (!find) {
            return path;
        }

        int x = targetX;
        int y = targetY;
        while (x != startX || y != startY) {
            path.add(new int[]{x, y});
            int px = parentX[x][y];
            int py = parentY[x][y];
            x = px;
            y = py;
        }
        Collections.reverse(path);
        return path;
    }

}
